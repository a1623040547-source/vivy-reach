package dev.reach;

import android.accessibilityservice.*;
import android.app.KeyguardManager;
import android.content.*;
import android.os.*;
import android.view.*;
import android.view.accessibility.*;
import android.widget.*;
import java.util.*;
import java.util.concurrent.*;
import java.util.regex.Pattern;
import org.json.*;

public final class Bridge extends AccessibilityService {
    static Bridge instance;
    static java.util.function.Supplier<String> extraStatus;
    final Handler main=new Handler(Looper.getMainLooper());
    final ExecutorService io=Executors.newSingleThreadExecutor();
    final Map<String,String> history=new LinkedHashMap<>();
    Link link;
    LocalSession local;
    long lastCapture;
    void startLocal(Set<String> apps, Set<String> buttons, Set<String> fields, int hours, Messenger peer, int uid) {
        stop();
        if(!unlocked() || apps.isEmpty() || !apps.stream().allMatch(Bridge::eligible)) throw new SecurityException();
        allowed=apps;
        history.clear();
        link=new Link(this);
        link.address=getString(R.string.local);
        try {
            local=new LocalSession(this,peer,uid,buttons,fields);
            local.open(hours);
        } catch(Exception error) { stop(); throw new IllegalStateException(error); }
    }
    Set<String> allowed=Set.of();
    long until;
    int note=R.string.idle;
    String revision="", signature="";
    View panel;
    CompletableFuture<JSONObject> pending;
    final BroadcastReceiver off=new BroadcastReceiver() {
        public void onReceive(Context c,Intent i) { stop(); }
    };
    protected void onServiceConnected() {
        instance=this;
        registerReceiver(off,new IntentFilter(Intent.ACTION_SCREEN_OFF),RECEIVER_NOT_EXPORTED);
    }
    public void onAccessibilityEvent(AccessibilityEvent event) {}
    public void onInterrupt() { stop(); }
    public void onDestroy() {
        stop();
        if(instance==this) { instance=null; unregisterReceiver(off); }
        io.shutdownNow();
        super.onDestroy();
    }
    public boolean onUnbind(Intent intent) { stop(); return super.onUnbind(intent); }
    boolean unlocked() {
        return getSystemService(PowerManager.class).isInteractive() && !getSystemService(KeyguardManager.class).isKeyguardLocked();
    }
    boolean live(Link source) {
        return source!=null && link==source && unlocked() && SystemClock.elapsedRealtime()<until;
    }
    // live() is the common timer/lock check. LocalSession.active() also checks the
    // original peer; a remote link instead uses its existing per-action confirmation.
    boolean authorized(Link source) {
        return source==link && (local==null ? live(source) : local.active());
    }
    boolean current(Link source, String pkg, CompletableFuture<JSONObject> answer) {
        if(answer==pending && !answer.isDone() && allowed.contains(pkg) && authorized(source)) return true;
        answer.complete(reply("revoked"));
        return false;
    }
    void stop() {
        if(local!=null) { local.close(); local=null; }
        if(link!=null) link.close();
        link=null;
        revision="";
        signature="";
        allowed=Set.of();
        note=R.string.session;
        dismiss();
        if(pending!=null) pending.complete(reply("revoked"));
        pending=null;
    }
    void failed(Link source) { if(source==link) { stop(); note=R.string.network_error; } }
    void begin(Set<String> packages) {
        stop();
        if(!unlocked() || !packages.stream().allMatch(Bridge::eligible)) return;
        allowed=packages;
        history.clear();
        until=SystemClock.elapsedRealtime()+900000;
        Link source=link=new Link(this);
        io.execute(source::listen);
        main.postDelayed(() -> { if(link==source) stop(); },900000);
    }
    String sessionStatus() {
        return link==null ? getString(note) : getString(R.string.remaining,
            android.text.format.DateUtils.formatElapsedTime(Math.max(0,(until-SystemClock.elapsedRealtime())/1000)),
            allowed,link.address);
    }
    static final Pattern RISK=Pattern.compile("bank|wallet|checkout|subscribe|transfer|submit|install|remove|share|confirm|approve|agree|allow|privacy|account|security|purchase|order|unlock|立即|提交|确认|同意|账户|安全|下单|分享|安装|允许|解锁|pay|auth|otp|passcode|pin code|password|passkey|sign.?in|log.?in|permission|settings|installer|systemui|launcher|keychain|credential|finance|crypto|messaging|contacts|dialer|com.android.phone|google.android.gm|com.android.vending|短信|验证码|支付|银行|转账|密码|登录|授权|付款|认证|购买|删除|发送|purchase|delete|send|[0-9]{4,}",Pattern.CASE_INSENSITIVE);
    static boolean eligible(String p) {
        return !p.startsWith("moe.shizuku.") && !p.equals("dev.reach") && !p.startsWith("app.vivy.") && !RISK.matcher(p).find();
    }
    static JSONObject reply(String state) {
        try { return new JSONObject().put("state",state); } catch(Exception e) { throw new AssertionError(e); }
    }
    void audit(String id,String op,String pkg,String result) {
        history.put(id,result);
        var prefs=getSharedPreferences("audit",0);
        String row=new java.text.SimpleDateFormat("HH:mm:ss",Locale.ROOT).format(new Date())+" "+id.substring(0,8)+" "+pkg+" "+op+" "+result;
        String old=prefs.getString("recent","");
        prefs.edit().putString("recent",row+"\n"+String.join("\n",old.split("\n",20)).lines().limit(11).collect(java.util.stream.Collectors.joining("\n"))).apply();
    }
    void dismiss() {
        if(panel!=null) getSystemService(WindowManager.class).removeViewImmediate(panel);
        panel=null;
    }
    void receive(Link source, JSONObject q, CompletableFuture<JSONObject> answer) {
        String op=q.optString("op"), id=q.optString("id"), pkg=q.optString("pkg"), value=q.optString("value");
        if(!authorized(source) || pending!=null) { answer.complete(reply("unavailable")); return; }
        if(op.equals("status")) { answer.complete(reply(history.getOrDefault(id,"unknown"))); return; }
        if(!id.matches("[a-zA-Z0-9_-]{8,48}") || !allowed.contains(pkg) || history.size()>=(local==null ? 120 : 10000) ||
            !Set.of("launch","observe","click","forward","backward","input").contains(op) ||
            (op.equals("input") && (!value.matches("[\\p{L} ._-]{1,60}") || RISK.matcher(value).find()))) {
            answer.complete(reply("denied")); return;
        }
        if(history.containsKey(id)) { answer.complete(reply("duplicate")); return; }
        pending=answer;
        audit(id,op,pkg,"waiting");
        answer.thenAccept(r -> {
            audit(id,op,pkg,r.optString("state"));
            if(pending==answer) { dismiss(); pending=null; }
        });
        try {
            if(local!=null) {
                // Let Android finish the previous transition and respect its screenshot rate limit.
                long wait=Math.max(0,lastCapture+650-SystemClock.elapsedRealtime());
                main.postDelayed(() -> {
                    perform(source,q,answer);
                },wait);
                main.postDelayed(() -> answer.complete(reply("expired")),9000);
                return;
            }
            String target="";
            if(!op.equals("launch") && !op.equals("observe")) {
                Frame f=frame(pkg);
                check(q,f);
                JSONObject node=f.rows.getJSONObject(q.getInt("node"));
                target="#"+q.getInt("node")+"  "+node.getString("label")+"  "+node.getString("bounds");
            } else if(op.equals("observe")) {
                AccessibilityNodeInfo root=getRootInActiveWindow();
                if(root==null || !pkg.contentEquals(root.getPackageName())) throw new SecurityException();
            }
            int action=Map.of("observe",R.string.observe,"click",R.string.click,"input",R.string.replace,
                "forward",R.string.forward,"backward",R.string.backward,"launch",R.string.launch).get(op);
            LinearLayout box=new LinearLayout(this);
            box.setOrientation(LinearLayout.VERTICAL);
            box.setPadding(32,28,32,28);
            box.setBackgroundColor(0xff171719);
            TextView title=new TextView(this);
            title.setTextColor(0xffffffff);
            title.setTextSize(16);
            title.setText(getString(R.string.confirm,pkg,getString(action),target+(op.equals("input")?" → "+value:"")));
            box.addView(title);
            LinearLayout controls=new LinearLayout(this);
            box.addView(controls);
            for(int s:List.of(R.string.deny,R.string.end_session,R.string.once)) {
                Button b=new Button(this);
                b.setText(s);
                b.setFilterTouchesWhenObscured(true);
                b.setAllCaps(false);
                b.setMinimumWidth(0);
                controls.addView(b,new LinearLayout.LayoutParams(0,-2,1));
                b.setOnClickListener(v -> {
                    if(answer!=pending) return;
                    if(s==R.string.end_session) { stop(); return; }
                    if(s==R.string.deny) { answer.complete(reply("rejected")); return; }
                    dismiss();
                    perform(source,q,answer);
                });
            }
            var params=new WindowManager.LayoutParams(-1,-2,WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE|WindowManager.LayoutParams.FLAG_SECURE,android.graphics.PixelFormat.OPAQUE);
            params.gravity=Gravity.TOP;
            getSystemService(WindowManager.class).addView(box,params);
            panel=box;
            main.postDelayed(() -> answer.complete(reply("expired")),30000);
        } catch(Exception e) { answer.complete(reply("blocked_or_stale")); }
    }
    static class Frame {
        int window;
        String pkg;
        JSONArray rows=new JSONArray();
        List<AccessibilityNodeInfo> nodes=new ArrayList<>();
        int count;
        void visit(AccessibilityNodeInfo n,int depth) throws Exception {
            if(n==null || !n.isVisibleToUser()) return;
            if(n.getPackageName()==null || !pkg.contentEquals(n.getPackageName())) throw new SecurityException();
            if(++count>240 || depth>30 || n.isPassword() || n.isAccessibilityDataSensitive()) throw new SecurityException();
            String label=n.isEditable() ? Objects.toString(n.getHintText(),"") : Objects.toString(n.getText(),Objects.toString(n.getContentDescription(),""));
            if(RISK.matcher(label).find() || RISK.matcher(Objects.toString(n.getHintText(),"")).find()) throw new SecurityException();
            if(!label.isEmpty() || n.isClickable() || n.isEditable() || n.isScrollable()) {
                if(nodes.size()>=80) throw new SecurityException();
                android.graphics.Rect rect=new android.graphics.Rect();
                n.getBoundsInScreen(rect);
                rows.put(new JSONObject().put("node",nodes.size()).put("label",label.substring(0,Math.min(64,label.length())))
                    .put("click",n.isClickable()).put("input",n.isEditable()).put("scroll",n.isScrollable()).put("bounds",rect.flattenToString()));
                nodes.add(n);
            }
            for(int i=0;i<n.getChildCount();i++) visit(n.getChild(i),depth+1);
        }
    }
    Frame frame(String pkg) throws Exception {
        AccessibilityNodeInfo n=getRootInActiveWindow();
        if(n==null || !pkg.contentEquals(n.getPackageName()) || !allowed.contains(pkg)) throw new SecurityException();
        Frame f=new Frame();
        f.window=n.getWindowId();
        f.pkg=pkg;
        f.visit(n,0);
        if(f.nodes.isEmpty()) throw new SecurityException();
        return f;
    }
    void check(JSONObject q,Frame f) throws Exception {
        if(revision.isEmpty() || !revision.equals(q.getString("revision")) ||
           !signature.equals(q.getString("pkg")+":"+f.window+":"+f.rows)) throw new SecurityException();
    }
    void perform(Link source,JSONObject q,CompletableFuture<JSONObject> answer) {
        String pkg=q.optString("pkg"),op=q.optString("op");
        try {
            if(!current(source,pkg,answer)) return;
            if(op.equals("launch")) {
                revision="";
                signature="";
                Intent launch=Objects.requireNonNull(getPackageManager().getLaunchIntentForPackage(pkg))
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                if(!current(source,pkg,answer)) return;
                startActivity(launch);
                answer.complete(reply("requested"));
                return;
            }
            AccessibilityNodeInfo root=getRootInActiveWindow();
            if(root==null || !pkg.contentEquals(root.getPackageName())) throw new SecurityException();
            int window=root.getWindowId();
            if(!current(source,pkg,answer)) return;
            lastCapture=SystemClock.elapsedRealtime();
            takeScreenshotOfWindow(window,getMainExecutor(),new TakeScreenshotCallback() {
                public void onFailure(int code) { answer.complete(reply("window_unavailable")); }
                public void onSuccess(ScreenshotResult result) {
                    result.getHardwareBuffer().close();
                    if(!current(source,pkg,answer)) return;
                    try {
                        Frame f=frame(pkg);
                        if(f.window!=window) throw new SecurityException();
                        if(op.equals("observe")) {
                            String next=UUID.randomUUID().toString();
                            String snapshot=pkg+":"+window+":"+f.rows;
                            JSONObject observed=reply("observed").put("revision",next).put("nodes",f.rows);
                            if(!current(source,pkg,answer)) return;
                            revision=next;
                            signature=snapshot;
                            answer.complete(observed);
                            return;
                        }
                        check(q,f);
                        revision="";
                        signature="";
                        AccessibilityNodeInfo n=f.nodes.get(q.getInt("node"));
                        if(!n.isEnabled() || !pkg.contentEquals(n.getPackageName())) throw new SecurityException();
                        if(local!=null && !local.permits(n,op)) { answer.complete(reply("denied")); return; }
                        Bundle args=new Bundle();
                        int action;
                        switch(op) {
                            case "click": action=AccessibilityNodeInfo.ACTION_CLICK; break;
                            case "input":
                                if(!n.isEditable()) throw new SecurityException();
                                args.putCharSequence(AccessibilityNodeInfo.ACTION_ARGUMENT_SET_TEXT_CHARSEQUENCE,q.getString("value"));
                                action=AccessibilityNodeInfo.ACTION_SET_TEXT; break;
                            case "forward": action=AccessibilityNodeInfo.ACTION_SCROLL_FORWARD; break;
                            case "backward": action=AccessibilityNodeInfo.ACTION_SCROLL_BACKWARD; break;
                            default: throw new SecurityException();
                        }
                        if(!current(source,pkg,answer)) return;
                        answer.complete(reply(n.performAction(action,args)?"requested":"unsupported"));
                    } catch(Exception ex) { answer.complete(reply("blocked_or_stale")); }
                }
            });
        } catch(Exception e) { answer.complete(reply("blocked_or_stale")); }
    }
}
