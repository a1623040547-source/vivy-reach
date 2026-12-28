package app.vivy.android

import androidx.compose.runtime.*
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import android.os.Handler
import android.os.Looper
import android.os.Message
import android.os.Messenger
import android.content.Intent
import java.io.*
import java.net.*
import java.security.MessageDigest
import java.security.cert.X509Certificate
import javax.net.ssl.*
import org.json.JSONObject

internal class ReachModule : SkillModule, SkillPages {
    override val id = "reach"
    override val actions = setOf("lookup","observe","act","session")
    override val routes = setOf("device")
    private class Pairing(val ip:String, val pin:String, val code:String, val inbox:Messenger?=null)
    private var generation=0
    @Volatile private var pending:java.util.concurrent.CompletableFuture<JSONObject>?=null

    private fun local(host:Main) {
        val attempt=if(paired?.inbox!=null) generation else ++generation
        val callback=Messenger(Handler(Looper.getMainLooper()) { msg ->
            if(attempt==generation && !host.isDestroyed) {
                if(msg.what==1 && msg.replyTo!=null) {
                    val next=Pairing("Android","","",msg.replyTo)
                    paired=next
                    runCatching {
                        msg.replyTo.binder.linkToDeath({
                            Handler(Looper.getMainLooper()).post {
                                if(paired===next) forget()
                            }
                        },0)
                    }.onFailure { forget() }
                }
                if(msg.what==2) { paired=null; pending?.cancel(false) }
            }
            true
        })
        val intent=Intent().setClassName("dev.reach","dev.reach.Home")
            .putExtra("reach.return",callback)
        host.startActivityForResult(intent,24831)
    }

    private fun localCall(endpoint:Messenger,q:JSONObject):JSONObject {
        val result=java.util.concurrent.CompletableFuture<JSONObject>()
        pending=result
        try {
            val msg=Message.obtain()
            msg.what=1
            msg.data.putString("request",q.toString())
            msg.replyTo=Messenger(Handler(Looper.getMainLooper()) { response ->
                runCatching { JSONObject(response.data.getString("result") ?: "") }
                    .onSuccess { result.complete(it) }.onFailure { result.completeExceptionally(it) }
                true
            })
            endpoint.send(msg)
            return result.get(38,java.util.concurrent.TimeUnit.SECONDS)
        } finally { pending=null }
    }

    private fun forget() {
        generation++
        val endpoint=paired?.inbox
        paired=null
        cancel("")
        if(endpoint!=null) runCatching { endpoint.send(Message.obtain().apply { what=2 }) }
    }
    private var paired by mutableStateOf<Pairing?>(null)
    @Volatile private var socket:SSLSocket? = null

    private fun exchange(p:Pairing, q:JSONObject):JSONObject {
        if(p.inbox!=null) return localCall(p.inbox,q)
        val address=InetAddress.getByName(p.ip)
        require(address.isSiteLocalAddress)
        val trust=object:X509TrustManager {
            override fun checkClientTrusted(c:Array<X509Certificate>, a:String) = throw java.security.cert.CertificateException()
            override fun getAcceptedIssuers()=emptyArray<X509Certificate>()
            override fun checkServerTrusted(c:Array<X509Certificate>, a:String) {
                val digest=MessageDigest.getInstance("SHA-256").digest(c.first().encoded)
                if(!MessageDigest.isEqual(digest,java.util.Base64.getDecoder().decode(p.pin)))
                    throw java.security.cert.CertificateException()
            }
        }
        val context=SSLContext.getInstance("TLSv1.3")
        context.init(null,arrayOf(trust),null)
        return (context.socketFactory.createSocket() as SSLSocket).use { s ->
            socket=s
            try {
                s.soTimeout=38000
                s.connect(InetSocketAddress(address,47831),4000)
                s.startHandshake()
                DataOutputStream(s.outputStream).writeUTF(q.put("code",p.code).toString())
                JSONObject(DataInputStream(s.inputStream).readUTF())
            } finally { socket=null }
        }
    }

