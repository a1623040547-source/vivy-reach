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
    Button settings, stop, revoke, extend;
    private boolean introduction;
    private boolean here, fromHost;
    final List<View> connectedViews=new ArrayList<>(), selectedViews=new ArrayList<>();
    void updateScope() {
        boolean enabled=Bridge.instance!=null;
        for(View view:connectedViews) view.setVisibility(enabled ? View.VISIBLE : View.GONE);
        for(View view:selectedViews) view.setVisibility(enabled && !selected.isEmpty() ? View.VISIBLE : View.GONE);
        if(extend!=null) extend.setVisibility(enabled && Bridge.instance.local!=null ? View.VISIBLE : View.GONE);
    }
    final Handler main = new Handler(Looper.getMainLooper());
    final Runnable tick = new Runnable() {
        public void run() {
            Bridge b = Bridge.instance;
            if (introduction) {
                if (b == null) {
                    main.postDelayed(this, 1000);
                    return;
                }
                // A return from Settings can activate the service after onResume.
                // Protect the window before creating any session or audit views.
                showProtectedControls();
            }
            String status = b == null ? getString(R.string.service_off) : b.link == null
                ? getString(R.string.service_on, getString(b.note)) : b.sessionStatus();
            settings.setVisibility(b == null ? View.VISIBLE : View.GONE);
            stop.setVisibility(b != null && b.link != null ? View.VISIBLE : View.GONE);
            revoke.setVisibility(b == null ? View.GONE : View.VISIBLE);
            updateScope();
            String recent=getSharedPreferences("audit",0).getString("recent","");
            if (recent.isEmpty()) recent=getString(R.string.empty_activity);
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
        body.addView(v,new LinearLayout.LayoutParams(-2,-2));
        return v;
    }
    void primary(Button b) {
        b.setTextColor(0xffffffff);
        b.setBackgroundTintList(android.content.res.ColorStateList.valueOf(0xff171719));
        b.setLayoutParams(new LinearLayout.LayoutParams(-1,-2));
    }
    Button textButton(String title,Runnable action) {
        Button b=button(title,action);
        b.setBackgroundTintList(null);
        var attr=new android.util.TypedValue();
        getTheme().resolveAttribute(android.R.attr.selectableItemBackground,attr,true);
        b.setBackgroundResource(attr.resourceId);
        b.setGravity(Gravity.START | Gravity.CENTER_VERTICAL);
        b.setPadding(dp(4),0,dp(4),0);
        return b;
    }
    public void onCreate(Bundle saved) {
        super.onCreate(saved);
        here="app.vivy.android.dev".equals(getCallingPackage()) && getIntent().hasExtra("reach.return");
        fromHost="app.vivy.action.OPEN_V1".equals(getIntent().getAction());
        introduction=!getIntent().hasExtra("reach.return") && Bridge.instance==null;
        if(!introduction) getWindow().addFlags(WindowManager.LayoutParams.FLAG_SECURE);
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
        if (introduction) {
            heading(R.string.app_name,26);
            label(getString(R.string.intro),16);
            label(getString(R.string.disclosure),15);
            heading(R.string.setup,18);
            label(getString(R.string.service_off),15);
            primary(settingsButton());
            enhancementButton();
            if (fromHost) textButton(getString(R.string.back), this::finish);
            return;
        }
        showProtectedControls();
    }
    private void enhancementButton() {
        Intent extra=new Intent().setClassName(this,"dev.reach.Enhancement");
        if(extra.resolveActivityInfo(getPackageManager(),0)!=null)
            button(getString(R.string.enhancement),()->startActivity(extra));
    }
    private Button settingsButton() {
        return button(getString(R.string.settings), () -> {
            try { startActivity(new Intent(android.provider.Settings.ACTION_ACCESSIBILITY_SETTINGS)); }
            catch(ActivityNotFoundException | SecurityException unavailable) { toast(getString(R.string.settings_error)); }
        });
    }
    private void showProtectedControls() {
        if (introduction) getWindow().addFlags(WindowManager.LayoutParams.FLAG_SECURE);
        introduction=false;
        body.removeAllViews();
        heading(here ? R.string.task_title : R.string.app_name,26);
        if (!here) label(getString(R.string.intro),16);
        info = label("",15);
        stop=button(getString(R.string.stop), this::stopSession);

        label(getString(R.string.disclosure),15);
        enhancementButton();
        settings=settingsButton();
        primary(settings);
        int connectedStart=body.getChildCount();
        if (!here && !fromHost) heading(R.string.remote,20);
        if (!here && !fromHost) label(getString(R.string.remote_tip),14);
        if (here || !fromHost) {
            button(getString(R.string.choose), this::choose);
            scope=label(getString(R.string.empty),14);
            scope.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);
            for(int i=connectedStart;i<body.getChildCount();i++) connectedViews.add(body.getChildAt(i));
            int selectedStart=body.getChildCount();
            if(here) {
                heading(R.string.controls,18);
                label(getString(R.string.controls_tip),15);
                EditText buttons=field(R.string.tap_label, R.string.tap_hint);
                EditText fields=field(R.string.type_label, R.string.type_hint);
                Spinner duration=new Spinner(this);
                describe(duration,R.string.duration);
                duration.setAdapter(new ArrayAdapter<>(this,android.R.layout.simple_spinner_dropdown_item,
                        new String[]{getString(R.string.one_hour),getString(R.string.four_hours),getString(R.string.eight_hours)}));
                body.addView(duration);
                Button allow=button(getString(R.string.allow), () -> {
                    Bridge b=Bridge.instance;
                    if(b==null || selected.isEmpty()) { toast(getString(R.string.missing)); return; }
                    try {
                        Messenger callback=getIntent().getParcelableExtra("reach.return",Messenger.class);
                        if(callback==null || !callback.getBinder().isBinderAlive()) {
                            toast(getString(R.string.ended));
                            return;
                        }
                        int uid=getPackageManager().getPackageUid(getCallingPackage(),0);
                        b.startLocal(Set.copyOf(selected),names(buttons),names(fields),
                            new int[]{1,4,8}[duration.getSelectedItemPosition()],callback,uid);
                        setResult(RESULT_OK);
                        finish();
                    } catch(IllegalArgumentException ex) {
                        toast(getString(R.string.invalid));
                    } catch(Exception ex) { toast(getString(R.string.failed)); }
                });
                primary(allow);
            } else {
                button(getString(R.string.pair), () -> {
                    if (Bridge.instance != null && !selected.isEmpty()) Bridge.instance.begin(Set.copyOf(selected));
                    else Toast.makeText(this,getString(R.string.missing),Toast.LENGTH_LONG).show();
                });
            }
            for(int i=selectedStart;i<body.getChildCount();i++) selectedViews.add(body.getChildAt(i));
        }
        if(here) textButton(getString(R.string.cancel), this::finish);
        else if(fromHost) textButton(getString(R.string.back), this::finish);
        if((!here || !"app.vivy.action.OPEN_V1".equals(getIntent().getAction())) && Bridge.instance!=null && Bridge.instance.local!=null) {
            extend=textButton(getString(R.string.extend), () -> {
                Bridge b=Bridge.instance;
                if(b!=null && b.local!=null && b.live(b.link)) {
                    b.local.extend(1);
                    toast(getString(R.string.extended));
                    if(here) finish();
                } else toast(getString(R.string.expired));
            });
        }
        revoke=textButton(getString(R.string.revoke), () -> {
            Bridge b = Bridge.instance;
            if (b != null) { b.stop(); b.disableSelf(); }
        });
        if(!here) textButton(getString(R.string.recent), () ->
            audit.setVisibility(audit.isShown() ? View.GONE : View.VISIBLE));
        audit=label("",14);
        audit.setVisibility(View.GONE);
    }
    void stopSession() { if (Bridge.instance != null) Bridge.instance.stop(); }
    void toast(String message) { Toast.makeText(this,message,Toast.LENGTH_LONG).show(); }
    void heading(int title,int size) {
        TextView text=label(getString(title),size);
        text.setTypeface(android.graphics.Typeface.DEFAULT_BOLD);
        text.setAccessibilityHeading(true);
    }
    void describe(View view,int caption) {
        view.setId(View.generateViewId());
        label(getString(caption),14).setLabelFor(view.getId());
        view.setMinimumHeight(dp(48));
    }
    EditText field(int caption,int hint) {
        EditText input=new EditText(this);
        describe(input,caption);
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
        // A fresh task may be choosing its own draft while another task is running.
        Bridge owner = Bridge.instance;
        Link editing = owner != null && owner.allowed.equals(selected) ? owner.link : null;
        TreeMap<String,String> apps = new TreeMap<>(String.CASE_INSENSITIVE_ORDER);
        var pm = getPackageManager();
        for (var item : pm.queryIntentActivities(new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER),0)) {
            String p = item.activityInfo.packageName;
            if (Bridge.eligible(p)) apps.put(item.loadLabel(pm)+" · "+p,p);
        }
        if(apps.isEmpty()) { toast(getString(R.string.no_apps)); return; }
        String[] labels = apps.keySet().toArray(new String[0]);
        boolean[] checked = new boolean[labels.length];
        for (int i=0;i<labels.length;i++) checked[i]=selected.contains(apps.get(labels[i]));
        AlertDialog picker=new AlertDialog.Builder(this).setTitle(getString(R.string.picker)).setMultiChoiceItems(labels, checked, (dialog,index,on) -> checked[index]=on)
            .setPositiveButton(getString(R.string.save), (d,w) -> {
                Set<String> next = new TreeSet<>();
                for (int i=0;i<labels.length;i++) if (checked[i]) next.add(apps.get(labels[i]));
                if (next.equals(selected)) return;
                // Never revoke a replacement session, even if it has the same scope.
                if (editing != null && Bridge.instance == owner && owner.link == editing) owner.stop();
                selected.clear();
                selected.addAll(next);
                updateScope();
                scope.setText(selected.isEmpty() ? getString(R.string.empty) : String.join(", ",selected));
            }).setNegativeButton(getString(R.string.cancel),null).create();
        picker.getWindow().addFlags(WindowManager.LayoutParams.FLAG_SECURE);
        picker.show();
    }
    protected void onResume() { super.onResume(); tick.run(); }
    protected void onPause() { main.removeCallbacks(tick); super.onPause(); }
}
