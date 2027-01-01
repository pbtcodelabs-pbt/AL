package com.pbtcodelabs.missionalarm;
import android.app.*; import android.content.*; import android.media.*; import android.net.Uri; import android.os.*; import android.provider.Settings; import java.io.File; import org.json.JSONObject;
public class Svc extends Service {
  /* quiet: person is speaking. soft: camera is open. freeUntil: emergency dialler may stay in front */
  static boolean quiet, soft, visible; static MediaPlayer mp; static long hidden, freeUntil, since; static boolean rise;
  /* "rise": from very soft to full in one minute */
  static float vol(boolean low){ return low?Math.min(.12f,gain):gain*(rise?Math.min(1f,.12f+.88f*(System.currentTimeMillis()-since)/60000f):1f); }
  /* the chosen tone's own volume; 1 when that tone could not be played and another takes its place */
  static float gain=1;
  final Handler h=new Handler(Looper.getMainLooper()); PowerManager.WakeLock wl; boolean buzzing;
  final Runnable keep=new Runnable(){ public void run(){
    AudioManager a=getSystemService(AudioManager.class); long now=System.currentTimeMillis();
    boolean call=a.getMode()!=AudioManager.MODE_NORMAL, low=soft || now<freeUntil || checking(Svc.this);
    if(!call && !quiet) try{ a.setStreamVolume(AudioManager.STREAM_ALARM,a.getStreamMaxVolume(AudioManager.STREAM_ALARM),0); }catch(Exception e){}
    try{ if(mp!=null){ float v=vol(low); mp.setVolume(v,v); if(call || quiet){ if(mp.isPlaying()) mp.pause(); } else if(!mp.isPlaying()) mp.start(); } }catch(Exception e){}
    buzz(!call && !quiet && !low);
    if(wl!=null) wl.acquire(600000);
    /* needs "display over other apps" */
    if(!visible && !call && now>freeUntil && now-hidden>2000 && Settings.canDrawOverlays(Svc.this)) front(Svc.this);
    if(visible!=calm && (visible || now-hidden>2000)){ calm=visible; try{ startForeground(1,note(!calm)); }catch(Exception e){} }
    h.postDelayed(this,1000); }};
  void buzz(boolean on){ if(on==buzzing) return; buzzing=on;
    try{ Vibrator v=getSystemService(Vibrator.class); if(on) v.vibrate(VibrationEffect.createWaveform(new long[]{0,600,500},0),new AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_ALARM).build()); else v.cancel(); }catch(Exception e){} }
  /* true during the gentle minute of the "are you awake?" question; after it the full alarm starts */
  static boolean checking(Context c){ long t=Store.prefs(c).getLong("check",0); if(t==0) return false; if(t>System.currentTimeMillis()) return true; Store.prefs(c).edit().remove("check").commit(); return false; }
  static void front(Context c){ try{ c.startActivity(new Intent(c,Ring.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK|Intent.FLAG_ACTIVITY_REORDER_TO_FRONT)); }catch(Exception e){} }
  static void quiet(boolean q){ quiet=q; try{ if(mp!=null){ if(q) mp.pause(); else mp.start(); } }catch(Exception e){} }
  static void soft(boolean q){ soft=q; float v=vol(q); try{ if(mp!=null) mp.setVolume(v,v); }catch(Exception e){} }
  /* loud: opens the alarm screen. Once that screen is in front a quiet one takes over, so no banner covers the clock */
  boolean calm;
  Notification note(boolean loud){
    String c=loud?"ring3":"ring4"; NotificationChannel ch=new NotificationChannel(c,loud?"الارم":"الارم بج رہا ہے",loud?NotificationManager.IMPORTANCE_HIGH:NotificationManager.IMPORTANCE_LOW); ch.setSound(null,null); ch.enableVibration(false); ch.setLockscreenVisibility(Notification.VISIBILITY_PUBLIC);
    getSystemService(NotificationManager.class).createNotificationChannel(ch); PendingIntent p=PendingIntent.getActivity(this,1,new Intent(this,Ring.class),PendingIntent.FLAG_IMMUTABLE);
    Notification.Builder b=new Notification.Builder(this,c).setSmallIcon(R.drawable.icon_note).setColor(Ui.ACC).setContentTitle("مشن الارم").setContentText("بند کرنے کے لیے مشن مکمل کریں").setCategory(Notification.CATEGORY_ALARM).setOngoing(true).setContentIntent(p);
    if(loud) b.setFullScreenIntent(p,true); return b.build(); }
  public int onStartCommand(Intent i,int f,int s){
    int id=i!=null?i.getIntExtra("id",0):Store.ringing(this);
    boolean already=mp!=null && id==Store.ringing(this);
    if(id!=0) Store.ringing(this,id);
    calm=false; startForeground(1,note(true));
    if(id==0){ stopSelf(); return START_NOT_STICKY; }
    if(already) return START_STICKY;
    if(wl==null){ wl=getSystemService(PowerManager.class).newWakeLock(PowerManager.PARTIAL_WAKE_LOCK,"alarm:ring"); wl.setReferenceCounted(false); }
    wl.acquire(600000);
    if(mp!=null){ mp.release(); mp=null; } quiet=soft=false; freeUntil=0;
    JSONObject o=Store.get(this,"l",id); since=System.currentTimeMillis(); rise=o!=null && o.optBoolean("rise"); int snd=o==null?0:o.optInt("snd"); File own=Store.file(this,"snd",snd), old=Store.file(this,"sound",id); gain=Store.loud(this,snd);
    if(snd>0){ if(own.exists()) mp=play(Uri.fromFile(own),snd); if(mp==null) gain=1; }
    if(mp==null && snd==0 && old.exists()) mp=play(Uri.fromFile(old)); /* alarms made in version 2 */
    if(mp==null && snd!=-1) mp=play(RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM));
    /* the phone's own tones can be unreadable after a restart until it is unlocked; this one never is */
    if(mp==null) try{ mp=play(Uri.fromFile(bell(this))); }catch(Exception e){}
    h.removeCallbacks(keep); h.post(keep); return START_STICKY;
  }
  static File bell(Context c) throws java.io.IOException {
    File f=Store.file(c,"bell",3); if(f.length()>1000) return f;
    byte[] b=new byte[16000*2*2]; double[] note={880,1175,880,1175};
    for(int i=0;i<32000;i++){ int k=i/3200; double t=(i%3200)/16000.0, v=0; if(k<4){ double w=2*Math.PI*note[k]*t; v=(Math.sin(w)+.5*Math.sin(2*w)+.3*Math.sin(3*w))/1.5*Math.min(1,Math.min(t*200,(.2-t)*200)); }
      int x=(int)(v*30000); b[2*i]=(byte)x; b[2*i+1]=(byte)(x>>8); }
    Store.wav(f,b); return f;
  }
  MediaPlayer play(Uri u){ return play(u,0); }
  /* id: the person's own tone, which may be only a part of its file */
  MediaPlayer play(Uri u,int id){ if(u==null) return null; MediaPlayer m=new MediaPlayer(); try{ m.setAudioAttributes(new AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_ALARM).build()); m.setDataSource(this,u); m.setLooping(true); m.prepare(); m.setVolume(vol(false),vol(false)); if(id>0) Clip.keep(this,m,id); m.start(); return m; }catch(Exception e){ m.release(); return null; } }
  public void onDestroy(){ h.removeCallbacks(keep); buzz(false); if(mp!=null){ mp.release(); mp=null; } if(wl!=null && wl.isHeld()) wl.release(); }
  public IBinder onBind(Intent i){ return null; }
}
