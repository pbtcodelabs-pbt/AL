package com.pbtcodelabs.missionalarm;
import android.content.*; import android.os.PowerManager; import org.json.*;
public class Rx extends BroadcastReceiver {
  static final long MISSED=3*3600000L; static PowerManager.WakeLock wl;
  public void onReceive(Context c, Intent i){
    String act=String.valueOf(i.getAction());
    if(act.equals("ring")){
      JSONObject o=Store.get(c,"l",i.getIntExtra("id",0)); if(o==null || !Store.on(o)) return;
      Store.prefs(c).edit().remove("check").commit(); Store.rang(c,o); Store.schedule(c,o); ring(c,o.optInt("id")); return;
    }
    if(act.equals("check")){
      JSONObject o=Store.get(c,"l",i.getIntExtra("id",0)); if(o==null || (!Store.on(o) && o.optInt("rep")!=Store.ONCE) || Store.ringing(c)!=0) return;
      Store.prefs(c).edit().putLong("check",System.currentTimeMillis()+60000).commit(); ring(c,o.optInt("id")); return;
    }
    if(act.equals(Intent.ACTION_MY_PACKAGE_REPLACED)) Upd.replaced(c);
    boolean boot=act.contains("BOOT"); long now=System.currentTimeMillis(); int late=0;
    JSONArray a=Store.list(c,"l");
    for(int k=0;k<a.length();k++){ JSONObject o=a.optJSONObject(k); int id=o.optInt("id"); long was=Store.prefs(c).getLong("next"+id,0);
      if(boot && Store.on(o) && was>0 && was<=now && now-was<MISSED){ late=id; Store.rang(c,o); } /* phone was switched off at alarm time */
      Store.schedule(c,o); }
    /* ringing()!=0: phone was switched off while it was ringing */
    if(Store.ringing(c)!=0 || late!=0) ring(c,late);
  }
  static void ring(Context c,int id){
    /* keeps the processor awake until the service has its own lock */
    if(wl==null){ wl=c.getSystemService(PowerManager.class).newWakeLock(PowerManager.PARTIAL_WAKE_LOCK,"alarm:start"); wl.setReferenceCounted(false); } wl.acquire(15000);
    int now=Store.ringing(c); c.startForegroundService(new Intent(c,Svc.class).putExtra("id",now!=0?now:id));
  }
}
