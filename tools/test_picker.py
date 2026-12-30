"""Exercise the actual picker callbacks and stop method on a JVM, with fake UI and links."""
from pathlib import Path
import subprocess
import tempfile


def extract(file, method):
    source = Path(__file__).resolve().parents[1] / "phone/src/main/java/dev/reach"
    text = (source / (file + ".java")).read_text()
    i = text.index("    void " + method + "() {")
    return text[i:text.index("\n    }", i) + 6]


code="""import java.util.*;
import java.util.concurrent.*;
public class Probe {
 static class R {static class string {static int session,picker,save,cancel,empty,no_apps;}}
 static class Link {boolean closed; void close(){closed=true;}}
 static class Bridge {
  static Bridge instance;
  static boolean eligible(String name){return true;}
  Link local=new Link(),link=new Link();String revision="1",signature="x"; Set<String> allowed=Set.of("A"); int note;
  CompletableFuture<String> pending=new CompletableFuture<>();
  void dismiss(){} String reply(String s){return s;}
  @STOP@
 }
 static class WindowManager {static class LayoutParams{static int FLAG_SECURE=1;}}
 static class Intent{static String ACTION_MAIN,CATEGORY_LAUNCHER;Intent(String x){} Intent addCategory(String s){return this;}}
 static class Item{Item activityInfo=this; String packageName;Item(String s){packageName=s;} String loadLabel(Probe pm){return packageName;}}
 boolean empty; List<Item> queryIntentActivities(Intent i,int n){return empty?List.of():List.of(new Item("A"),new Item("B"));}
 Probe getPackageManager(){return this;} void toast(String s){} String getString(int n){return "";}
 Set<String> selected=new HashSet<>(Set.of("A"));Probe scope=this;void setText(String t){}void updateScope(){}
 static class AlertDialog {
  static Builder shown;
  interface Multi{void click(AlertDialog d,int n,boolean b);}
  interface Act{void click(AlertDialog d,int i);}
  static class Builder{
   Multi multi;Act save,cancel;Builder(Probe p){}
   Builder setTitle(String s){return this;}
   Builder setMultiChoiceItems(String[] l,boolean[] b,Multi m){multi=m;return this;}
   Builder setPositiveButton(String s,Act a){save=a;return this;}
   Builder setNegativeButton(String s,Act a){cancel=a;return this;}
   AlertDialog create(){shown=this;return new AlertDialog();}
  }
  AlertDialog getWindow(){return this;} void addFlags(int f){} void show(){}
 }
 @CHOOSE@
 public static void main(String[] args){
  for(String phase : List.of("cancel","changed-cancel","no-apps","unchanged","reverted",
          "add","remove","remote","other-draft","new-link","new-bridge","expired")) {
   Probe p = new Probe();
   Bridge b = Bridge.instance = new Bridge();
   if(phase.equals("remote")) b.local = null;
   if(phase.equals("other-draft")) p.selected.clear();
   p.empty = phase.equals("no-apps");
   AlertDialog.shown = null;
   p.choose();
   var ui = AlertDialog.shown;
   if((ui == null) != p.empty || b.pending == null || b.pending.isDone()) throw new AssertionError(phase);
   if(p.empty) continue;
   boolean cancel = phase.endsWith("cancel");
   if(phase.equals("remove")) ui.multi.click(null,0,false);
   else if(!phase.equals("unchanged") && !phase.equals("cancel")) ui.multi.click(null,1,true);
   if(phase.equals("reverted")) ui.multi.click(null,1,false);
   if(b.pending.isDone()) throw new AssertionError("early revoke: " + phase);
   if(phase.equals("new-bridge")) b = Bridge.instance = new Bridge();
   if(phase.equals("new-link")) {
    b.stop();
    b.link = new Link();
    b.allowed = Set.of("A");
    b.pending = new CompletableFuture<>();
   }
   if(phase.equals("expired")) b.stop();
   var link = b.link;
   var task = b.pending;
   var callback = cancel ? ui.cancel : ui.save;
   if(callback != null) callback.click(null,0);
   boolean revoke = Set.of("add","remove","remote").contains(phase);
   if(revoke) {
    if(!link.closed || !"revoked".equals(task.getNow("")) || !b.allowed.isEmpty() ||
       b.local != null || b.link != null) throw new AssertionError(phase);
   } else if(link != null && (link.closed || task.isDone() || !b.allowed.equals(Set.of("A")))) {
    throw new AssertionError(phase);
   }
   Set<String> expected = switch(phase) {
    case "remove" -> Set.of();
    case "other-draft" -> Set.of("B");
    case "cancel","changed-cancel","unchanged","reverted" -> Set.of("A");
    default -> Set.of("A","B");
   };
   if(!p.selected.equals(expected)) throw new AssertionError(phase);
  }
  System.out.println("Passed 12 picker cases");
 }
}""".replace("@CHOOSE@", extract("Home", "choose")).replace("@STOP@", extract("Bridge", "stop"))

with tempfile.TemporaryDirectory() as tmp:
    path = Path(tmp) / "Probe.java"
    path.write_text(code)
    subprocess.run(["java", str(path)], check=True)
