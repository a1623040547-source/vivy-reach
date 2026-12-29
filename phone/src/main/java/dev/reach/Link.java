package dev.reach;

import android.security.keystore.*;
import java.io.*;
import java.net.*;
import java.security.*;
import java.security.spec.ECGenParameterSpec;
import java.util.*;
import java.util.concurrent.*;
import javax.net.ssl.*;
import org.json.JSONObject;

final class Link implements AutoCloseable {
    private final Bridge owner;
    private volatile SSLServerSocket server;
    private volatile Socket active;
    private volatile boolean closed;
    volatile String address;
    final String code = UUID.randomUUID().toString().replace("-","").substring(0,20);
    Link(Bridge owner) { this.owner=owner; address=owner.getString(R.string.waiting); }
    public void close() {
        closed=true;
        try { if(server!=null) server.close(); } catch(Exception ignored) {}
        try { if(active!=null) active.close(); } catch(Exception ignored) {}
    }
    void listen() {
        String alias = "reach";
        try {
            KeyStore ks=KeyStore.getInstance("AndroidKeyStore");
            ks.load(null);
            KeyPairGenerator gen=KeyPairGenerator.getInstance("EC","AndroidKeyStore");
            gen.initialize(new KeyGenParameterSpec.Builder(alias,KeyProperties.PURPOSE_SIGN|KeyProperties.PURPOSE_VERIFY)
                .setAlgorithmParameterSpec(new ECGenParameterSpec("secp256r1"))
                // Conscrypt hashes TLS transcripts itself. Keystore signs the resulting digest.
                .setDigests(KeyProperties.DIGEST_SHA256, KeyProperties.DIGEST_NONE).build());
            gen.generateKeyPair();
            KeyManagerFactory km=KeyManagerFactory.getInstance(KeyManagerFactory.getDefaultAlgorithm());
            km.init(ks,null);
            SSLContext context=SSLContext.getInstance("TLSv1.3");
            context.init(km.getKeyManagers(),null,null);
            String pin=android.util.Base64.encodeToString(MessageDigest.getInstance("SHA-256")
                .digest(ks.getCertificate(alias).getEncoded()),android.util.Base64.NO_WRAP);
            List<String> ips=new ArrayList<>();
            for(NetworkInterface nic:Collections.list(NetworkInterface.getNetworkInterfaces()))
                for(InetAddress ip:Collections.list(nic.getInetAddresses()))
                    if(ip instanceof Inet4Address && ip.isSiteLocalAddress()) ips.add(ip.getHostAddress());
            if(closed) return;
            server=(SSLServerSocket)context.getServerSocketFactory().createServerSocket(47831,2);
            server.setEnabledProtocols(new String[]{"TLSv1.3"});
            address=owner.getString(R.string.address,ips,pin,code);
            while(!closed) {
                try (Socket s=server.accept()) {
                    active=s;
                    if(closed || !s.getInetAddress().isSiteLocalAddress()) continue;
                    s.setSoTimeout(4000);
                    String input=new DataInputStream(s.getInputStream()).readUTF();
                    if(input.length()>2048) continue;
                    JSONObject req=new JSONObject(input);
                    if(!MessageDigest.isEqual(code.getBytes(),req.getString("code").getBytes())) continue;
                    CompletableFuture<JSONObject> answer=new CompletableFuture<>();
                    owner.main.post(() -> owner.receive(this,req,answer));
                    JSONObject out=answer.get(40,TimeUnit.SECONDS).put("id",req.optString("id"));
                    new DataOutputStream(s.getOutputStream()).writeUTF(out.toString());
                } catch(Exception e) {
                    if(!closed) Thread.sleep(200);
                } finally { active=null; }
            }
        } catch(Exception e) {
            if(!closed) owner.main.post(() -> owner.failed(this));
        } finally { close(); }
    }
}
