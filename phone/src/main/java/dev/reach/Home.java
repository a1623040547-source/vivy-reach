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
    TextView info;
    final Handler main = new Handler(Looper.getMainLooper());
    final Runnable tick = new Runnable() {
        public void run() {
            Bridge b = Bridge.instance;
            String status = b == null ? "服务未开启" : b.status();
            if (!info.getText().toString().equals(status)) info.setText(status);
            main.postDelayed(this, 1000);
        }
    };
    TextView label(String text, int size) {
        TextView v = new TextView(this);
        v.setTextSize(size);
        v.setTextColor(0xff123f43);
        v.setPadding(0,18,0,18);
        v.setText(text);
        body.addView(v);
        return v;
    }
    void button(String text, Runnable action) {
        Button v = new Button(this);
        v.setText(text);
        v.setFilterTouchesWhenObscured(true);
        v.setOnClickListener(x -> action.run());
        body.addView(v);
    }
    public void onCreate(Bundle saved) {
        super.onCreate(saved);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_SECURE);
        ScrollView page = new ScrollView(this);
        body = new LinearLayout(this);
        body.setOrientation(LinearLayout.VERTICAL);
        body.setPadding(48,110,48,140);
        page.addView(body);
        setContentView(page);
        label("Reach  /  执行手机",26);
        label(getString(R.string.disclosure),15);
        button("1   前往系统无障碍设置", () -> startActivity(new Intent(android.provider.Settings.ACTION_ACCESSIBILITY_SETTINGS)));
        button("2   选择测试应用", this::choose);
        button("3   开放 15 分钟 · 逐步确认", () -> {
            if (Bridge.instance != null && !selected.isEmpty()) Bridge.instance.begin(Set.copyOf(selected));
            else Toast.makeText(this,"请先开启服务并选择应用",Toast.LENGTH_LONG).show();
        });
        button("停止并清除配对", () -> { if (Bridge.instance != null) Bridge.instance.stop(); });
        info = label("",16);
        label("请在可信局域网或 VPN 内将地址、指纹和临时口令填入 Vivy → Skills → Reach。不要发到聊天。会话中更换范围需重新开启。",14);
        button("撤销无障碍权限", () -> {
            Bridge b = Bridge.instance;
            if (b != null) { b.stop(); b.disableSelf(); }
        });
    }
    void choose() {
        if (Bridge.instance != null) Bridge.instance.stop();
        TreeMap<String,String> apps = new TreeMap<>();
        var pm = getPackageManager();
        for (var item : pm.queryIntentActivities(new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER),0)) {
            String p = item.activityInfo.packageName;
            if (Bridge.eligible(p)) apps.put(item.loadLabel(pm)+" · "+p,p);
        }
        String[] labels = apps.keySet().toArray(new String[0]);
        boolean[] checked = new boolean[labels.length];
        for (int i=0;i<labels.length;i++) checked[i]=selected.contains(apps.get(labels[i]));
        new AlertDialog.Builder(this).setTitle("仅选无敏感数据的应用").setMultiChoiceItems(labels, checked, null)
            .setPositiveButton("保存", (d,w) -> {
                selected.clear();
                for(int i=0;i<labels.length;i++) if(checked[i]) selected.add(apps.get(labels[i]));
            }).setNegativeButton("取消",null).show();
    }
    protected void onResume() { super.onResume(); tick.run(); }
    protected void onPause() { main.removeCallbacks(tick); super.onPause(); }
}
