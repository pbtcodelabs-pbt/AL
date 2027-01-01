package com.pbtcodelabs.missionalarm;
import android.app.*; import android.content.*; import android.graphics.Bitmap; import android.graphics.drawable.*; import android.net.Uri; import android.os.*; import android.view.*; import android.widget.*; import java.util.Calendar; import org.json.*;
/* the screen that shows while an alarm rings */
public class Ring extends Activity {
  int id, times, fails, step, hang, hits, heard, need, answer; String kind; boolean check, again; long quizUntil; LinearLayout quiz; final java.util.Random rnd=new java.util.Random(); int[] photos; TextView msg, clock; ImageView want; LinearLayout l, tools; FrameLayout stage; Dial dial; Cam cam; Voice voice; Voice.Spot spot; long lastVoice, lastHit, camUntil; boolean over, checking; Sky sky; android.animation.ValueAnimator dawn;
  final Handler h=new Handler(Looper.getMainLooper());
  final Runnable tick=new Runnable(){ public void run(){
    Calendar c=Calendar.getInstance(); clock.setText(Ui.clock(c.get(Calendar.HOUR_OF_DAY),c.get(Calendar.MINUTE)));
    if(check && !over && !Svc.checking(Ring.this)){ recreate(); return; }
    if(quiz!=null && System.currentTimeMillis()>quizUntil){ closeQuiz(); say("جواب نہیں ملا، دائرہ دبا کر دوبارہ شروع کریں",Ui.ROSE); }
    if(cam!=null && !checking && System.currentTimeMillis()>camUntil){ closeCam(); say("وقت ختم ہو گیا، کیمرہ دوبارہ کھولیں",Ui.ROSE); }
    h.postDelayed(this,1000); }};
  public void onCreate(Bundle b){ super.onCreate(b); getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON); if(Build.VERSION.SDK_INT>=28){ WindowManager.LayoutParams w=getWindow().getAttributes(); w.layoutInDisplayCutoutMode=1; getWindow().setAttributes(w); } id=Store.ringing(this); if(id==0){ finish(); return; }
    JSONObject o=Store.get(this,"l",id); if(o==null) o=new JSONObject();
    times=o.optInt("times"); kind=Store.kind(o); again=o.optBoolean("again"); check=Svc.checking(this); hits=Math.max(0,Math.min(times-1,Store.prefs(this).getInt("count",0))); step=Store.prefs(this).getInt("step",0);
    l=new LinearLayout(this); l.setOrientation(1); l.setGravity(Gravity.CENTER_HORIZONTAL); l.setLayoutDirection(View.LAYOUT_DIRECTION_RTL); int p=Ui.dp(this,20); l.setPadding(p,p*5/2,p,p*3/2);
    sky=new Sky(getResources().getDisplayMetrics().density,0); l.setBackground(sky); setContentView(l);
    clock=Ui.text(l,"",56,Ui.CREAM); Ui.clockFont(clock,56); clock.setGravity(Gravity.CENTER); clock.setTextDirection(View.TEXT_DIRECTION_LTR);
    String nm=o.optString("name"); if(!nm.isEmpty()) Ui.text(l,nm,22,Ui.DAWN).setGravity(Gravity.CENTER);
    want=new ImageView(this); want.setAdjustViewBounds(true); want.setVisibility(View.GONE); l.addView(want,Ui.lp(this,-1,Ui.dp(this,150),0,0,4,0,8));
    stage=new FrameLayout(this); l.addView(stage,new LinearLayout.LayoutParams(-1,0,1));
    dial=new Dial(this); stage.addView(dial,new FrameLayout.LayoutParams(-2,-2,Gravity.CENTER)); dial.setOnClickListener(v->{ if(over) return; if(check){ again=false; done(); } else if(kind.equals("p")) camera(); else if(kind.equals("q")) ask(); else if(kind.equals("t") && voice!=null) tap(); else listen(); });
    msg=Ui.text(l,"",19,Ui.CREAM); msg.setGravity(Gravity.CENTER); msg.setMinLines(2); msg.setBackground(Ui.shape(this,0x990C1230,0,20)); msg.setPadding(p,p/2,p,p/2);
    tools=Ui.row(l); tools.setVisibility(View.GONE); Ui.main(tools,R.drawable.i_camera,"تصویر لیں",this::snap); Ui.side(tools,R.drawable.i_torch,"ٹارچ",()->{ if(cam!=null) cam.torch(); });
    View sos=Ui.pill(l,R.drawable.i_phone,"ہنگامی کال",Ui.CREAM,this::emergency); sos.setLayoutParams(Ui.lp(this,-2,Ui.dp(this,44),0,0,14,0,0));
    if(check) say("کیا آپ جاگ رہے ہیں؟ دائرہ دبائیں، ورنہ ایک منٹ بعد الارم پھر بجے گا",Ui.CREAM);
    else if(kind.equals("t")){ String t=o.optString("say"); need=Math.max(25,t.replace(" ","").length()*3); say("دائرہ دبائیں، پھر پڑھیں: "+t,Ui.CREAM); }
    else if(kind.equals("q")) say("آسان سوال حل کریں، الارم بند ہو جائے گا",Ui.CREAM);
    else if(kind.equals("v")){ try{ spot=new Voice.Spot((double[][][])Store.read(Store.file(this,"tpl",o.optInt("voice")))); spot.count=Math.min(times-1,Store.prefs(this).getInt("count",0)); JSONObject v=Store.get(this,"v",o.optInt("voice")); say("گول دائرہ دبائیں اور بولیں: "+(v==null?"":v.optString("name")),Ui.CREAM); }catch(Exception e){ spot=null; say("محفوظ آواز نہیں ملی",Ui.ROSE); broken(); } }
    else { JSONArray a=o.optJSONArray("photos"); photos=new int[a==null?0:a.length()]; for(int i=0;i<photos.length;i++) photos[i]=a.optInt(i); if(photos.length==0){ say("محفوظ تصویر نہیں ملی",Ui.ROSE); broken(); } else show(); }
    paint(); h.post(tick);
    startForegroundService(new Intent(this,Svc.class).putExtra("id",id));
  }
  void say(String s,int color){ msg.setText(s); msg.setTextColor(color); }
  int left(){ return check?(over?0:1):kind.equals("t") || kind.equals("q")?Math.max(0,times-hits):kind.equals("v")?Math.max(0,times-(spot==null?0:spot.count)):photos==null?0:photos.length-step; }
  void rise(float to){ if(dawn!=null) dawn.cancel(); dawn=android.animation.ValueAnimator.ofFloat(sky.sun,to); dawn.setDuration(900); dawn.addUpdateListener(a->sky.sun((Float)a.getAnimatedValue())); dawn.start(); }
  void paint(){ int all=check?1:kind.equals("p")?(photos==null?0:photos.length):times, n=left(); rise(all==0?0:(float)(all-n)/all); dial.color(n==0 || voice!=null?Ui.MINT:Ui.DAWN); dial.set(all==0?0:(float)(all-n)/all,n==0?"0":check?"جاگ گیا":String.valueOf(n),n==0?"مکمل":check?"یہاں دبائیں":voice!=null?(kind.equals("t")?"پڑھیں، پھر دبائیں":"سن رہا ہے"):kind.equals("q")?"سوال کے لیے دبائیں":kind.equals("p")?"تصویر کے لیے دبائیں":"بولنے کے لیے دبائیں"); }
  void show(){ step=Math.max(0,Math.min(step,photos.length-1)); Bitmap b=Ui.load(Store.file(this,"img",photos[step]),700); want.setImageBitmap(b); want.setVisibility(View.VISIBLE); if(b==null){ say("محفوظ تصویر نہیں ملی",Ui.ROSE); fails=99; broken(); } else say("اسی چیز کی تصویر دوبارہ لیں",Ui.CREAM); }
  void done(){ if(over) return; over=true; halt(); closeCam(); closeQuiz(); paint(); if(again) Store.checkLater(this,id); Store.prefs(this).edit().remove("check").remove("ringing").remove("step").remove("count").commit(); stopService(new Intent(this,Svc.class)); say(again?"مشن مکمل! 5 منٹ بعد ایک بار پوچھیں گے کہ آپ جاگ رہے ہیں":"مشن مکمل، صبح بخیر!",Ui.MINT); h.postDelayed(this::finish,again?2600:1400); }
  /* way out, only when mic / camera / saved data keeps failing */
  void broken(){ if(++fails<8 && (spot!=null || kind.equals("t") || kind.equals("q") || (photos!=null && photos.length>0))) return; if(over || l.findViewWithTag("x")!=null) return; View x=Ui.pill(l,0,"کام نہیں کر رہا؟ بند کرنے کے لیے دبا کر رکھیں",Ui.ROSE,()->{}); x.setLayoutParams(Ui.lp(this,-2,Ui.dp(this,44),0,0,8,0,0)); x.setTag("x"); x.setOnLongClickListener(v->{ done(); return true; }); }
  void emergency(){
    halt(); closeCam(); closeQuiz(); Svc.quiet(false); Svc.freeUntil=System.currentTimeMillis()+120000; paint();
    boolean locked=getSystemService(KeyguardManager.class).isKeyguardLocked();
    if(locked) try{ startActivity(new Intent("com.android.phone.EmergencyDialer.DIAL")); return; }catch(Exception e){}
    if(locked) getSystemService(KeyguardManager.class).requestDismissKeyguard(this,null);
    try{ startActivity(new Intent(Intent.ACTION_DIAL,Uri.parse("tel:"))); }catch(Exception e){}
  }

  /* photo mission: alarm goes soft for one minute while the camera is open */
  void camera(){
    if(over || cam!=null || photos==null || photos.length==0) return;
    if(checkSelfPermission("android.permission.CAMERA")!=0){ requestPermissions(new String[]{"android.permission.CAMERA"},1); broken(); return; }
    camUntil=System.currentTimeMillis()+60000; Svc.soft(true); cam=new Cam(this,()->{ closeCam(); say("کیمرہ نہیں کھل سکا، دوبارہ دبائیں",Ui.ROSE); broken(); });
    dial.setVisibility(View.GONE); stage.addView(cam,new FrameLayout.LayoutParams(-1,-1,Gravity.CENTER)); tools.setVisibility(View.VISIBLE); say("باقی تصویریں: "+left(),Ui.CREAM);
  }
  void closeCam(){ if(cam==null) return; cam.close(); stage.removeView(cam); cam=null; tools.setVisibility(View.GONE); dial.setVisibility(View.VISIBLE); Svc.soft(false); }
  void snap(){
    if(cam==null || checking) return; Bitmap shot=cam.shot(); if(shot==null) return; checking=true; say("دیکھ رہا ہے…",Ui.CREAM); int at=step;
    new Thread(()->{ boolean ok=false; try{ Bitmap ref=Ui.load(Store.file(this,"img",photos[at]),1200); ok=ref!=null && Ui.match(ref,shot)>=.55; }catch(Throwable e){} boolean hit=ok; h.post(()->{ checking=false; if(over || isDestroyed()) return;
      if(!hit){ say("تصویر نہیں ملی، قریب سے اسی زاویے سے لیں",Ui.ROSE); broken(); return; }
      step=at+1; Store.prefs(this).edit().putInt("step",step).commit(); dial.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS); closeCam();
      if(step>=photos.length){ done(); return; } show(); paint(); }); }).start();
  }

  /* sums: the alarm is silent while answers keep coming, loud again after 20 seconds without one */
  void ask(){
    if(over) return; quizUntil=System.currentTimeMillis()+20000; Svc.quiet(true); if(quiz!=null) stage.removeView(quiz); dial.setVisibility(View.GONE);
    int a=2+rnd.nextInt(8), b=2+rnd.nextInt(8); boolean minus=rnd.nextInt(3)==0; if(minus && b>a){ int t=a; a=b; b=t; } answer=minus?a-b:a+b;
    java.util.List<Integer> o=new java.util.ArrayList<>(); o.add(answer); while(o.size()<4){ int x=answer+rnd.nextInt(9)-4; if(x>=0 && !o.contains(x)) o.add(x); } java.util.Collections.shuffle(o);
    quiz=new LinearLayout(this); quiz.setOrientation(1); quiz.setGravity(Gravity.CENTER); quiz.setLayoutDirection(View.LAYOUT_DIRECTION_LTR);
    TextView q=Ui.text(quiz,a+(minus?" - ":" + ")+b+" = ?",50,Ui.CREAM); Ui.clockFont(q,50); q.setGravity(Gravity.CENTER); q.setTextDirection(View.TEXT_DIRECTION_LTR);
    LinearLayout r=null; for(int i=0;i<4;i++){ if(i%2==0) r=Ui.row(quiz); int x=o.get(i); TextView v=Ui.chip(r,String.valueOf(x),false,()->reply(x)); Ui.clockFont(v,32); v.setLayoutParams(Ui.lp(this,0,Ui.dp(this,84),1,5,5,5,5)); }
    stage.addView(quiz,new FrameLayout.LayoutParams(-1,-2,Gravity.CENTER)); say("باقی سوال: "+left(),Ui.CREAM); paint();
  }
  void reply(int x){
    if(over || quiz==null) return; boolean ok=x==answer; if(ok){ hits++; Store.prefs(this).edit().putInt("count",hits).apply(); quiz.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS); }
    if(left()==0){ done(); return; } ask(); if(!ok) say("غلط، نیا سوال حل کریں",Ui.ROSE);
  }
  void closeQuiz(){ if(quiz==null) return; stage.removeView(quiz); quiz=null; dial.setVisibility(View.VISIBLE); if(!over) Svc.quiet(false); paint(); }

  /* tasbeeh: every press counts only if a voice was heard since the last one; whose voice does not matter */
  void tap(){
    if(heard<need){ say("پہلے پڑھیں، پھر دبائیں",Ui.ROSE); return; }
    heard=0; hits++; lastHit=lastVoice=System.currentTimeMillis(); Store.prefs(this).edit().putInt("count",hits).apply(); dial.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS);
    if(left()==0){ done(); return; } say("پڑھتے جائیں، ہر بار دبائیں",Ui.CREAM); paint();
  }

  /* voice mission: alarm is silent only while the person keeps speaking */
  void listen(){
    boolean tas=kind.equals("t"); if(over || voice!=null || (spot==null && !tas)) return;
    if(checkSelfPermission("android.permission.RECORD_AUDIO")!=0){ requestPermissions(new String[]{"android.permission.RECORD_AUDIO"},1); broken(); return; }
    Svc.quiet(true); lastVoice=lastHit=System.currentTimeMillis()+1500; hang=heard=0; int[] seen={tas?0:spot.count};
    try{ voice=new Voice((on,v)->{ Voice me=voice; h.post(()->{ if(voice==null || (me!=null && me!=voice)) return;
        dial.level(voice.level);
        if(on){ lastVoice=System.currentTimeMillis(); hang=0; if(tas) heard++; else spot.push(v); } else if(++hang==30 && !tas) spot.flush();
        if(tas) return;
        if(spot.count>seen[0]){ seen[0]=spot.count; lastHit=System.currentTimeMillis(); Store.prefs(this).edit().putInt("count",spot.count).apply(); dial.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS); paint(); }
        if(spot.count>=times) done(); }); }); }
    catch(Exception e){ voice=null; Svc.quiet(false); say("مائیک نہیں کھل سکا، دوبارہ دبائیں",Ui.ROSE); broken(); return; }
    say(tas?"ایک بار پڑھیں، پھر دائرہ دبائیں":"بولتے رہیں، رکیں گے تو الارم پھر بجے گا",Ui.CREAM); paint();
    h.postDelayed(new Runnable(){ final Voice mine=voice; public void run(){ if(voice==null || voice!=mine) return; long now=System.currentTimeMillis();
      if(!mine.run || now-lastVoice>5000 || now-lastHit>20000){ boolean none=now-lastHit>20000 || !mine.run; halt(); Svc.quiet(false); say("ابھی "+left()+" بار باقی ہے، دائرہ دبا کر دوبارہ بولیں",Ui.ROSE); paint(); if(none || (tas?hits:spot.count)==0) broken(); return; }
      h.postDelayed(this,500); } },500);
  }
  void halt(){ if(voice!=null){ voice.stop(); voice=null; dial.level=0; dial.invalidate(); } }
  protected void onResume(){ super.onResume(); Svc.visible=true; if(Store.ringing(this)==0 && !over) finish(); }
  protected void onPause(){ super.onPause(); Svc.visible=false; Svc.hidden=System.currentTimeMillis(); }
  protected void onStop(){ super.onStop(); if(voice!=null){ halt(); Svc.quiet(false); paint(); } closeCam(); closeQuiz(); }
  protected void onDestroy(){ super.onDestroy(); if(dawn!=null) dawn.cancel(); h.removeCallbacksAndMessages(null); }
  public void onWindowFocusChanged(boolean f){ super.onWindowFocusChanged(f); if(f) getWindow().getDecorView().setSystemUiVisibility(5894); }
  public void onBackPressed(){}
  public boolean onKeyDown(int k,KeyEvent e){ return k==24 || k==25 || k==164 || k==27 || super.onKeyDown(k,e); }
}
