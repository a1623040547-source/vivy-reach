package dev.reach;

import android.os.*;
import android.view.*;
import android.view.accessibility.AccessibilityNodeInfo;
import android.widget.Button;
import java.util.*;
import java.util.concurrent.CompletableFuture;
import org.json.JSONObject;

/** Binder capability returned only to the calling Activity after an explicit grant. */
final class LocalSession {
    private final Bridge owner;
    private final Messenger peer;
    private final int uid;
    private final Set<String> buttons, fields;
    private final IBinder.DeathRecipient death=this::disconnect;
    private final Runnable expiry=this::expire;
    private Button stop;

    LocalSession(Bridge owner, Messenger peer, int uid, Set<String> buttons, Set<String> fields) {
        this.owner=owner;
        this.peer=peer;
        this.uid=uid;
        this.buttons=buttons;
        this.fields=fields;
    }
    void open(int hours) throws RemoteException {
        peer.getBinder().linkToDeath(death,0);
        stop=new Button(owner);
        stop.setText(R.string.stop_overlay);
        stop.setFilterTouchesWhenObscured(true);
        stop.setOnClickListener(v->owner.stop());
        WindowManager.LayoutParams p=new WindowManager.LayoutParams(-2,-2,
            WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,android.graphics.PixelFormat.TRANSLUCENT);
        p.gravity=Gravity.BOTTOM|Gravity.END;
        owner.getSystemService(WindowManager.class).addView(stop,p);
        owner.until=SystemClock.elapsedRealtime();
        extend(hours);
        Message grant=Message.obtain();
        grant.what=1;
        grant.replyTo=new Messenger(new Handler(Looper.getMainLooper(),this::dispatch));
        peer.send(grant);
    }
    boolean activeFor(int caller) {
        return caller == uid && active();
    }
    boolean active() {
        return owner.local == this && peer.getBinder().isBinderAlive()
            && !owner.allowed.isEmpty() && owner.live(owner.link);
    }
    private boolean dispatch(Message msg) {
        if(msg.sendingUid!=uid || owner.local!=this) return true;
        if(msg.what==2) { owner.stop(); return true; }
        if(msg.what!=1 || msg.replyTo==null) return true;
        if(!activeFor(msg.sendingUid)) { owner.stop(); return true; }
        Messenger dest=msg.replyTo;
        try {
            String payload=msg.getData().getString("request","");
            if(payload.length()>2048) return true;
            JSONObject request=new JSONObject(payload);
            CompletableFuture<JSONObject> result=new CompletableFuture<>();
            result.thenAccept(value->{
                try {
                    if(Bridge.extraStatus!=null && Set.of("status","session").contains(request.optString("op")))
                        value.put("shizuku",Bridge.extraStatus.get());
                    Message response=Message.obtain();
                    response.getData().putString("result",value.put("id",request.optString("id")).toString());
                    dest.send(response);
                } catch(Exception failure) { disconnect(); }
            });
            if ("session".equals(request.optString("op"))) {
                result.complete(scope());
            } else owner.receive(owner.link,request,result);
        } catch(Exception failure) { disconnect(); }
        return true;
    }
    JSONObject scope() throws org.json.JSONException {
        if (!activeFor(uid)) throw new SecurityException();
        return new JSONObject().put("state","active")
            .put("packages",new org.json.JSONArray(new TreeSet<>(owner.allowed)))
            .put("buttons",new org.json.JSONArray(new TreeSet<>(buttons)))
            .put("fields",new org.json.JSONArray(new TreeSet<>(fields)))
            .put("remainingSeconds",Math.max(0,(owner.until-SystemClock.elapsedRealtime())/1000));
    }
    boolean permits(AccessibilityNodeInfo n,String op) {
        if(!active()) return false;
        if(op.equals("forward") || op.equals("backward")) return n.isScrollable();
        boolean input=op.equals("input");
        if(input ? !n.isEditable() : !op.equals("click") || !n.isClickable() || n.isEditable()) return false;
        String label=input ? Objects.toString(n.getHintText(),"") :
            Objects.toString(n.getText(),Objects.toString(n.getContentDescription(),""));
        return !label.isBlank() && label.length()<=64 && !Bridge.RISK.matcher(label).find()
            && (input?fields:buttons).contains(label.trim().toLowerCase(Locale.ROOT));
    }
    void extend(int hours) {
        owner.until+=hours*3600000L;
        owner.main.removeCallbacks(expiry);
        owner.main.postDelayed(expiry,Math.max(0,owner.until-SystemClock.elapsedRealtime()));
    }
    private void expire() { if(owner.local==this) owner.stop(); }
    private void disconnect() { owner.main.post(this::expire); }
    void close() {
        owner.main.removeCallbacks(expiry);
        if(stop!=null && stop.isAttachedToWindow()) owner.getSystemService(WindowManager.class).removeViewImmediate(stop);
        try { peer.getBinder().unlinkToDeath(death,0); } catch(Exception ignored) {}
        try { Message m=Message.obtain(); m.what=2; peer.send(m); } catch(Exception ignored) {}
    }
}
