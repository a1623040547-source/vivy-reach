package dev.reach;

import android.app.Application;
import android.content.Context;
import android.content.pm.PackageManager;
import rikka.shizuku.Shizuku;
import rikka.shizuku.ShizukuProvider;

public final class PlusApp extends Application {
    static final String MANAGER="moe.shizuku.privileged.api";
    @Override protected void attachBaseContext(Context base) {
        super.attachBaseContext(base);
        ShizukuProvider.disableAutomaticSuiInitialization();
    }

    static String state(Context c) {
        try {
            c.getPackageManager().getApplicationInfo(MANAGER,0);
            if(!Shizuku.pingBinder()) return "offline";
            if(Shizuku.getVersion()<13) return "update";
            if(Shizuku.getUid()!=2000) return "unsupported";
            if(Shizuku.checkSelfPermission()==PackageManager.PERMISSION_GRANTED) return "ready";
            return Shizuku.shouldShowRequestPermissionRationale()?"denied":"permission";
        } catch(PackageManager.NameNotFoundException e) { return "missing"; }
        catch(RuntimeException e) { return "offline"; }
    }
    public void onCreate() {
        super.onCreate();
        Bridge.extraStatus=() -> state(this);
    }
}
