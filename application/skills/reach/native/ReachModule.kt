package app.vivy.android

import androidx.compose.runtime.*
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import java.io.*
import java.net.*
import java.security.MessageDigest
import java.security.cert.X509Certificate
import javax.net.ssl.*
import org.json.JSONObject

internal class ReachModule : SkillModule, SkillPages {
    override val id = "reach"
    override val actions = setOf("lookup","observe","act")
    override val routes = setOf("device")
    private class Pairing(val ip:String, val pin:String, val code:String)
    private var paired by mutableStateOf<Pairing?>(null)
    @Volatile private var socket:SSLSocket? = null

    private fun exchange(p:Pairing, q:JSONObject):JSONObject {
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
        SkillTitle("Reach")
        SkillNote(t("Control a clean Android 14+ test phone on a private network. Approve each request there. Visible labels go to this chat and model.",
            "在私有网络内操作 Android 14 以上测试机。每一步都要在对端确认，允许查看的控件文字会进入此会话和模型。"))
        val current=paired
        if(current==null) {
            SkillNote(t("Open Reach on the phone, enable accessibility, select safe apps and start a 15 minute session.",
                "在测试机打开 Reach，启用无障碍，选择无敏感数据的应用，开放 15 分钟。"))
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
        } else {
            Text(t("Paired in memory","本次已配对")+" · "+current.ip)
            SkillNote(t("Ask in chat to inspect an approved package. Screen lock ends the session. Stop on the phone to revoke access immediately.",
                "在聊天里提供已授权的包名，例如「查看 dev.sample.amber 的可见控件」。锁屏即结束。立即撤权请在测试机点停止。"))
            OutlinedButton(onClick={ paired=null; cancel(""); state="" }) { Text(t("Forget phone","忘记设备")) }
        }
        if(state.isNotBlank()) SkillNote(state)
    }

    override fun cancel(thread:String) {
        val active=socket
        kotlin.concurrent.thread { runCatching { active?.close() } }
    }
    override fun execute(guide:SkillGuide,request:JSONObject) {
        val peer=paired ?: return guide.fail("unavailable")
        val action=request.optString("action")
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
                        if(peer!==paired || data==null) guide.fail("unavailable")
                        else {
                            val state=data.optString("state")
                            val ok=action=="lookup" || state=="observed" || state=="requested"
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
        if(action=="lookup") run()
        else guide.confirm("Reach · "+op,request.optString("pkg")+" · "+peer.ip,
            guide.t("Request phone approval","请求手机确认")) { run() }
    }
}
