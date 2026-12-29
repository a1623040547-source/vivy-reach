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
    private static final Map<String,Integer> COPY=Map.of(
        "missing",R.string.shizuku_missing,
        "offline",R.string.shizuku_offline,
        "update",R.string.shizuku_update,
        "unsupported",R.string.shizuku_unsupported,
        "permission",R.string.shizuku_permission,
        "denied",R.string.shizuku_denied,
        "ready",R.string.shizuku_ready);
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
    private final Runnable timeout=()->{end();result.setText(getString(R.string.shizuku_timeout));};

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
            catch(RuntimeException e) { end(); refresh(); result.setText(getString(R.string.shizuku_error)); }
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
        text(getString(R.string.shizuku_intro),15);
        manager=button(getString(R.string.shizuku_open),()->startActivity(getPackageManager().getLaunchIntentForPackage(PlusApp.MANAGER)));
        ask=button(getString(R.string.shizuku_grant),()->{
            if(unlocked() && "permission".equals(PlusApp.state(this))) Shizuku.requestPermission(41);
            else refresh();
        });
        test=button(getString(R.string.shizuku_size),this::probe);
        result=text("",15);
        text(getString(R.string.shizuku_setup),15);
        text(getString(R.string.shizuku_instructions),15);
        button(getString(R.string.shizuku_guide),()->startActivity(new Intent(Intent.ACTION_VIEW,Uri.parse("https://shizuku.rikka.app/guide/setup/"))));
        button(getString(R.string.shizuku_download),()->startActivity(new Intent(Intent.ACTION_VIEW,Uri.parse("https://shizuku.rikka.app/download/"))));
    }
    private void refresh() {
        if(!active) return;
        String s=PlusApp.state(this);
        status.setText(COPY.getOrDefault(s,R.string.shizuku_error));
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
                    catch(Exception e) { value=getString(R.string.shizuku_disconnected); }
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
