package com.pbtcodelabs.missionalarm;
import android.app.*; import android.content.*; import android.content.pm.*; import android.graphics.Typeface; import android.net.ConnectivityManager; import android.os.*; import android.provider.Settings; import android.view.*; import android.widget.*; import java.io.*; import java.lang.ref.WeakReference; import java.net.*; import java.security.MessageDigest; import java.util.*; import org.json.*;
/* The app updates itself. publish-apk.yml of the website repo writes the small JSON after every new APK: v, code, size, sha256, news (this app's own assets/news.txt).
   On wi-fi the APK comes down by itself, on mobile data only after a tap. Installing always waits for a tap, and Android accepts only an APK signed with our key.
   Not for a Google Play build: remove this class, its receiver and the two permissions there.
   Keys: "seen" = the version whose news the person has closed, "restart" = open the app again after installing */
public class Upd extends BroadcastReceiver {
  static final String INFO="https://raw.githubusercontent.com/pbtcodelabs-pbt/pbtcodelabs-pbt.github.io/main/help/apk/MissionAlarm.json", APK="https://github.com/pbtcodelabs-pbt/pbtcodelabs-pbt.github.io/releases/download/apk-missionalarm/MissionAlarm.apk";
  static final int NONE=0, OFFER=1, LOADING=2, READY=3, PUTTING=4;
  static int state, done; static boolean busy, open, then, asking; static long asked=-1; static JSONObject info; static WeakReference<Main> on=new WeakReference<>(null); static View bar; static TextView pc; static final Handler ui=new Handler(Looper.getMainLooper());

  static int code(Context c){ try{ return c.getPackageManager().getPackageInfo(c.getPackageName(),0).versionCode; }catch(Exception e){ return 0; } }
  static File file(Context c){ return new File(c.getCacheDir(),"new.apk"); }
  /* a test build (never the customer's) can be pointed to a test server */
  static String link(Context c,String real){ String t=(c.getApplicationInfo().flags&ApplicationInfo.FLAG_DEBUGGABLE)!=0?Store.prefs(c).getString("updurl",""):""; return t.isEmpty()?real:t+real.substring(real.lastIndexOf('/')); }
  static HttpURLConnection get(String u) throws IOException { HttpURLConnection h=(HttpURLConnection)new URL(u).openConnection(); h.setConnectTimeout(15000); h.setReadTimeout(20000); h.setUseCaches(false); if(h.getResponseCode()!=200){ h.disconnect(); throw new IOException("http"); } return h; }
  static void state(int s){ ui.post(()->{ state=s; redraw(); }); }
  static void redraw(){ Main m=on.get(); if(m!=null && m.atHome()) m.home(); }

  /* the round arrows beside the version: look now, and always give an answer */
  static void refresh(Main m){ if(asking || state==LOADING || state==PUTTING) return; asking=true; m.home(); m.scroll.scrollTo(0,0); if(!busy) look(m,true); }
  static void answer(boolean ok){ ui.post(()->{ if(!asking) return; asking=false; Main m=on.get(); if(ok) open=state==NONE; else if(m!=null) m.say("نئی اپڈیٹ نہیں دیکھی جا سکی، انٹرنیٹ چلا کر دوبارہ دبائیں"); redraw(); }); }
  /* quietly, when the home page opens; at most once in ten minutes, or at once when the version is tapped */
  static void look(Main m,boolean now){
    on=new WeakReference<>(m); if(busy || state==LOADING || state==PUTTING || (state==READY && !now) || (!now && asked>=0 && SystemClock.elapsedRealtime()-asked<600000)) return; busy=true; asked=SystemClock.elapsedRealtime(); Context c=m.getApplicationContext();
    new Thread(()->{ try{ JSONObject o; try(InputStream in=get(link(c,INFO)+"?t="+System.currentTimeMillis()).getInputStream()){ o=new JSONObject(new String(all(in),"UTF-8")); }
        if(o.optInt("code")>code(c)){ info=o; if(good(c)) state(READY); else if(c.getSystemService(ConnectivityManager.class).isActiveNetworkMetered()) state(OFFER); else { answer(true); load(c); } } else file(c).delete(); answer(true);
      }catch(Exception e){ asked=-1; answer(false); } busy=false; }).start(); }
  static byte[] all(InputStream in) throws IOException { ByteArrayOutputStream o=new ByteArrayOutputStream(); byte[] b=new byte[8192]; int n; while((n=in.read(b))>0) o.write(b,0,n); return o.toByteArray(); }
  /* whole, untouched, and really the promised version */
  static boolean good(Context c){ File f=file(c); if(!f.exists() || f.length()!=info.optLong("size")) return false;
    try(InputStream in=new FileInputStream(f)){ MessageDigest d=MessageDigest.getInstance("SHA-256"); byte[] b=new byte[65536]; int n; while((n=in.read(b))>0) d.update(b,0,n); StringBuilder s=new StringBuilder(); for(byte x:d.digest()) s.append(String.format("%02x",x)); return s.toString().equals(info.optString("sha256")); }catch(Exception e){ return false; } }
  /* runs on its own thread */
  static void load(Context c){
    done=0; state(LOADING); long size=Math.max(1,info.optLong("size")), got=0; boolean ok=false;
    try(InputStream in=get(link(c,APK)).getInputStream(); OutputStream out=new FileOutputStream(file(c))){ byte[] b=new byte[32768]; int n; while((n=in.read(b))>0){ out.write(b,0,n); got+=n; int p=(int)Math.min(100,got*100/size); if(p!=done){ done=p; ui.post(Upd::progress); } } ok=true; }catch(Exception e){}
    if(ok && good(c)){ state(READY); ui.post(()->{ Main m=on.get(); if(then && m!=null) install(m); then=false; }); }
    else { file(c).delete(); ui.post(()->{ Main m=on.get(); if(then && m!=null) m.say("اپڈیٹ نہیں اتر سکی، انٹرنیٹ دیکھ کر دوبارہ دبائیں"); then=false; }); state(OFFER); } }
  static void progress(){ if(pc!=null) pc.setText(done+"%"); if(bar!=null){ ((LinearLayout.LayoutParams)bar.getLayoutParams()).weight=done; bar.requestLayout(); } }