    @Composable override fun Page(host:Main,route:String,zh:Boolean,open:(String)->Unit) {
        var ip by remember { mutableStateOf("") }
        var pin by remember { mutableStateOf("") }
        var code by remember { mutableStateOf("") }
        var state by remember { mutableStateOf("") }
        var busy by remember { mutableStateOf(false) }
        fun t(en:String,cn:String)=if(zh) cn else en
        val current=paired
        var remote by remember { mutableStateOf(false) }
        if(current==null) {
            SkillTitle(t("Use this phone","操作这台手机"))
            SkillNote(t("Open Reach on this phone. Choose apps, controls and duration. Visible labels are shared with Vivy and its model. Use only non-sensitive screens.",
                "选择应用、控件和授权时长。可见文字将共享给 Vivy 和模型，请只使用无敏感数据的页面。"))
            Button(enabled=!busy,onClick={
                state=""
                runCatching { local(host) }.onFailure { state=t("Install the Reach companion APK first.","请先安装 Reach 执行端 APK。") }
            }) { Text(t("Choose apps and authorize","选择应用并授权")) }
            TextButton(enabled=!busy,onClick={remote=!remote}) {
                Text(t("Another phone · private network","另一台手机 · 私有网络"))
            }
            if(remote) {
            SkillNote(t("Use the 15 minute remote session with per-step approvals.",
                "在另一台执行机开启 15 分钟远程会话。每步需在对端确认。"))
            OutlinedTextField(ip,{ip=it.trim()},label={Text(t("Private IPv4","内网 IPv4"))},singleLine=true)
            OutlinedTextField(pin,{pin=it.trim()},label={Text(t("Certificate fingerprint","证书指纹"))},singleLine=true)
            OutlinedTextField(code,{code=it.trim()},label={Text(t("Temporary code","临时口令"))},singleLine=true,visualTransformation=PasswordVisualTransformation())
            Button(enabled=!busy && ip.matches(Regex("[0-9]{1,3}(\\.[0-9]{1,3}){3}")) && pin.length==44 && code.length==20,onClick={
                val candidate=Pairing(ip,pin,code)
                busy=true
                state=t("Connecting…","正在核对证书…")
                kotlin.concurrent.thread {
                    val ok=runCatching { exchange(candidate,JSONObject().put("op","status")).getString("state")=="unknown" }.getOrDefault(false)
                    host.runOnUiThread {
                        busy=false
                        if(ok && !host.isDestroyed) { paired=candidate; code=""; state="" }
                        else state=t("Check network, fingerprint and code.","请核对网络、指纹与临时口令。")
                    }
                }
            }) { Text(t("Pair","验证并配对")) }
            }
        } else {
            Text(t("Paired in memory","本次已配对")+" · "+current.ip)
            if(current.inbox!=null) {
                SkillNote(t("Return to chat and describe the task. Reach can check which apps you approved. Reach stops on screen off. Use the stop button over the app to revoke.",
                    "返回聊天描述任务，助手可查询本次已授权的应用。熄屏自动停止，也可点悬浮停止键撤权。"))
                Button(onClick={runCatching{local(host)}.onFailure{forget()}}) { Text(t("Manage session","管理或续时")) }
            } else SkillNote(t("Ask in chat to inspect an approved package. Screen lock ends the session. Stop on the phone to revoke access immediately.",
                "在聊天里提供已授权的包名，例如「查看 dev.sample.amber 的可见控件」。锁屏即结束。立即撤权请在测试机点停止。"))
            OutlinedButton(onClick={ forget(); state="" }) { Text(t("Forget phone","忘记设备")) }
        }
        if(state.isNotBlank()) SkillNote(state)
    }

    override fun cancel(thread:String) {
        pending?.cancel(false)
        val active=socket
        kotlin.concurrent.thread { runCatching { active?.close() } }
    }
    override fun execute(guide:SkillGuide,request:JSONObject) {
        val action=request.optString("action")
        val peer=paired
        if(action=="session" && peer?.inbox==null) {
            val state=if(peer==null) "inactive" else "remote"
            return guide.finish(JSONObject().put("ok",true).put("data",JSONObject().put("state",state)))
        }
        if(peer==null) return guide.fail("unavailable")
        val op=if(action=="act") request.optString("gesture") else if(action=="lookup") "status" else action
        if(action !in actions || action=="act" && op !in setOf("launch","click","forward","backward","input"))
            return guide.fail("invalid")
        val q=JSONObject().put("op",op)
        for(k in listOf("id","pkg","node","revision","value")) if(request.has(k)) q.put(k,request.get(k))
        fun run() {
            if(!guide.current() || peer!==paired) return guide.fail("denied")
            guide.phase("reach_request")
            kotlin.concurrent.thread {
                val data=runCatching { exchange(peer,q) }.getOrNull()
                guide.host.runOnUiThread {
                    if(guide.current()) {
                        if(peer!==paired || data==null) {
                            if(peer===paired && peer.inbox!=null && !peer.inbox.binder.isBinderAlive) forget()
                            guide.fail(if(action=="act") "uncertain" else "unavailable")
                        }
                        else {
                            val state=data.optString("state")
                            val ok=action=="session" && state=="active" || action=="lookup" || state=="observed" || state=="requested"
                            guide.finish(JSONObject().put("ok",ok).put("status",state).put("data",data)
                                .put("code",if(ok) null else when(state) {
                                    "rejected" -> "declined"
                                    "expired" -> "timeout"
                                    "denied","revoked" -> "denied"
                                    "blocked_or_stale" -> "stale"
                                    "duplicate" -> "conflict"
                                    else -> "unavailable"
                                })
                                .put("verified",action=="act" && state=="requested" && data.optString("id")==request.optString("id")).put("id",request.optString("id")))
                        }
                    }
                }
            }
        }
        if(action=="session" || action=="lookup" || (peer.inbox!=null && guide.host.skills.fullAccess)) run()
        else guide.confirm("Reach · "+op,request.optString("pkg")+" · "+peer.ip,
            guide.t("Request phone approval","请求手机确认")) { run() }
    }
}
