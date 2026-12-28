package dev.reach;

import android.app.*;
import android.content.*;
import android.net.Uri;
import android.os.*;
import android.widget.*;
import java.util.Map;
import rikka.shizuku.Shizuku;

/** Only local user gestures can ask for permission or start a diagnostic. */
public final class Enhancement extends Activity {
    private static final Map<String,String> COPY=Map.of(
        "missing","未安装 Shizuku · 普通 Reach 仍可用",
        "offline","未连接服务 · 打开 Shizuku 查看启动状态",
        "update","请先更新 Shizuku 至支持 API 13 的版本",
        "unsupported","仅支持 ADB 模式，拒绝 Root 服务",
        "permission","已连接 · 等待你在 Shizuku 授权",
        "denied","授权未通过 · 可在 Shizuku 内管理权限",
        "ready","已连接 · 已授权 ADB Shell");
    private final Handler main=new Handler(Looper.getMainLooper());
    private final Shizuku.OnBinderReceivedListener received=this::refresh;
    private final Shizuku.OnBinderDeadListener dead=()->{ end(); refresh(); };
    private final Shizuku.OnRequestPermissionResultListener permission=(code,result)->refresh();
    private LinearLayout box;
    private TextView status,result;
    private Button ask,test,manager;
    private Shizuku.UserServiceArgs args;
    private ServiceConnection pending;
    private boolean active;
    private final Runnable timeout=()->{end();result.setText("未收到结果，未自动重试");};

    private TextView text(String value,int size) {
        TextView v=new TextView(this);
        v.setText(value);
        v.setTextSize(size);
        v.setTextColor(0xff123f43);
        v.setPadding(0,16,0,16);
        box.addView(v);
        return v;
    }
    private Button button(String title,Runnable action) {
        Button v=new Button(this);
        v.setText(title);
        v.setFilterTouchesWhenObscured(true);
        v.setOnClickListener(x->{
            try { action.run(); }
            catch(RuntimeException e) { end(); refresh(); result.setText("当前不可用，请检查服务状态"); }
        });
        box.addView(v);
        return v;
    }
    private boolean unlocked() {
        return getSystemService(PowerManager.class).isInteractive()
            && !getSystemService(KeyguardManager.class).isKeyguardLocked();
    }
    protected void onCreate(Bundle saved) {
        super.onCreate(saved);
        ScrollView scroll=new ScrollView(this);
        box=new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(44,150,44,120);
        scroll.addView(box);
        setContentView(scroll);
        text("Reach  /  Shizuku",25);
        status=text("",18);
        text("可选增强。普通页面操作无需调试权限。此页只能手动读取屏幕尺寸，不向 Agent 开放命令行。",15);
        manager=button("打开 Shizuku",()->startActivity(getPackageManager().getLaunchIntentForPackage(PlusApp.MANAGER)));
        ask=button("请求 Shizuku 授权",()->{
            if(unlocked() && "permission".equals(PlusApp.state(this))) Shizuku.requestPermission(41);
            else refresh();
        });
        test=button("只读检查 · 屏幕尺寸",this::probe);
        result=text("",15);
        text("首次使用请从官方来源安装 Shizuku。在可信 Wi-Fi 下由你开启开发者选项和无线调试，按 Shizuku 指引配对。配对码只在系统和 Shizuku 间确认，勿发给模型。",15);
        text("在 Shizuku 点启动，回到此页确认授权。重启手机后通常要重新启动服务。断开后仅刷新状态，不重放操作。可在 Shizuku 撤销对 Reach 的授权。",15);
        button("查看官方启动指南",()->startActivity(new Intent(Intent.ACTION_VIEW,Uri.parse("https://shizuku.rikka.app/guide/setup/"))));
        button("官方获取页面",()->startActivity(new Intent(Intent.ACTION_VIEW,Uri.parse("https://shizuku.rikka.app/download/"))));
    }
    private void refresh() {
        if(!active) return;
        String s=PlusApp.state(this);
        status.setText(COPY.get(s));
        ask.setEnabled(s.equals("permission"));
        test.setEnabled(pending==null && s.equals("ready") && unlocked());
        manager.setEnabled(getPackageManager().getLaunchIntentForPackage(PlusApp.MANAGER)!=null);
        if(!s.equals("ready")) result.setText("");
    }
    protected void onResume() {
        super.onResume();
        active=true;
        Shizuku.addBinderReceivedListenerSticky(received);
        Shizuku.addBinderDeadListener(dead);
        Shizuku.addRequestPermissionResultListener(permission);
        refresh();
    }
    protected void onPause() {
        active=false;
        Shizuku.removeBinderReceivedListener(received);
        Shizuku.removeBinderDeadListener(dead);
        Shizuku.removeRequestPermissionResultListener(permission);
        end();
        super.onPause();
    }
    private void end() {
        main.removeCallbacks(timeout);
        ServiceConnection old=pending;
        pending=null;
        if(old!=null) try { Shizuku.unbindUserService(args,old,true); } catch(RuntimeException ignored) {}
        refresh();
    }
    private void probe() {
        if(!active || !unlocked() || pending!=null || !PlusApp.state(this).equals("ready")) { refresh(); return; }
        args=new Shizuku.UserServiceArgs(new ComponentName(this,DisplayProbe.class))
            .daemon(false).processNameSuffix("display").tag("reach.display").version(1);
        pending=new ServiceConnection() {
            public void onServiceDisconnected(ComponentName name) { if(pending==this) end(); }
            public void onServiceConnected(ComponentName name, IBinder binder) {
                if(this!=pending || !active || !unlocked() || !PlusApp.state(Enhancement.this).equals("ready")) return;
                new Thread(()->{
                    String value;
                    try { value=IDisplayProbe.Stub.asInterface(binder).size(); }
                    catch(Exception e) { value="服务已断开"; }
                    String shown=value;
                    main.post(()->{
                        if(this==pending) { if(active && unlocked()) result.setText(shown); end(); }
                    });
                }).start();
            }
        };
        refresh();
        main.postDelayed(timeout,8000);
        Shizuku.bindUserService(args,pending);
    }
}
