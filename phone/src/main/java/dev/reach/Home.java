package dev.reach;

import android.app.*;
import android.content.*;
import android.os.*;
import android.view.*;
import android.widget.*;
import java.util.*;

public final class Home extends Activity {
    LinearLayout body;
    final Set<String> selected = new TreeSet<>();
    TextView info, scope, audit;
    Button settings, stop, revoke;
    final Handler main = new Handler(Looper.getMainLooper());
    final Runnable tick = new Runnable() {
        public void run() {
            Bridge b = Bridge.instance;
            String status = b == null ? "无障碍服务未开启" : b.link == null
                ? "无障碍服务已开启 · " + b.note : b.sessionStatus();
            settings.setVisibility(b == null ? View.VISIBLE : View.GONE);
            stop.setVisibility(b != null && b.link != null ? View.VISIBLE : View.GONE);
            revoke.setVisibility(b == null ? View.GONE : View.VISIBLE);
            String recent=getSharedPreferences("audit",0).getString("recent","");
            if (!audit.getText().toString().equals(recent)) audit.setText(recent);
            if (!info.getText().toString().equals(status)) info.setText(status);
            main.postDelayed(this, 1000);
        }
    };
    TextView label(String text, int size) {
        TextView v = new TextView(this);
        v.setTextSize(size);
        v.setTextColor(0xff171719);
        v.setPadding(0,dp(8),0,dp(8));
        v.setLineSpacing(dp(3),1);
        v.setText(text);
        body.addView(v);
        return v;
    }
    int dp(int n) { return Math.round(n * getResources().getDisplayMetrics().density); }
    Button button(String text, Runnable action) {
        Button v = new Button(this);
        v.setText(text);
        v.setFilterTouchesWhenObscured(true);
        v.setOnClickListener(x -> action.run());
        v.setAllCaps(false);
        v.setMinHeight(dp(52));
        v.setTextColor(0xff171719);
        v.setBackgroundTintList(android.content.res.ColorStateList.valueOf(0xfff0f1f2));
        v.setElevation(0);
        body.addView(v);
        return v;
    }
    public void onCreate(Bundle saved) {
        super.onCreate(saved);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_SECURE);
        ScrollView page = new ScrollView(this);
        body = new LinearLayout(this);
        body.setOrientation(LinearLayout.VERTICAL);
        getWindow().setDecorFitsSystemWindows(false);
        page.post(() -> {
            if (page.getWindowInsetsController() == null) return;
            page.getWindowInsetsController().setSystemBarsAppearance(
            WindowInsetsController.APPEARANCE_LIGHT_STATUS_BARS | WindowInsetsController.APPEARANCE_LIGHT_NAVIGATION_BARS,
            WindowInsetsController.APPEARANCE_LIGHT_STATUS_BARS | WindowInsetsController.APPEARANCE_LIGHT_NAVIGATION_BARS);
        });
        page.setBackgroundColor(0xffffffff);
        page.setOnApplyWindowInsetsListener((v,insets) -> {
            var i=insets.getInsets(WindowInsets.Type.systemBars() | WindowInsets.Type.displayCutout() | WindowInsets.Type.ime());
            v.setPadding(i.left,i.top,i.right,i.bottom);
            return insets;
        });
        body.setPadding(dp(22),dp(18),dp(22),dp(24));
        page.addView(body);
        setContentView(page);
        boolean here="app.vivy.android.dev".equals(getCallingPackage())
            && getIntent().hasExtra("reach.return");
        boolean fromHost = "app.vivy.action.OPEN_V1".equals(getIntent().getAction());
        label(here ? "授权本机任务" : "Reach",28).setTypeface(android.graphics.Typeface.DEFAULT_BOLD);
        if (!here) label("在 Vivy 中发起本机任务，回到此处选择允许操作的应用和控件。仅打开 Reach 不会授权。",16);
        info = label("",15);
        stop=button("停止并清除配对", this::stopSession);

