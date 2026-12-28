package dev.reach;

import java.util.concurrent.TimeUnit;

/** Runs only in a non-daemon Shizuku UserService after the local button press. */
public final class DisplayProbe extends IDisplayProbe.Stub {
    public DisplayProbe() {}
    public void destroy() { System.exit(0); }

    public String size() {
        if(android.os.Process.myUid()!=2000) return "unsupported";
        Process p=null;
        try {
            p=new ProcessBuilder("/system/bin/wm","size").start();
            if(!p.waitFor(3,TimeUnit.SECONDS) || p.exitValue()!=0) return "failed";
            StringBuilder result=new StringBuilder();
            try(var in=new java.io.BufferedReader(new java.io.InputStreamReader(p.getInputStream()))) {
                for(String row;(row=in.readLine())!=null && result.length()<120;) {
                    if(row.matches("(Physical|Override) size: [0-9]{1,5}x[0-9]{1,5}")) result.append(row).append("\n");
                }
            }
            return result.length()==0?"unavailable":result.toString().trim();
        } catch(Exception e) { return "failed"; }
        finally { if(p!=null && p.isAlive()) p.destroyForcibly(); }
    }
}
