package com.pbtcodelabs.missionalarm;
import android.content.*; import android.media.MediaPlayer; import android.os.*; import android.util.Log;
/* A tone can be only a part of its file: "from<id>" and "to<id>" in milliseconds. The file itself is never changed, so the part can be chosen again.
   Keeps a looping player inside that part. If anything here fails the player simply goes on with the whole file: an alarm is never silent because of this */
class Clip implements Runnable {
  final MediaPlayer m; final int from, to; final Handler h=new Handler(Looper.getMainLooper()); long wait;
  Clip(MediaPlayer m,int from,int to){ this.m=m; this.from=from; this.to=to; }
  static int from(Context c,int id){ return Store.prefs(c).getInt("from"+id,0); }
  static int to(Context c,int id){ return Store.prefs(c).getInt("to"+id,0); }
  static void save(Context c,int id,int from,int to){ SharedPreferences.Editor e=Store.prefs(c).edit(); if(to<=from) e.remove("from"+id).remove("to"+id); else e.putInt("from"+id,from).putInt("to"+id,to); e.commit(); }
  /* after prepare(), before start() */
  static void keep(Context c,MediaPlayer m,int id){ int a=from(c,id), b=to(c,id); if(b>a) new Clip(m,a,b).begin(); }
  void begin(){ try{ back(); h.post(this); }catch(Exception e){} }
  void back(){ m.seekTo(from,MediaPlayer.SEEK_CLOSEST); wait=SystemClock.uptimeMillis()+500; }
  public void run(){ try{ int p=m.getCurrentPosition(), end=Math.min(to,m.getDuration()-150); if(SystemClock.uptimeMillis()>wait && m.isPlaying() && (p>=end || p<from-400)){ Log.i("Clip","at "+p+" back to "+from); back(); } }catch(Exception e){ return; } h.postDelayed(this,50); }
}