        label(getString(R.string.disclosure),15);
        Intent extra=new Intent().setClassName(this,"dev.reach.Enhancement");
        if(extra.resolveActivityInfo(getPackageManager(),0)!=null)
            button("Shizuku · 可选增强与服务状态",()->startActivity(extra));
        settings=button("前往无障碍设置，选择 Reach", () -> {
            try { startActivity(new Intent(android.provider.Settings.ACTION_ACCESSIBILITY_SETTINGS)); }
            catch(ActivityNotFoundException | SecurityException unavailable) { toast("系统设置不可用，请检查设备限制。"); }
        });
        if (!here && !fromHost) label("另一台手机",20);
        if (!here && !fromHost) label("仅适用于支持远程配对的客户端。只在可信局域网或 VPN 中使用。地址、指纹和口令只填入配对页，请勿发送到聊天。",14);
        if (here || !fromHost) {
            button("选择测试应用", this::choose);
            scope=label("尚未选择",14);
            if(here) {
                label("仅授权此安装的 Vivy。选中应用可启动、查看和滚动。点击和输入仅允许下列完整名称，多个名称用逗号分开。留空即禁止。",14);
                EditText buttons=field("可点击的按钮文字，如 Show color");
                EditText fields=field("可输入的字段提示，如 Color");
                Spinner duration=new Spinner(this);
                duration.setAdapter(new ArrayAdapter<>(this,android.R.layout.simple_spinner_dropdown_item,
                        new String[]{"1 小时","4 小时","8 小时"}));
                body.addView(duration);
                Button allow=button("授权并返回 Vivy", () -> {
                    Bridge b=Bridge.instance;
                    if(b==null || selected.isEmpty()) { toast("请先开启服务并选择应用"); return; }
                    try {
                        Messenger callback=getIntent().getParcelableExtra("reach.return",Messenger.class);
                        if(callback==null || !callback.getBinder().isBinderAlive()) {
                            toast("会话已结束，请从 Vivy 重新进入。");
                            return;
                        }
                        int uid=getPackageManager().getPackageUid(getCallingPackage(),0);
                        b.startLocal(Set.copyOf(selected),names(buttons),names(fields),
                            new int[]{1,4,8}[duration.getSelectedItemPosition()],callback,uid);
                        setResult(RESULT_OK);
                        finish();
                    } catch(IllegalArgumentException ex) {
                        toast("请只填非敏感控件名，每项最多 64 字，每栏最多 32 项。");
                    } catch(Exception ex) { toast("未能建立本机会话，请从 Vivy 重新进入。"); }
                });
                allow.setTextColor(0xffffffff);
                allow.setBackgroundTintList(android.content.res.ColorStateList.valueOf(0xff171719));
            } else {
                button("开放 15 分钟 · 每步确认", () -> {
                    if (Bridge.instance != null && !selected.isEmpty()) Bridge.instance.begin(Set.copyOf(selected));
                    else Toast.makeText(this,"请先开启服务并选择应用",Toast.LENGTH_LONG).show();
                });
            }
        }
        if(here) button("取消并返回 Vivy", this::finish);
        else if(fromHost) button("返回 Vivy", this::finish);
        if((!here || !"app.vivy.action.OPEN_V1".equals(getIntent().getAction())) && Bridge.instance!=null && Bridge.instance.local!=null) {
            button("续时 1 小时 · 保留原范围", () -> {
                Bridge b=Bridge.instance;
                if(b!=null && b.local!=null && b.live(b.link)) {
                    b.local.extend(1);
                    toast("原授权已延长 1 小时");
                    if(here) finish();
                } else toast("会话已结束，请重新授权");
            });
        }
        revoke=button("撤销无障碍权限", () -> {
            Bridge b = Bridge.instance;
            if (b != null) { b.stop(); b.disableSelf(); }
        });
        if(!here) button("本机最近操作", () ->
            audit.setVisibility(audit.isShown() ? View.GONE : View.VISIBLE));
        audit=label("",14);
        audit.setVisibility(View.GONE);
    }
    void stopSession() { if (Bridge.instance != null) Bridge.instance.stop(); }
    void toast(String message) { Toast.makeText(this,message,Toast.LENGTH_LONG).show(); }
    EditText field(String hint) {
        EditText input=new EditText(this);
        input.setSingleLine();
        input.setHint(hint);
        input.setSaveEnabled(false);
        body.addView(input);
        return input;
    }
    Set<String> names(EditText input) {
        Set<String> names=new HashSet<>();
        for(String name:input.getText().toString().split("[,，]")) {
            String key=name.trim().toLowerCase(Locale.ROOT);
            if(!key.isEmpty()) {
                if(key.length()>64 || Bridge.RISK.matcher(key).find())
                    throw new IllegalArgumentException();
                names.add(key);
            }
        }
        if(names.size()>32) throw new IllegalArgumentException();
        return Set.copyOf(names);
    }
    void choose() {
        if (Bridge.instance != null) Bridge.instance.stop();
        TreeMap<String,String> apps = new TreeMap<>(String.CASE_INSENSITIVE_ORDER);
        var pm = getPackageManager();
        for (var item : pm.queryIntentActivities(new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER),0)) {
            String p = item.activityInfo.packageName;
            if (Bridge.eligible(p)) apps.put(item.loadLabel(pm)+" · "+p,p);
        }
        if(apps.isEmpty()) { toast("当前没有可选的测试应用"); return; }
        String[] labels = apps.keySet().toArray(new String[0]);
        boolean[] checked = new boolean[labels.length];
        for (int i=0;i<labels.length;i++) checked[i]=selected.contains(apps.get(labels[i]));
        new AlertDialog.Builder(this).setTitle("仅选无敏感数据的应用").setMultiChoiceItems(labels, checked, (dialog,index,on) -> checked[index]=on)
            .setPositiveButton("保存", (d,w) -> {
                selected.clear();
                for(int i=0;i<labels.length;i++) if(checked[i]) selected.add(apps.get(labels[i]));
                scope.setText(selected.isEmpty() ? "尚未选择" : String.join(", ",selected));
            }).setNegativeButton("取消",null).show();
    }
    protected void onResume() { super.onResume(); tick.run(); }
    protected void onPause() { main.removeCallbacks(tick); super.onPause(); }
}
