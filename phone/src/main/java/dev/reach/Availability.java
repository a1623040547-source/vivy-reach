package dev.reach;
import android.app.Service;
import android.content.Intent;
import android.os.*;
public final class Availability extends Service {
  static int status(Bridge bridge, int uid) {
    return bridge!=null && bridge.local!=null && bridge.local.activeFor(uid) ? 1 : 2;
  }
  @Override public IBinder onBind(Intent intent){
    return new Messenger(new Handler(getMainLooper(),m->{
      if(m.what==1 && m.replyTo!=null && "app.vivy.android.dev".equals(getPackageManager().getNameForUid(m.sendingUid)))try{
        m.replyTo.send(Message.obtain(null,1,status(Bridge.instance,m.sendingUid),0));
      }catch(RemoteException ignored){}
      return true;
    })).getBinder();
  }
}
