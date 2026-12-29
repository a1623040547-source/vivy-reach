package dev.reach;

import android.app.*;
import android.content.*;
import android.os.*;
import android.view.*;
import android.widget.*;
import java.io.*;
import java.net.*;
import java.security.*;
import java.security.cert.X509Certificate;
import java.util.*;
import java.util.concurrent.*;
import javax.net.ssl.*;
import org.json.*;

/** Private emulator only. The service must already have been enabled in Settings.
 * Instrument only our app. Never interact with system permission dialogs. */
public final class Probe extends Instrumentation {
    final String amber="dev.sample.amber", jade="dev.sample.jade";
    Bridge b;
    Link link;
    String ip;
    SSLContext ctx;
    int seq;
    StringBuilder report=new StringBuilder();
    public void onCreate(Bundle args) { super.onCreate(args); start(); }
    public void onStart() {
        Bundle result=new Bundle();
        try {
            if(!Build.MODEL.contains("sdk") || !Build.HARDWARE.startsWith("ranchu")) throw new AssertionError("isolated emulator required");
            Home h=(Home)startActivitySync(new Intent(getTargetContext(),Home.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
            for(int n=0;n<900 && b==null;n++) { runOnMainSync(()-> b=Bridge.instance); Thread.sleep(100); }
            if(b==null) throw new AssertionError("enable Reach in system settings first");
            runOnMainSync(() -> {
                h.selected.clear();
                h.selected.addAll(Set.of(amber,jade));
                for(int i=0;i<h.body.getChildCount();i++) {
                    View v=h.body.getChildAt(i);
                    if(v instanceof Button && ((Button)v).getText().toString().equals(h.getString(R.string.pair))) v.performClick();
                }
                link=b.link;
            });
            for(int n=0;n<100 && !link.address.contains("Fingerprint");n++) Thread.sleep(150);
            if(!link.address.contains("Fingerprint")) throw new AssertionError("listener failed");
            ip=link.address.split("\\[")[1].split("[,\\]]")[0];
            String pin=link.address.split("Fingerprint ")[1].split("\n")[0];
            ctx=SSLContext.getInstance("TLSv1.3");
            ctx.init(null,new TrustManager[]{new X509TrustManager(){
                public X509Certificate[] getAcceptedIssuers(){return new X509Certificate[0];}
                public void checkClientTrusted(X509Certificate[] c,String a) {throw new AssertionError();}
                public void checkServerTrusted(X509Certificate[] c,String a) throws java.security.cert.CertificateException {
                    try {
                        String hash=Base64.getEncoder().encodeToString(MessageDigest.getInstance("SHA-256").digest(c[0].getEncoded()));
                        if(!hash.equals(pin)) throw new AssertionError("pin mismatch");
                    } catch(GeneralSecurityException e){throw new java.security.cert.CertificateException(e);}
                }
            }},null);
            run();
            result.putString("report",report.toString());
            finish(Activity.RESULT_OK,result);
        } catch(Throwable e) {
            String failure=e.getClass().getSimpleName()+" at "+e.getStackTrace()[0];
            if(e instanceof AssertionError) failure+=" "+e.getMessage();
            result.putString("failure",report+" "+failure);
            finish(Activity.RESULT_CANCELED,result);
        }
    }
    JSONObject req(String pkg,String op) throws Exception {
        return new JSONObject().put("id","reachQA_"+(++seq)).put("pkg",pkg).put("op",op);
    }
    JSONObject call(JSONObject q,String expected,int button) throws Exception {
        try(SSLSocket s=(SSLSocket)ctx.getSocketFactory().createSocket(ip,47831)) {
            s.setSoTimeout(12000);
            new DataOutputStream(s.getOutputStream()).writeUTF(q.put("code",link.code).toString());
            if(button>=0) {
                Thread.sleep(800);
                for(int i=0;i<35;i++){
                    boolean[] clicked={false};
                    runOnMainSync(()->{
                        if(b.panel!=null && b.link==link && b.allowed.equals(Set.of(amber,jade))) {
                            ViewGroup controls=(ViewGroup)((ViewGroup)b.panel).getChildAt(1);
                            controls.getChildAt(button).performClick();
                            clicked[0]=true;
                        }
                    });
                    if(clicked[0]) break;
                    Thread.sleep(100);
                }
            }
            JSONObject r=new JSONObject(new DataInputStream(s.getInputStream()).readUTF());
            String state=r.getString("state");
            report.append(q.getString("op")).append("=").append(state).append(" ");
            if(!state.equals(expected)) throw new AssertionError("expected "+expected);
            return r;
        }
    }
    JSONObject observe() throws Exception {
        Thread.sleep(700);
        return call(req(amber,"observe"),"observed",2);
    }
    JSONObject action(JSONObject f,String op,String flag) throws Exception {
        JSONArray nodes=f.getJSONArray("nodes");
        for(int i=0;i<nodes.length();i++){
            JSONObject row=nodes.getJSONObject(i);
            if(row.getBoolean(flag) && (!flag.equals("click") || row.getString("label").toLowerCase().contains("color")))
                return req(amber,op).put("node",i).put("revision",f.getString("revision"));
        }
        throw new AssertionError("missing "+flag);
    }
    void run() throws Exception {
        call(req("dev.reach","observe"),"denied",-1);
        call(req(amber,"launch"),"rejected",0);
        JSONObject first=req(amber,"launch");
        call(first,"requested",2);
        Thread.sleep(1300);
        call(first,"duplicate",-1);
        call(req(amber,"status").put("id",first.getString("id")),"requested",-1);
        JSONObject f=observe();
        JSONObject input=action(f,"input","input").put("value","Amber");
        call(input,"requested",2);
        call(action(f,"input","input").put("value","Jade"),"blocked_or_stale",-1);
        call(action(observe(),"click","click"),"requested",2);
        JSONObject after=observe();
        if(!after.toString().contains("Color Amber")) throw new AssertionError("no visible change");
        call(action(after,"forward","scroll"),"requested",2);
        call(req(jade,"launch"),"requested",2);
        Thread.sleep(1600);
        call(req(jade,"observe"),"observed",2);
        call(req(amber,"observe"),"blocked_or_stale",-1);
        runOnMainSync(()->b.stop());
        if(b.link!=null || b.live(link) || !b.allowed.isEmpty()) throw new AssertionError("authorization retained");
        long start=SystemClock.elapsedRealtime();
        for(int i=0;i<20;i++) {
            if(linkClosed()) {
                report.append("revoked socketClosedMs=").append(SystemClock.elapsedRealtime()-start);
                return;
            }
            try { call(req(jade,"status"),"unknown",-1); throw new AssertionError("request after revoke"); }
            catch(IOException expected) {}
            Thread.sleep(100);
        }
        throw new AssertionError("port remained open");
    }
    boolean linkClosed() {
        try(Socket s=new Socket(ip,47831)) {return false;} catch(IOException expected){return true;}
    }
}
