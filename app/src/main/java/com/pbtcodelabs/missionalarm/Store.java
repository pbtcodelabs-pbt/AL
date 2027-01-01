package com.pbtcodelabs.missionalarm;
import android.app.*; import android.content.*; import java.io.*; import java.util.Calendar; import org.json.*;
/* everything lives in device-protected storage so it works after a restart, before unlock */
class Store {
  static Context dp(Context c){ return c.createDeviceProtectedStorageContext(); }
  static SharedPreferences prefs(Context c){ return dp(c).getSharedPreferences("a",0); }
  static int ringing(Context c){ return prefs(c).getInt("ringing",0); }
  static void ringing(Context c,int id){ prefs(c).edit().putInt("ringing",id).commit(); }
  /* lists: "l" alarms, "v" mission voices, "s" alarm tones, "p" photos */
  static JSONArray list(Context c,String k){ try{ return new JSONArray(prefs(c).getString(k,"[]")); }catch(JSONException e){ return new JSONArray(); } }
  static void save(Context c,String k,JSONArray a){ prefs(c).edit().putString(k,a.toString()).commit(); }
  static JSONObject get(Context c,String k,int id){ JSONArray a=list(c,k); for(int i=0;i<a.length();i++) if(a.optJSONObject(i).optInt("id")==id) return a.optJSONObject(i); return null; }
  static void remove(Context c,String k,int id){ JSONArray a=list(c,k), n=new JSONArray(); for(int i=0;i<a.length();i++) if(a.optJSONObject(i).optInt("id")!=id) n.put(a.optJSONObject(i)); save(c,k,n); }
  static void put(Context c,String k,JSONObject o){ JSONArray a=list(c,k); for(int i=0;i<a.length();i++) if(a.optJSONObject(i).optInt("id")==o.optInt("id")){ try{ a.put(i,o); }catch(JSONException e){} save(c,k,a); return; } save(c,k,a.put(o)); }
  /* always unique, even for two items saved in the same second */
  static int newId(Context c){ int id=Math.max((int)(System.currentTimeMillis()/1000),prefs(c).getInt("lastId",0)+1); prefs(c).edit().putInt("lastId",id).commit(); return id; }
  static boolean used(Context c,String kind,int id){
    JSONArray a=list(c,"l");
    for(int i=0;i<a.length();i++){ JSONObject o=a.optJSONObject(i);
      if(kind.equals("v") && kind(o).equals("v") && o.optInt("voice")==id) return true;
      if(kind.equals("s") && o.optInt("snd")==id) return true;
      JSONArray p=o.optJSONArray("photos"); if(kind.equals("p") && p!=null) for(int k=0;k<p.length();k++) if(p.optInt(k)==id) return true; }
    return false;
  }
  static PendingIntent pi(Context c,int id){ return PendingIntent.getBroadcast(c,id,new Intent(c,Rx.class).setAction("ring").putExtra("id",id),PendingIntent.FLAG_UPDATE_CURRENT|PendingIntent.FLAG_IMMUTABLE); }
  /* mission: v own recorded voice, t tasbeeh, q sums, p photos. Older alarms have no "kind" */
  static String kind(JSONObject o){ String k=o.optString("kind"); return !k.isEmpty()?k:o.optInt("times")>0?"v":"p"; }
  /* five minutes after the alarm: "are you awake?" */
  static void checkLater(Context c,int id){ PendingIntent p=PendingIntent.getBroadcast(c,id,new Intent(c,Rx.class).setAction("check").putExtra("id",id),PendingIntent.FLAG_UPDATE_CURRENT|PendingIntent.FLAG_IMMUTABLE), show=PendingIntent.getActivity(c,0,new Intent(c,Main.class),PendingIntent.FLAG_IMMUTABLE);
    try{ c.getSystemService(AlarmManager.class).setAlarmClock(new AlarmManager.AlarmClockInfo(System.currentTimeMillis()+300000,show),p); }catch(SecurityException e){} }
  static boolean on(JSONObject o){ return o.optBoolean("on",true); }
  /* "rep": 0 every day, 1 only the days in "days" (bit 0 = Sunday), 2 once. Older alarms have none and stay daily */
  static final int DAILY=0, DAYS=1, ONCE=2;
  static long next(JSONObject o){
    Calendar t=Calendar.getInstance(); t.set(Calendar.HOUR_OF_DAY,o.optInt("h")); t.set(Calendar.MINUTE,o.optInt("m")); t.set(Calendar.SECOND,0); t.set(Calendar.MILLISECOND,0);
    int days=o.optInt("rep")==DAYS?o.optInt("days")&127:127; if(days==0) days=127;
    for(int i=0;i<8 && (t.getTimeInMillis()<=System.currentTimeMillis() || (days>>(t.get(Calendar.DAY_OF_WEEK)-1)&1)==0);i++) t.add(Calendar.DATE,1);
    return t.getTimeInMillis();
  }
  static void cancel(Context c,int id){ c.getSystemService(AlarmManager.class).cancel(pi(c,id)); prefs(c).edit().remove("next"+id).remove("test"+id).commit(); }
  static boolean schedule(Context c,JSONObject o){ if(!on(o)){ cancel(c,o.optInt("id")); return true; } prefs(c).edit().remove("test"+o.optInt("id")).commit(); return at(c,o.optInt("id"),next(o)); }
  /* rings in 15 seconds; a one-time alarm stays on after a test */
  static boolean test(Context c,int id){ prefs(c).edit().putBoolean("test"+id,true).commit(); return at(c,id,System.currentTimeMillis()+15000); }
  /* a one-time alarm switches itself off once it has really rung */
  static void rang(Context c,JSONObject o){ if(o.optInt("rep")==ONCE && !prefs(c).getBoolean("test"+o.optInt("id"),false)){ try{ o.put("on",false); }catch(JSONException e){} put(c,"l",o); } }
  /* setAlarmClock wakes the phone even in deep sleep; "next" lets us notice an alarm missed while switched off */
  static boolean at(Context c,int id,long when){
    PendingIntent show=PendingIntent.getActivity(c,0,new Intent(c,Main.class),PendingIntent.FLAG_IMMUTABLE);
    prefs(c).edit().putLong("next"+id,when).commit();
    try{ c.getSystemService(AlarmManager.class).setAlarmClock(new AlarmManager.AlarmClockInfo(when,show),pi(c,id)); return true; }catch(SecurityException e){ return false; }
  }
  /* each tone's own volume, 20 to 100; squared, because ears hear that as even steps */
  static float loud(Context c,int snd){ float p=Math.max(20,Math.min(100,prefs(c).getInt("vol"+snd,100)))/100f; return p*p; }
  static File file(Context c,String kind,int id){ return new File(dp(c).getFilesDir(),kind+id); }
  static void write(File f,Object o) throws IOException { try(ObjectOutputStream s=new ObjectOutputStream(new FileOutputStream(f))){ s.writeObject(o); } }
  static Object read(File f) throws Exception { try(ObjectInputStream s=new ObjectInputStream(new FileInputStream(f))){ return s.readObject(); } }
  static void copy(InputStream in,File to) throws IOException { try(InputStream i=in; OutputStream o=new FileOutputStream(to)){ byte[] b=new byte[8192]; int n; while((n=i.read(b))>0) o.write(b,0,n); } }
  /* 16 kHz mono 16-bit */
  static void wav(File f,byte[] pcm) throws IOException {
    java.nio.ByteBuffer h=java.nio.ByteBuffer.allocate(44).order(java.nio.ByteOrder.LITTLE_ENDIAN);
    h.put("RIFF".getBytes()).putInt(36+pcm.length).put("WAVEfmt ".getBytes()).putInt(16).putShort((short)1).putShort((short)1).putInt(16000).putInt(32000).putShort((short)2).putShort((short)16).put("data".getBytes()).putInt(pcm.length);
    try(OutputStream o=new FileOutputStream(f)){ o.write(h.array()); o.write(pcm); }
  }
}