  static void press(Main m){ if(state==READY) install(m); else if(state==OFFER && !busy){ busy=then=true; Context c=m.getApplicationContext(); new Thread(()->{ load(c); busy=false; }).start(); } }
  static void install(Main m){
    /* never while an alarm is ringing or about to ring */
    JSONArray a=Store.list(m,"l"); for(int i=0;i<a.length();i++) if(Store.on(a.optJSONObject(i)) && Store.next(a.optJSONObject(i))-System.currentTimeMillis()<120000){ m.say("الارم بجنے والا ہے، اس کے بعد اپڈیٹ کریں"); return; }
    Context c=m.getApplicationContext(); state=PUTTING; redraw(); Store.prefs(c).edit().putLong("restart",System.currentTimeMillis()).commit();
    new Thread(()->{ try{ PackageInstaller p=c.getPackageManager().getPackageInstaller(); PackageInstaller.SessionParams q=new PackageInstaller.SessionParams(PackageInstaller.SessionParams.MODE_FULL_INSTALL); q.setAppPackageName(c.getPackageName()); q.setSize(file(c).length()); if(Build.VERSION.SDK_INT>=31) q.setRequireUserAction(PackageInstaller.SessionParams.USER_ACTION_NOT_REQUIRED);
        try(PackageInstaller.Session s=p.openSession(p.createSession(q))){ try(InputStream in=new FileInputStream(file(c)); OutputStream out=s.openWrite("app",0,file(c).length())){ byte[] b=new byte[65536]; int n; while((n=in.read(b))>0) out.write(b,0,n); s.fsync(out); }
          s.commit(PendingIntent.getBroadcast(c,7,new Intent(c,Upd.class),PendingIntent.FLAG_UPDATE_CURRENT|(Build.VERSION.SDK_INT>=31?PendingIntent.FLAG_MUTABLE:0)).getIntentSender()); }
      }catch(Exception e){ fail(c); } }).start(); }
  static void fail(Context c){ Store.prefs(c).edit().remove("restart").commit(); ui.post(()->{ if(state==PUTTING) state=READY; redraw(); Toast.makeText(c,"اپڈیٹ نہیں لگی، دوبارہ دبائیں",Toast.LENGTH_LONG).show(); }); }
  /* the phone's installer answers here: it wants the person's yes, or it failed. After success this process is gone and Rx gets MY_PACKAGE_REPLACED */
  public void onReceive(Context c,Intent i){
    int s=i.getIntExtra(PackageInstaller.EXTRA_STATUS,PackageInstaller.STATUS_FAILURE); if(s==PackageInstaller.STATUS_SUCCESS) return;
    if(s==PackageInstaller.STATUS_PENDING_USER_ACTION) try{ Intent ask=i.getParcelableExtra(Intent.EXTRA_INTENT); c.startActivity(ask.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)); state(READY); return; }catch(Exception e){}
    fail(c); }
  /* from Rx, in the new version: back to where the person was */
  static void replaced(Context c){
    long t=Store.prefs(c).getLong("restart",0); Store.prefs(c).edit().remove("restart").commit(); if(System.currentTimeMillis()-t>300000) return; Intent i=new Intent(c,Main.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
    if(Settings.canDrawOverlays(c)) try{ c.startActivity(i); return; }catch(Exception e){}
    NotificationManager n=c.getSystemService(NotificationManager.class); n.createNotificationChannel(new NotificationChannel("upd","اپڈیٹ",NotificationManager.IMPORTANCE_DEFAULT)); n.notify(77,new Notification.Builder(c,"upd").setSmallIcon(R.drawable.icon_note).setColor(Ui.ACC).setContentTitle("اپڈیٹ ہو گئی").setContentText("ایپ کھولنے کے لیے دبائیں").setAutoCancel(true).setContentIntent(PendingIntent.getActivity(c,7,i,PendingIntent.FLAG_IMMUTABLE)).build()); }

  /* ---------- what the person sees ---------- */
  static int num(String v){ try{ return Integer.parseInt(v.trim().substring(v.indexOf('#')+1)); }catch(Exception e){ return 0; } }
  /* news of the versions after "from", newest first */
  static List<String> news(String t,int from,int to){ List<String> r=new ArrayList<>(); int v=0; for(String s:t.split("\n")){ s=s.trim(); if(s.startsWith("AL#")) v=num(s); else if(s.startsWith("- ") && v>from && v<=to && r.size()<6) r.add(s.substring(2)); } return r; }
  static String own(Context c,String file){ try(InputStream in=c.getAssets().open(file)){ return new String(all(in),"UTF-8"); }catch(Exception e){ return ""; } }

  /* the thin strip at the top of the home page */
  static void strip(Main m,LinearLayout l){
    look(m,false); bar=null; pc=null; SharedPreferences p=Store.prefs(m); String now=m.ver(), seen=p.getString("seen",null);
    if(seen==null){ /* first start of all, or an older version that did not keep this */ seen=Store.list(m,"l").length()>0?"":now; p.edit().putString("seen",seen).commit(); }
    if(state!=NONE && info!=null){
      LinearLayout k=box(m,l), r=Ui.row(k); r.setMinimumHeight(Ui.dp(m,38)); Ui.pic(r,R.drawable.i_down,Ui.ACC,20); words(r,state==LOADING?"اپڈیٹ آ رہی ہے":state==PUTTING?"اپڈیٹ لگ رہی ہے":"نئی اپڈیٹ",info.optString("v"));
      if(state==LOADING){ pc=Ui.text(r,done+"%",14,Ui.ACC); pc.setTypeface(Typeface.DEFAULT_BOLD); pc.setTextSize(14); pc.setPadding(0,0,0,0); pc.setLayoutParams(Ui.lp(m,-2,-2,0,4,0,4,0)); }
      else if(state!=PUTTING) small(r,state==OFFER?"اپڈیٹ کریں \u2066("+Math.max(1,Math.round(info.optLong("size")/1048576f))+" MB)\u2069":"اپڈیٹ کریں",()->press(m));
      if(state==LOADING || state==PUTTING){ LinearLayout t=new LinearLayout(m); t.setWeightSum(100); t.setBackground(Ui.shape(m,Ui.SOFT,0,2)); k.addView(t,Ui.lp(m,-1,Ui.dp(m,4),0,0,1,0,3)); bar=new View(m); bar.setBackground(Ui.shape(m,Ui.ACC,0,2)); t.addView(bar,new LinearLayout.LayoutParams(0,-1,state==PUTTING?100:done)); }
      lines(k,news(info.optString("news"),num(now),num(info.optString("v")))); return; }
    boolean fresh=!seen.equals(now); if(!fresh && !open) return;
    LinearLayout k=box(m,l), r=Ui.row(k); r.setMinimumHeight(Ui.dp(m,38)); Ui.pic(r,R.drawable.i_check,Ui.GREEN,20); words(r,fresh?"اپڈیٹ ہو گئی":"تازہ ترین ورژن",now); small(r,"ٹھیک ہے",()->{ open=false; p.edit().putString("seen",now).commit(); m.home(); });
    lines(k,news(own(m,"news.txt"),fresh && !seen.isEmpty()?num(seen):num(now)-1,num(now))); }
  static LinearLayout box(Main m,LinearLayout l){ LinearLayout k=Ui.card(l,true); k.setClickable(false); int p=Ui.dp(m,12), q=Ui.dp(m,3); k.setPadding(p,q,p,q); k.setLayoutParams(Ui.lp(m,-1,-2,0,0,0,0,5)); return k; }
  static void words(LinearLayout r,String s,String v){ Context c=r.getContext(); TextView t=Ui.text(r,s,14,Ui.INK), n=Ui.text(r,v,14,Ui.ACC); t.setMaxLines(1); t.setLayoutParams(Ui.lp(c,-2,-2,0,8,0,8,0)); n.setTypeface(Typeface.DEFAULT_BOLD); n.setTextSize(14); n.setPadding(0,0,0,0); n.setTextDirection(View.TEXT_DIRECTION_LTR); n.setTextAlignment(View.TEXT_ALIGNMENT_VIEW_START); n.setLayoutParams(new LinearLayout.LayoutParams(0,-2,1)); }
  static void small(LinearLayout r,String s,Runnable f){ LinearLayout b=Ui.pill(r,0,s,Ui.WHITE,f); b.setBackground(Ui.press(r.getContext(),Ui.ACC,0,10)); LinearLayout.LayoutParams p=(LinearLayout.LayoutParams)b.getLayoutParams(); p.height=Ui.dp(r.getContext(),32); p.setMarginEnd(0); }
  static void lines(LinearLayout k,List<String> a){ for(String s:a){ TextView t=Ui.text(k,"• "+s,12,Ui.DIM); t.setPadding(0,t.getPaddingTop()/2,0,0); t.setLayoutParams(Ui.lp(k.getContext(),-1,-2,0,4,0,4,2)); } }
}
