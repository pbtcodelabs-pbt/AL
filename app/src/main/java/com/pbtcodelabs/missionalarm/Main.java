package com.pbtcodelabs.missionalarm;
import android.app.*; import android.content.*; import android.database.Cursor; import android.graphics.Bitmap; import android.media.*; import android.net.Uri; import android.os.*; import android.provider.*; import android.text.*; import android.view.*; import android.widget.*; import java.io.*; import java.util.*; import org.json.*;
public class Main extends Activity {
  Runnable screen, back; MediaPlayer player; MediaRecorder rec; File recTo; Voice mic; JSONObject d=new JSONObject(); /* d: the alarm being edited */
  ScrollView scroll; String shown; LinearLayout foot; TextView soon; final Handler ui=new Handler(Looper.getMainLooper());
  static final int[] COUNTS={3,7,11,33,100}, SUMS={2,3,5,7,10}, DAY={1,2,3,4,5,6,0}, KICON={R.drawable.i_beads,R.drawable.i_mic,R.drawable.i_sums,R.drawable.i_image};
  static final String[] KIND={"t","v","q","p"}, KINDS={"تسبیح","میری آواز","حساب","تصویر"}, SAY={"سبحان اللہ","الحمد للہ","اللہ اکبر","لا الہ الا اللہ","استغفر اللہ","لا الہ الا اللہ محمد رسول اللہ"};
  static final String[] DAYS={"پیر","منگل","بدھ","جمعرات","جمعہ","ہفتہ","اتوار"}, REP={"روزانہ","خاص دن","ایک بار"};
  static final String[] NEED={"android.permission.RECORD_AUDIO","android.permission.CAMERA","android.permission.POST_NOTIFICATIONS"};
  final Runnable tick=new Runnable(){ public void run(){ if(soon!=null) soon.setText(soonText()); ui.postDelayed(this,10000); }};
  public void onCreate(Bundle b){ super.onCreate(b); getWindow().setBackgroundDrawable(new Sky(getResources().getDisplayMetrics().density,.22f)); getWindow().getDecorView().setSystemUiVisibility(View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR|View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR); requestPermissions(NEED,9); screen=this::home;
    if(b!=null && b.getString("d")!=null) try{ d=new JSONObject(b.getString("d")); if(b.getBoolean("form")) screen=this::form; }catch(JSONException e){}
    /* also repairs the schedule if the phone's own cleaner had stopped the app */
    JSONArray a=Store.list(this,"l"); for(int i=0;i<a.length();i++) Store.schedule(this,a.optJSONObject(i)); }
  protected void onSaveInstanceState(Bundle b){ super.onSaveInstanceState(b); b.putString("d",d.toString()); b.putBoolean("form",back!=null && d.has("h")); }
  protected void onResume(){ super.onResume(); if(Store.ringing(this)!=0){ startActivity(new Intent(this,Ring.class)); return; } screen.run(); ui.removeCallbacks(tick); ui.post(tick); }
  /* from Other Apps: "Mission Alarm" itself */
  protected void onNewIntent(Intent i){ super.onNewIntent(i); if(i.getBooleanExtra("update",false)){ go(this::home); Upd.refresh(this); } }
  protected void onPause(){ super.onPause(); ui.removeCallbacks(tick); quietAll(); }
  /* 8: the microphone was allowed from the "record" line, so start at once */
  public void onRequestPermissionsResult(int k,String[] n,int[] g){ super.onRequestPermissionsResult(k,n,g); if(k==8 && g.length>0 && g[0]==0 && startRec()) screen.run(); else if(k==8 && g.length>0 && g[0]!=0) say("ریکارڈ کرنے کے لیے مائیک کی اجازت دیں"); }
  void quietAll(){ if(mic!=null){ mic.stop(); mic=null; } hush(); if(rec!=null) stopRec(); Cam.closeAny(); }
  void say(String s){ Toast.makeText(this,s,Toast.LENGTH_LONG).show(); }
  void go(Runnable r){ quietAll(); shown=null; picked=null; screen=r; r.run(); }
  public void onBackPressed(){ if(back!=null) go(back); else super.onBackPressed(); }
  void hush(){ if(player!=null){ player.release(); player=null; } if(streamWas>=0) try{ getSystemService(AudioManager.class).setStreamVolume(AudioManager.STREAM_ALARM,streamWas,0); }catch(Exception e){} streamWas=-1; if(unplay!=null){ unplay.run(); unplay=null; } }
  void hear(Uri u){ hush(); if(u==null){ say("آواز نہیں ملی"); return; } try{ player=new MediaPlayer(); player.setDataSource(this,u); player.setOnCompletionListener(m->{ if(m==player){ hush(); screen.run(); } }); player.prepare(); player.start(); }catch(Exception e){ say("آواز نہیں چل سکی"); hush(); } }
  /* dialogs in the app's own font */
  void dress(AlertDialog a){ TextView m=a.findViewById(android.R.id.message); if(m!=null){ m.setTypeface(Ui.font(this)); m.setTextSize(17*Ui.K); m.setTextColor(Ui.INK); } for(int w=-2;w<0;w++){ Button b=a.getButton(w); if(b!=null){ b.setTypeface(Ui.font(this)); b.setTextSize(16*Ui.K); b.setMinHeight(Ui.dp(this,48)); b.setTextColor(w==-1?Ui.ACC:Ui.DIM); } } }
  void ask(String q,Runnable yes){ dress(new AlertDialog.Builder(this).setMessage(q).setPositiveButton("ہاں",(x,y)->yes.run()).setNegativeButton("نہیں",null).show()); }
  void put(String k,Object v){ try{ d.put(k,v); }catch(JSONException e){} }
  EditText field(String s,String hint){ EditText e=new EditText(this); e.setTypeface(Ui.font(this)); e.setTextSize(17*Ui.K); e.setTextColor(Ui.INK); e.setHintTextColor(Ui.DIM); e.setHint(hint); e.setText(s); e.setSingleLine(true); e.setFilters(new InputFilter[]{new InputFilter.LengthFilter(40)}); e.setMinHeight(Ui.dp(this,54)); e.setPadding(Ui.dp(this,16),0,Ui.dp(this,16),0); e.setBackground(Ui.shape(this,Ui.CARD,Ui.LINE,16)); return e; }
  void rename(String list,int id){
    JSONObject o=Store.get(this,list,id); if(o==null) return; EditText e=field(o.optString("name"),"نام"); e.setSelectAllOnFocus(true); LinearLayout box=new LinearLayout(this); int p=Ui.dp(this,20); box.setPadding(p,p,p,0); box.addView(e,new LinearLayout.LayoutParams(-1,-2));
    dress(new AlertDialog.Builder(this).setView(box).setPositiveButton("محفوظ کریں",(x,y)->{ String s=e.getText().toString().trim(); if(!s.isEmpty()) try{ Store.put(this,list,o.put("name",s)); }catch(JSONException z){} screen.run(); }).setNegativeButton("رہنے دیں",null).show());
  }

  /* tab 0..3 shows the bottom bar; -1 is an inner page. Drawing the same page again keeps the scroll position */
  LinearLayout page(String title,int tab,Runnable back){
    int y=scroll!=null && title.equals(shown)?scroll.getScrollY():0; shown=title; soon=null; this.back=back; int p=Ui.dp(this,18);
    LinearLayout root=new LinearLayout(this); root.setOrientation(1); root.setLayoutDirection(View.LAYOUT_DIRECTION_RTL); root.setFitsSystemWindows(true); root.setFocusableInTouchMode(true);
    LinearLayout top=Ui.row(root); top.setPadding(p,p/3,p,p/3); top.setMinimumHeight(Ui.dp(this,60)); if(tab<0) Ui.icon(top,R.drawable.i_back,"واپس",Ui.INK,this::onBackPressed);
    Ui.text(top,title,22,Ui.INK).setLayoutParams(Ui.lp(this,0,-2,1,tab<0?12:0,0,tab<0?12:0,0));
    if(tab==0){ /* the version, always in plain sight; a tap shows what is new and looks for an update */
      LinearLayout v=new LinearLayout(this); int q=Ui.dp(this,10); v.setGravity(Gravity.CENTER); v.setPadding(q,0,q,0); v.setBackground(Ui.press(this,Ui.ACC,0,12)); v.setContentDescription("ورژن "+ver()); v.setOnClickListener(x->Upd.refresh(this)); LinearLayout.LayoutParams vp=Ui.lp(this,-2,Ui.dp(this,32),0,0,0,0,0); vp.setMarginEnd(Ui.dp(this,6)); top.addView(v,vp);
      TextView w=Ui.text(v,"ورژن",12,Ui.WHITE), n=Ui.text(v,ver(),14,Ui.WHITE); w.setPadding(0,0,0,Ui.dp(this,3)); w.setLayoutParams(new LinearLayout.LayoutParams(-2,-2)); n.setTypeface(android.graphics.Typeface.DEFAULT_BOLD); n.setTextSize(14); n.setPadding(0,0,0,0); n.setTextDirection(View.TEXT_DIRECTION_LTR); LinearLayout.LayoutParams np=new LinearLayout.LayoutParams(-2,-2); np.setMarginStart(Ui.dp(this,5)); n.setLayoutParams(np);
      ImageView f=small(top,R.drawable.i_refresh,"اپڈیٹ دیکھیں",Ui.ACC,()->Upd.refresh(this)); ((LinearLayout.LayoutParams)f.getLayoutParams()).setMarginEnd(Ui.dp(this,6)); if(Upd.asking){ android.view.animation.RotateAnimation t=new android.view.animation.RotateAnimation(0,360,1,.5f,1,.5f); t.setDuration(800); t.setRepeatCount(-1); t.setInterpolator(new android.view.animation.LinearInterpolator()); f.startAnimation(t); } }
    if(tab==0) Ui.icon(top,R.drawable.i_shield,"اجازتیں",needs()>0?Ui.ACC:Ui.INK,()->go(this::perms));
    ScrollView s=scroll=new ScrollView(this); s.setVerticalScrollBarEnabled(false); s.setVerticalFadingEdgeEnabled(true); s.setFadingEdgeLength(Ui.dp(this,18)); LinearLayout l=new LinearLayout(this); l.setOrientation(1); l.setPadding(p,p/3,p,p); s.addView(l); root.addView(s,new LinearLayout.LayoutParams(-1,0,1));
    if(y>0) s.addOnLayoutChangeListener(new View.OnLayoutChangeListener(){ public void onLayoutChange(View v,int a,int b,int c,int e,int f,int g,int h,int i){ v.removeOnLayoutChangeListener(this); s.scrollTo(0,y); } });
    foot=Ui.row(root); getWindow().setNavigationBarColor(tab<0?0:0xFFFFFFFF); if(Build.VERSION.SDK_INT>=29) getWindow().setNavigationBarContrastEnforced(false);
    if(tab>=0){ LinearLayout bar=Ui.row(root); bar.setBackgroundColor(0xFFFFFFFF); String[] n={"الارم","آوازیں","ٹون","تصویریں"}; int[] ic={R.drawable.i_alarm,R.drawable.i_mic,R.drawable.i_music,R.drawable.i_image}; Runnable[] r={this::home,()->voices(false),()->tones(false),()->photos(false)};
      for(int i=0;i<4;i++){ int k=i, col=i==tab?Ui.ACC:Ui.DIM; LinearLayout b=new LinearLayout(this); b.setOrientation(1); b.setGravity(Gravity.CENTER); b.setBackground(Ui.press(this,0,0,16)); b.setSelected(i==tab); b.setContentDescription(n[i]); b.setOnClickListener(v->go(r[k])); bar.addView(b,new LinearLayout.LayoutParams(0,Ui.dp(this,70),1));
        ImageView v=Ui.pic(b,ic[i],col,24); int q=Ui.dp(this,3); v.setPadding(Ui.dp(this,16),q,Ui.dp(this,16),q); v.setLayoutParams(new LinearLayout.LayoutParams(Ui.dp(this,56),Ui.dp(this,30))); if(i==tab) v.setBackground(Ui.shape(this,Ui.TINT,0,15)); TextView t=Ui.text(b,n[i],12,col); t.setGravity(Gravity.CENTER); t.setLayoutParams(new LinearLayout.LayoutParams(-1,-2)); } }
    if(tab!=0){ setContentView(root); return l; }
    FrameLayout all=new FrameLayout(this); all.addView(root,new FrameLayout.LayoutParams(-1,-1)); Rail.on(all,()->Hub.send(this,Upd.own(this,"share.txt").trim()),()->Hub.open(this,"apps",ver()),()->Hub.open(this,"help",ver())); setContentView(all); return l;
  }
  /* the one gold button of a page, with at most one quieter neighbour */
  LinearLayout foot(){ int p=Ui.dp(this,14); foot.setPadding(p,p/2,p,p*2/3); return foot; }
  void empty(LinearLayout l,int icon,String s){ ImageView v=Ui.pic(l,icon,Ui.ACC,72); LinearLayout.LayoutParams q=Ui.lp(this,Ui.dp(this,72),Ui.dp(this,72),0,0,28,0,12); q.gravity=Gravity.CENTER_HORIZONTAL; v.setLayoutParams(q); int p=Ui.dp(this,18); v.setPadding(p,p,p,p); v.setBackground(Ui.shape(this,Ui.TINT,0,36)); Ui.text(l,s,17,Ui.DIM).setGravity(Gravity.CENTER); }

  /* ---------- alarms ---------- */
  static String left(long when){ long m=Math.max(1,(when-System.currentTimeMillis()+59999)/60000), day=m/1440, h=m%1440/60; m%=60; String s=day>0?day+" دن ":""; if(h>0) s+=h+" گھنٹے "; if(day==0 && (m>0 || h==0)) s+=m+" منٹ "; return s.trim(); }
  String soonText(){ if(back!=null) return left(Store.next(d))+" بعد بجے گا"; JSONArray a=Store.list(this,"l"); long t=Long.MAX_VALUE; for(int i=0;i<a.length();i++) if(Store.on(a.optJSONObject(i))) t=Math.min(t,Store.next(a.optJSONObject(i))); return t==Long.MAX_VALUE?"سب الارم بند ہیں":"اگلا الارم "+left(t)+" بعد"; }
  boolean atHome(){ return "مشن الارم".equals(shown) && !isDestroyed(); }
  void home(){
    LinearLayout l=page("مشن الارم",0,null); JSONArray a=Store.list(this,"l"); int n=needs(); Upd.strip(this,l);
    if(a.length()>0){ TextView t=Ui.text(l,"",16,Ui.DIM); t.setGravity(Gravity.CENTER); t.setLayoutParams(Ui.lp(this,-1,-2,0,0,0,0,6)); t.setText(soonText()); soon=t; }
    if(n>0) Ui.line(Ui.card(l,true),R.drawable.i_shield,n==1?"ایک اجازت باقی ہے":n+" اجازتیں باقی ہیں","ان کے بغیر الارم رک سکتا ہے",Ui.ACC,()->go(this::perms));
    if(a.length()==0) empty(l,R.drawable.i_alarm,"ابھی کوئی الارم نہیں\nپہلا الارم لگائیں");
    List<JSONObject> all=new ArrayList<>(); for(int i=0;i<a.length();i++) all.add(a.optJSONObject(i)); all.sort((x,y)->x.optInt("h")*60+x.optInt("m")-y.optInt("h")*60-y.optInt("m"));
    for(JSONObject o:all) alarmCard(l,o);
    /* the free space below the alarms: the moving cards of our other apps, at the foot of the page */
    scroll.setFillViewport(true); l.setClipToPadding(false); l.addView(new View(this),new LinearLayout.LayoutParams(-1,0,1)); l.addView(new Cards(this),Ui.lp(this,-1,-2,0,0,12,0,-10));
    Ui.main(foot(),R.drawable.i_plus,"نیا الارم",()->{ Calendar c=Calendar.getInstance(); d=new JSONObject(); put("h",c.get(Calendar.HOUR_OF_DAY)); put("m",c.get(Calendar.MINUTE)); put("times",10); put("kind","t"); put("say",SAY[0]); put("rise",true); put("snd",Store.prefs(this).getInt("snd",0)); go(this::form); });
  }
  /* one slim card: bold time with one line of text under it, then mission, edit, delete, on/off. The right padding keeps the time clear of the edge buttons (Rail) */
  void alarmCard(LinearLayout l,JSONObject o){
    int id=o.optInt("id"), kd=Arrays.asList(KIND).indexOf(Store.kind(o)); boolean on=Store.on(o); LinearLayout k=Ui.card(l,false), r=Ui.row(k), w=new LinearLayout(this); k.setLayoutParams(Ui.lp(this,-1,-2,0,0,3,0,3)); k.setPaddingRelative(Ui.dp(this,26),Ui.dp(this,3),Ui.dp(this,6),Ui.dp(this,5)); k.setOnClickListener(v->edit(o)); w.setOrientation(1); r.addView(w,new LinearLayout.LayoutParams(0,-2,1));
    TextView t=Ui.text(w,Ui.clock(o.optInt("h"),o.optInt("m")),23,Ui.INK); Ui.clockFont(t,23); t.setTypeface(android.graphics.Typeface.DEFAULT_BOLD); t.setMaxLines(1); t.setTextDirection(View.TEXT_DIRECTION_LTR); t.setGravity(Gravity.RIGHT); t.setLayoutParams(new LinearLayout.LayoutParams(-1,-2));
    SpannableString z=new SpannableString(t.getText()); z.setSpan(new android.text.style.RelativeSizeSpan(.5f),z.length()-2,z.length(),0); t.setText(z);
    String nm=o.optString("name"); TextView a=Ui.text(w,(nm.isEmpty()?"":nm+"، ")+days(o)+"، "+what(o),12,Ui.DIM); a.setMaxLines(1); a.setEllipsize(TextUtils.TruncateAt.END); a.setPadding(0,a.getPaddingTop()/2,0,0); a.setLayoutParams(new LinearLayout.LayoutParams(-1,-2)); if(!on){ t.setAlpha(.45f); a.setAlpha(.6f); }
    small(r,KICON[Math.max(0,kd)],"مشن بدلیں",Ui.ACC,()->edit(o)); small(r,R.drawable.i_edit,"بدلیں",Ui.ACC,()->edit(o));
    small(r,R.drawable.i_trash,"حذف",Ui.RED,()->ask("یہ الارم حذف کریں؟",()->{ Store.cancel(this,id); Store.remove(this,"l",id); Store.file(this,"sound",id).delete(); home(); }));
    Ui.flip(r,on,"الارم آن یا آف",x->{ try{ o.put("on",x); }catch(JSONException e){} Store.put(this,"l",o); plan(o); home(); });
  }
  ImageView small(LinearLayout r,int icon,String what,int color,Runnable f){ ImageView v=Ui.icon(r,icon,what,color,f); int p=Ui.dp(this,10); v.setBackground(new android.graphics.drawable.InsetDrawable(Ui.press(this,Ui.SOFT,0,20),Ui.dp(this,3))); v.setPadding(p,p,p,p); v.setLayoutParams(new LinearLayout.LayoutParams(Ui.dp(this,40),Ui.dp(this,40))); /* after the background, which sets its own */ return v; }
  void edit(JSONObject o){ try{ d=new JSONObject(o.toString()); }catch(JSONException e){ return; } put("kind",Store.kind(o)); if(o.optInt("times")==0) put("times",10); if(o.optString("say").isEmpty()) put("say",SAY[0]); go(this::form); }
  boolean plan(JSONObject o){ boolean ok=Store.schedule(this,o); if(!ok) say("فون نے الارم کی اجازت نہیں دی، اوپر ڈھال کے نشان سے اجازتیں دیکھیں"); return ok; }
  static String days(JSONObject o){ int r=o.optInt("rep"), m=o.optInt("days")&127; if(r==Store.ONCE) return "صرف ایک بار"; if(r!=Store.DAYS || m==127 || m==0) return "روزانہ"; int from=-1, to=-1, n=0; for(int i=0;i<7;i++) if((m>>DAY[i]&1)==1){ if(from<0) from=i; to=i; n++; } if(n>2 && to-from==n-1) return DAYS[from]+" تا "+DAYS[to];
    StringBuilder s=new StringBuilder(); for(int i=0;i<7;i++) if((m>>DAY[i]&1)==1) s.append(s.length()>0?"، ":"").append(DAYS[i]); return s.toString(); }
  /* the icon beside it already says which mission */
  String what(JSONObject o){ int n=o.optInt("times"); String kd=Store.kind(o); if(kd.equals("t")){ String s=o.optString("say"); return (s.length()>32?s.substring(0,30).trim()+"…":s)+" "+n; } if(kd.equals("q")) return n+" سوال"; if(kd.equals("p")){ JSONArray p=o.optJSONArray("photos"); return (p==null?0:p.length())+" تصویریں"; } JSONObject v=Store.get(this,"v",o.optInt("voice")); return (v==null?"آواز":v.optString("name"))+" "+n; }
  String tone(int id){ if(id==-1) return "تیز گھنٹی"; JSONObject s=id>0?Store.get(this,"s",id):null; return s==null?"فون کی ڈیفالٹ ٹون":s.optString("name"); }

  /* ---------- permissions ---------- */
  int miss; LinearLayout pcard;
  int needs(){ miss=0; pcard=null; checkAll(); return miss; }
  void perms(){
    LinearLayout l=page("اجازتیں",-1,this::home); Ui.text(l,"الارم ہر حال میں بجے، اس کے لیے یہ سب ضروری ہیں",16,Ui.DIM); miss=0; pcard=Ui.card(l,false); checkAll();
    if(Build.MANUFACTURER.toLowerCase(Locale.US).matches(".*(xiaomi|redmi|poco|oppo|realme|oneplus|vivo|huawei|honor|infinix|tecno|itel|transsion).*")) Ui.line(Ui.card(l,false),R.drawable.i_rise,"Auto-start بھی خود آن کریں","ورنہ یہ فون ایپ کو روک سکتا ہے",Ui.ACC,this::autostart);
    TextView t=Ui.text(l,ver(),14,Ui.DIM); t.setTypeface(android.graphics.Typeface.DEFAULT); t.setGravity(Gravity.CENTER);
  }
  String ver(){ try{ return getPackageManager().getPackageInfo(getPackageName(),0).versionName; }catch(Exception e){ return ""; } }
  void checkAll(){
    Intent app=new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS,me()); NotificationManager nm=getSystemService(NotificationManager.class);
    if(Build.VERSION.SDK_INT>=31) perm(R.drawable.i_alarm,"عین وقت پر الارم",getSystemService(AlarmManager.class).canScheduleExactAlarms(),new Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM,me()));
    perm(R.drawable.i_bell,"نوٹیفکیشن",nm.areNotificationsEnabled(),app);
    if(Build.VERSION.SDK_INT>=34) perm(R.drawable.i_image,"پوری سکرین پر الارم",nm.canUseFullScreenIntent(),new Intent(Settings.ACTION_MANAGE_APP_USE_FULL_SCREEN_INTENT,me()));
    perm(R.drawable.i_folder,"دوسری ایپس کے اوپر دکھانا",Settings.canDrawOverlays(this),new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION,me()));
    perm(R.drawable.i_torch,"بیٹری کی پابندی ہٹانا",getSystemService(PowerManager.class).isIgnoringBatteryOptimizations(getPackageName()),new Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS,me()));
    perm(R.drawable.i_mic,"مائیک (آواز اور تسبیح)",has(NEED[0]),app); perm(R.drawable.i_camera,"کیمرہ (تصویر کا مشن)",has(NEED[1]),app);
  }
  boolean has(String p){ return checkSelfPermission(p)==0; }
  Uri me(){ return Uri.parse("package:"+getPackageName()); }
  void perm(int icon,String name,boolean ok,Intent i){ if(!ok) miss++; if(pcard==null) return; if(ok) Ui.line(pcard,R.drawable.i_check,name,"مل چکی ہے",Ui.GREEN,null); else Ui.line(pcard,icon,name,"اجازت دینے کے لیے دبائیں",Ui.ACC,()->open(i)); }
  boolean open(Intent i){ try{ startActivity(i); return true; }catch(Exception e){ say("فون کی ترتیبات میں جا کر اجازت دیں"); return false; } }
  void autostart(){
    String[][] at={{"com.miui.securitycenter","com.miui.permcenter.autostart.AutoStartManagementActivity"},{"com.coloros.safecenter","com.coloros.safecenter.permission.startup.StartupAppListActivity"},{"com.oplus.safecenter","com.oplus.safecenter.permission.startup.StartupAppListActivity"},{"com.vivo.permissionmanager","com.vivo.permissionmanager.activity.BgStartUpManagerActivity"},{"com.huawei.systemmanager","com.huawei.systemmanager.startupmgr.ui.StartupNormalAppListActivity"},{"com.transsion.phonemaster","com.cyin.himgr.autostart.AutoStartActivity"}};
    for(String[] c:at) try{ startActivity(new Intent().setClassName(c[0],c[1])); return; }catch(Exception e){}
    open(new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS,me()));
  }

  /* ---------- one alarm ---------- */
  NumberPicker wheel(LinearLayout l,String[] v,int at,NumberPicker.OnValueChangeListener f){
    NumberPicker n=new NumberPicker(this); n.setDescendantFocusability(ViewGroup.FOCUS_BLOCK_DESCENDANTS); n.setMinValue(0); n.setMaxValue(v.length-1); n.setDisplayedValues(v); n.setValue(at); n.setWrapSelectorWheel(v.length>2);
    if(Build.VERSION.SDK_INT>=29){ n.setTextColor(Ui.INK); n.setTextSize(Ui.dp(this,Ui.low(this)?20:24)); n.setSelectionDividerHeight(0); } n.setOnValueChangedListener((x,o,w)->{ f.onValueChange(x,o,w); if(soon!=null) soon.setText(soonText()); }); l.addView(n,new LinearLayout.LayoutParams(Ui.dp(this,72),Ui.dp(this,Ui.low(this)?84:108))); return n;
  }
  /* the whole alarm in one card that fits one screen without scrolling: every setting is one thin line */
  void form(){
    String kd=Store.kind(d); boolean sums=kd.equals("q"); int id=d.optInt("id"), rep=d.optInt("rep"); LinearLayout l=page(id==0?"نیا الارم":"الارم بدلیں",-1,this::home); l.setPadding(l.getPaddingLeft(),0,l.getPaddingRight(),0);
    LinearLayout k=Ui.card(l,false), w=Ui.row(k); k.setClickable(false); k.setPadding(Ui.dp(this,12),Ui.dp(this,4),Ui.dp(this,12),Ui.dp(this,4)); k.setLayoutParams(Ui.lp(this,-1,-2,0,0,2,0,2)); w.setLayoutDirection(View.LAYOUT_DIRECTION_LTR); w.setGravity(Gravity.CENTER); w.setBackground(new android.graphics.drawable.InsetDrawable(Ui.shape(this,Ui.SOFT,0,12),0,Ui.dp(this,Ui.low(this)?28:36),0,Ui.dp(this,Ui.low(this)?28:36))); w.setPadding(0,0,0,0);
    String[] hs=new String[12], ms=new String[60]; for(int i=0;i<12;i++) hs[i]=String.valueOf(i==0?12:i); for(int i=0;i<60;i++) ms[i]=(i<10?"0":"")+i; int h=d.optInt("h");
    wheel(w,hs,h%12,(n,o,v)->put("h",d.optInt("h")/12*12+v)); wheel(w,ms,d.optInt("m"),(n,o,v)->put("m",v)); wheel(w,new String[]{"AM","PM"},h/12,(n,o,v)->put("h",d.optInt("h")%12+12*v));
    TextView t=Ui.text(k,"",13,Ui.ACC); t.setGravity(Gravity.CENTER); t.setPadding(0,t.getPaddingTop()/2,0,0); t.setLayoutParams(Ui.lp(this,-1,-2,0,0,0,0,5)); t.setText(soonText()); soon=t;

    LinearLayout r=Ui.seg(k); for(int i=0;i<3;i++){ int x=i; Ui.cell(r,0,REP[i],i==rep,()->{ put("rep",x); if(x==Store.DAYS && d.optInt("days")==0) put("days",62); form(); }); }
    if(rep==Store.DAYS){ LinearLayout f=Ui.seg(k); int m=d.optInt("days"); for(int i=0;i<7;i++){ int bit=1<<DAY[i]; Ui.cell(f,0,DAYS[i],(m&bit)!=0,()->{ put("days",m^bit); form(); }); } }
    TextView q=Ui.text(k,"بند کرنے کا مشن",12,Ui.DIM); if(Ui.low(this)) q.setVisibility(View.GONE); q.setPadding(0,q.getPaddingTop()/2,0,0); q.setLayoutParams(Ui.lp(this,-1,-2,0,4,2,4,0));
    LinearLayout z=Ui.seg(k); for(int i=0;i<4;i++){ String to=KIND[i]; Ui.cell(z,KICON[i],KINDS[i],kd.equals(to),()->{ if(to.equals("q")!=sums) put("times",to.equals("q")?3:10); put("kind",to); form(); }); }

    /* the mission's own line: what, and how many times */
    LinearLayout c=Ui.row(k), what=new LinearLayout(this); c.setMinimumHeight(Ui.dp(this,Ui.low(this)?36:42)); what.setGravity(Gravity.CENTER_VERTICAL); c.addView(what,new LinearLayout.LayoutParams(0,-2,1));
    if(kd.equals("t")) Ui.pick(what,d.optString("say"),at->says(at));
    else if(sums){ TextView e=Ui.text(what,"آسان جمع تفریق",13,Ui.DIM); e.setMaxLines(1); }
    else if(kd.equals("v")){ JSONObject v=Store.get(this,"v",d.optInt("voice")); Ui.pick(what,v==null?"آواز چنیں":v.optString("name"),at->go(()->voices(true))); }
    else { JSONArray p=d.optJSONArray("photos"); int n=p==null?0:p.length(); Ui.pick(what,n==0?"تصویر چنیں":n+" تصویریں چنی ہیں",at->go(()->photos(true))); }
    if(!kd.equals("p")){ int top=sums?20:100; int[] set=sums?SUMS:COUNTS; String unit=sums?" سوال":" بار"; String[] names=new String[set.length]; for(int i=0;i<set.length;i++) names[i]=set[i]+unit; TextView[] num={null}; java.util.function.IntConsumer put=n->{ put("times",Math.max(1,Math.min(top,n))); num[0].setText(d.optInt("times")+unit); };
      small(c,R.drawable.i_minus,"کم",Ui.ACC,()->put.accept(d.optInt("times")-1)); num[0]=Ui.pick(c,d.optInt("times")+unit,at->Ui.drop(at,names,d.optInt("times")+unit,i->put.accept(set[i]))); num[0].setGravity(Gravity.CENTER); num[0].setMinWidth(Ui.dp(this,50)); small(c,R.drawable.i_plus,"زیادہ",Ui.ACC,()->put.accept(d.optInt("times")+1)); }

    LinearLayout g=Ui.thin(k,R.drawable.i_music,"ٹون",tone(d.optInt("snd"))); Ui.pic(g,R.drawable.i_go,Ui.DIM,16); g.setOnClickListener(v->go(()->tones(true)));
    Ui.toggle(k,R.drawable.i_rise,"آہستہ سے تیز","ایک منٹ میں پوری آواز",d.optBoolean("rise"),on->put("rise",on));
    Ui.toggle(k,R.drawable.i_sun,"دوبارہ جانچ","5 منٹ بعد: جاگ رہے ہیں؟",d.optBoolean("again"),on->put("again",on));
    LinearLayout y=Ui.thin(k,R.drawable.i_edit,null,null); EditText e=field(d.optString("name"),"الارم کا نام، مثلاً: فجر"); e.setTextSize(14*Ui.K); e.setMinHeight(0); e.setBackground(null); e.setPadding(0,0,0,0); y.addView(e,Ui.lp(this,0,Ui.dp(this,Ui.low(this)?35:42),1,10,0,10,0)); e.addTextChangedListener(new TextWatcher(){ public void beforeTextChanged(CharSequence s,int a,int b,int c){} public void onTextChanged(CharSequence s,int a,int b,int c){} public void afterTextChanged(Editable s){ put("name",s.toString()); } });
    Ui.main(foot(),R.drawable.i_check,"الارم محفوظ کریں",()->set(false)); if(id!=0) Ui.side(foot(),R.drawable.i_bell,"آزمائیں",()->set(true));
  }
  /* the ready ones, then his own (taken from the alarms that use them), then a line to write a new one */
  void says(View at){
    LinkedHashSet<String> a=new LinkedHashSet<>(Arrays.asList(SAY)); a.add(d.optString("say")); JSONArray l=Store.list(this,"l"); for(int i=l.length()-1;i>=0 && a.size()<SAY.length+4;i--){ String s=l.optJSONObject(i).optString("say"); if(!s.isEmpty()) a.add(s); }
    a.add("✏️ اپنا ذکر لکھیں"); String[] s=a.toArray(new String[0]); Ui.drop(at,s,d.optString("say"),i->{ if(i<s.length-1){ put("say",s[i]); form(); } else own(); });
  }
  void own(){
    EditText e=field(Arrays.asList(SAY).contains(d.optString("say"))?"":d.optString("say"),"جو ذکر پڑھنا ہو"); e.setFilters(new InputFilter[]{new InputFilter.LengthFilter(80)}); LinearLayout box=new LinearLayout(this); int p=Ui.dp(this,20); box.setPadding(p,p,p,0); box.addView(e,new LinearLayout.LayoutParams(-1,-2));
    dress(new AlertDialog.Builder(this).setView(box).setPositiveButton("یہی لگائیں",(x,y)->{ String s=e.getText().toString().trim(); if(!s.isEmpty()){ put("say",s); form(); } }).setNegativeButton("رہنے دیں",null).show()); e.requestFocus();
  }
  /* test: save, then ring in 15 seconds */
  void set(boolean test){
    String kd=Store.kind(d); boolean photo=kd.equals("p"); JSONArray p=d.optJSONArray("photos");
    if(d.optInt("rep")==Store.DAYS && d.optInt("days")==0){ say("کم از کم ایک دن چنیں"); return; }
    if(photo && (p==null || p.length()==0)){ say("پہلے تصویر چنیں"); return; }
    if(kd.equals("v") && Store.get(this,"v",d.optInt("voice"))==null){ say("پہلے آواز چنیں"); return; }
    try{ JSONObject o=new JSONObject().put("id",d.optInt("id")==0?Store.newId(this):d.optInt("id")).put("h",d.optInt("h")).put("m",d.optInt("m")).put("on",true).put("snd",d.optInt("snd")).put("times",photo?0:d.optInt("times")).put("kind",kd).put("again",d.optBoolean("again")).put("say",d.optString("say")).put("rep",d.optInt("rep")).put("days",d.optInt("days")).put("rise",d.optBoolean("rise")).put("name",d.optString("name").trim());
      if(photo) o.put("photos",p); if(kd.equals("v")) o.put("voice",d.optInt("voice"));
      Store.put(this,"l",o); boolean ok=plan(o); if(ok && test && Store.test(this,o.optInt("id"))) say("15 سیکنڈ بعد بجے گا۔ ابھی سکرین بند کر دیں۔"); else if(ok) say("الارم محفوظ، "+left(Store.next(o))+" بعد بجے گا"); go(this::home);
    }catch(JSONException e){ say("محفوظ نہیں ہو سکا"); }
  }

  /* ---------- mission voices ---------- */
  void voices(boolean choose){
    LinearLayout l=page(choose?"آواز چنیں":"میری آوازیں",choose?-1:1,choose?this::form:this::home); JSONArray a=Store.list(this,"v");
    if(a.length()==0) empty(l,R.drawable.i_mic,"ابھی کوئی آواز محفوظ نہیں\nایک جملہ تین بار ریکارڈ کریں"); else Ui.text(l,"ایک آواز جتنے الارم میں چاہیں لگائیں",15,Ui.DIM);
    for(int i=0;i<a.length();i++){ JSONObject o=a.optJSONObject(i); int id=o.optInt("id"); boolean mine=choose && d.optInt("voice")==id; LinearLayout k=Ui.card(l,mine), b=Ui.row(k); k.setLayoutParams(Ui.lp(this,-1,-2,0,0,3,0,3)); k.setPadding(Ui.dp(this,4),Ui.dp(this,2),Ui.dp(this,4),Ui.dp(this,2)); k.setOnClickListener(x->{ if(choose){ put("voice",id); go(this::form); } else rename("v",id); });
      small(b,R.drawable.i_play,"سنیں",Ui.ACC,()->hear(Uri.fromFile(Store.file(this,"wav",id)))); if(mine) Ui.pic(b,R.drawable.i_check,Ui.GREEN,18); TextView t=Ui.text(b,o.optString("name"),15,Ui.INK); t.setMaxLines(1); t.setEllipsize(TextUtils.TruncateAt.END); t.setTextAlignment(View.TEXT_ALIGNMENT_VIEW_START); t.setLayoutParams(Ui.lp(this,0,-2,1,8,0,8,0)); small(b,R.drawable.i_mic,"آزمائیں",Ui.ACC,()->go(()->tryVoice(id,choose)));
      if(!choose){ small(b,R.drawable.i_edit,"نام",Ui.ACC,()->rename("v",id)); small(b,R.drawable.i_trash,"حذف",Ui.RED,()->{ if(Store.used(this,"v",id)) say("یہ آواز ایک الارم میں لگی ہوئی ہے"); else ask("آواز حذف کریں؟",()->{ hush(); Store.remove(this,"v",id); Store.file(this,"tpl",id).delete(); Store.file(this,"wav",id).delete(); screen.run(); }); }); } }
    Ui.main(foot(),R.drawable.i_mic,"نئی آواز ریکارڈ کریں",()->go(()->newVoice(choose)));
  }
  Dial dial(LinearLayout l){ Dial v=new Dial(this); LinearLayout.LayoutParams p=Ui.lp(this,-2,-2,0,0,28,0,20); p.gravity=Gravity.CENTER_HORIZONTAL; l.addView(v,p); return v; }
  /* the same phrase three times: 33%, 66%, 100% */
  void newVoice(boolean choose){
    LinearLayout l=page("نئی آواز",-1,()->voices(choose)); Ui.text(l,"ایک ہی جملہ تین بار ریکارڈ ہو گا، مثلاً: اللہ اکبر",16,Ui.DIM).setGravity(Gravity.CENTER);
    Dial v=dial(l); TextView msg=Ui.text(l,"دائرہ دبائیں اور جملہ بولیں",19,Ui.INK); msg.setGravity(Gravity.CENTER);
    List<double[][]> tpls=new ArrayList<>(); byte[][] first={null}; v.set(0,"0%","ریکارڈ کے لیے دبائیں");
    v.setOnClickListener(x->{ if(mic!=null || tpls.size()>=3) return; hush(); takeVoice(v,msg,tpls,first,choose); });
  }
  void takeVoice(Dial v,TextView msg,List<double[][]> tpls,byte[][] first,boolean choose){
    int[] pc={0,33,66,100}; int had=tpls.size(); List<double[]> f=new ArrayList<>(); int[] q={0,0}; Handler h=new Handler(Looper.getMainLooper()); Voice[] me={null}; boolean[] end={false};
    if(!has(NEED[0])){ requestPermissions(new String[]{NEED[0]},9); say("مائیک کی اجازت دیں"); return; }
    try{ me[0]=mic=new Voice((on,x)->h.post(()->{ if(mic==null || mic!=me[0] || end[0]) return; v.level(mic.level); q[1]++;
        if(on){ f.add(x); q[0]=0; } else if(!f.isEmpty()) q[0]++;
        if(q[0]<80 && q[1]<900) return;
        end[0]=true; mic.stop(); byte[] pcm=mic.audio(); mic=null; v.level=0; double[][] t=f.toArray(new double[0][]); String bad=null;
        if(t.length<30) bad="آواز بہت چھوٹی یا دھیمی تھی، دوبارہ بولیں";
        else if(had>0 && (t.length<tpls.get(0).length*.65 || t.length>tpls.get(0).length*1.5)) bad="جملہ پہلے جیسا نہیں تھا، وہی الفاظ بولیں";
        else if(had==2 && Voice.odd(tpls.get(0),tpls.get(1),t)) bad="یہ ریکارڈنگ باقی دو سے الگ ہے، دوبارہ بولیں";
        else { if(had==0) first[0]=pcm; tpls.add(t); }
        int n=tpls.size(); v.color(n==3?Ui.GREEN:Ui.ACC); v.set(pc[n]/100f,pc[n]+"%",n==3?"مکمل":"ریکارڈنگ "+(n+1)+" کے لیے دبائیں"); msg.setTextColor(bad==null?Ui.INK:Ui.RED);
        msg.setText(bad!=null?bad:n==1?"بہت خوب، دو بار اور":n==2?"بس ایک بار اور":"آواز محفوظ ہو گئی"); if(n<3) return;
        try{ int id=Store.newId(this); Store.write(Store.file(this,"tpl",id),tpls.toArray(new double[0][][])); Store.wav(Store.file(this,"wav",id),first[0]);
          Store.save(this,"v",Store.list(this,"v").put(new JSONObject().put("id",id).put("name","آواز "+(Store.list(this,"v").length()+1)))); if(choose) put("voice",id);
          Runnable here=screen; h.postDelayed(()->{ if(isDestroyed() || screen!=here) return; screen=()->voices(choose); shown=null; if(hasWindowFocus()){ screen.run(); rename("v",id); } },900);
        }catch(Exception e){ say("محفوظ نہیں ہو سکی"); } }));
      v.color(Ui.GREEN); v.set(pc[had]/100f,pc[had]+"%","اب بولیں"); msg.setTextColor(Ui.INK); msg.setText("سن رہا ہے…");
    }catch(Exception e){ mic=null; say("مائیک نہیں کھل سکا"); }
  }
  /* practice: 3, 2, 1, 0 exactly as the alarm will do it */
  void tryVoice(int id,boolean choose){
    JSONObject o=Store.get(this,"v",id); LinearLayout l=page("آواز آزمائیں",-1,()->voices(choose)); Ui.text(l,"تین بار بولیں: "+(o==null?"":o.optString("name")),17,Ui.DIM).setGravity(Gravity.CENTER);
    Dial v=dial(l); TextView msg=Ui.text(l,"اگر ہندسہ کم نہ ہو تو یہ آواز دوبارہ ریکارڈ کریں",16,Ui.DIM); msg.setGravity(Gravity.CENTER); v.set(0,"3","بولنے کے لیے دبائیں");
    v.setOnClickListener(z->{ if(mic!=null) return; if(!has(NEED[0])){ requestPermissions(new String[]{NEED[0]},9); return; }
      try{ Voice.Spot s=new Voice.Spot((double[][][])Store.read(Store.file(this,"tpl",id))); Handler h=new Handler(Looper.getMainLooper()); int[] hang={0,0,0}; Voice[] me={null};
        me[0]=mic=new Voice((on,x)->h.post(()->{ if(mic==null || mic!=me[0]) return; v.level(mic.level); hang[2]++; if(on){ hang[0]=0; s.push(x); } else if(++hang[0]==30) s.flush();
          if(s.count>hang[1]){ hang[1]=s.count; int n=Math.max(0,3-s.count); v.set((3-n)/3f,""+n,n==0?"مکمل":"سن رہا ہے"); }
          if(s.count>=3 || hang[2]>3000){ mic.stop(); mic=null; v.level=0; if(s.count>=3){ msg.setText("زبردست، یہ آواز الارم کے لیے تیار ہے"); msg.setTextColor(Ui.GREEN); } else v.set(0,"3","دوبارہ دبائیں"); } }));
        v.color(Ui.GREEN); v.set(0,"3","سن رہا ہے");
      }catch(Exception e){ mic=null; say("آواز نہیں کھل سکی"); } });
  }

  /* ---------- alarm tones ---------- */
  /* the tone ticked on this page; nothing changes until OK. null: page just opened */
  Integer picked; int playing, streamWas=-1; long recAt; Runnable unplay;
  void tones(boolean choose){
    if(picked==null) picked=choose?d.optInt("snd"):Store.prefs(this).getInt("snd",0);
    LinearLayout l=page(choose?"ٹون چنیں":"الارم کی ٹون",choose?-1:2,choose?this::form:this::home); JSONArray a=Store.list(this,"s"); Ui.text(l,"+ سے فون کی کوئی بھی آڈیو یا ویڈیو ڈالیں، پھر ٹون چن کر اوکے دبائیں",13,Ui.DIM); recRow(l); toneRow(l,0,choose); toneRow(l,-1,choose); for(int i=0;i<a.length();i++) toneRow(l,a.optJSONObject(i).optInt("id"),choose);
    if(rec!=null) return;
    Ui.main(foot(),R.drawable.i_check,"اوکے",()->{ if(choose){ put("snd",picked); go(this::form); } else whichAlarm(picked); });
    /* video too: what people download from the internet is often an mp4. Several files can be picked at once */
    Ui.side(foot(),R.drawable.i_plus,"آڈیو ڈالیں",()->{ try{ startActivityForResult(new Intent(Intent.ACTION_GET_CONTENT).setType("*/*").putExtra(Intent.EXTRA_MIME_TYPES,new String[]{"audio/*","video/*","application/ogg"}).putExtra(Intent.EXTRA_ALLOW_MULTIPLE,true).addCategory(Intent.CATEGORY_OPENABLE),choose?6:2); }catch(Exception e){ say("فائل ایپ نہیں ملی"); } });
  }
  /* the person's own voice as a tone: one thin line in the same list. While recording, the same line counts the time and stops it */
  void recRow(LinearLayout l){
    boolean on=rec!=null; LinearLayout k=Ui.card(l,false), r=Ui.row(k); k.setLayoutParams(Ui.lp(this,-1,-2,0,0,3,0,3)); k.setPadding(Ui.dp(this,4),Ui.dp(this,2),Ui.dp(this,14),Ui.dp(this,2)); k.setContentDescription(on?"ریکارڈنگ روکیں":"ریکارڈ"); if(on) k.setBackground(Ui.press(this,Ui.CARD,Ui.RED,22));
    Runnable f=()->{ if(rec==null){ if(!has(NEED[0])) requestPermissions(new String[]{NEED[0]},8); else if(startRec()) screen.run(); return; } int id=stopRec(); if(id!=0) picked=id; screen.run(); if(id!=0) rename("s",id); }; k.setOnClickListener(v->f.run()); small(r,on?R.drawable.i_stop:R.drawable.i_mic,on?"ریکارڈنگ روکیں":"ریکارڈ",Ui.RED,f);
    TextView t=Ui.text(r,on?"بولیں، پھر روکنے کے لیے دبائیں":"اپنی آواز ریکارڈ کر کے الارم لگائیں",14,on?Ui.RED:Ui.INK); t.setMaxLines(1); t.setEllipsize(TextUtils.TruncateAt.END); t.setLayoutParams(Ui.lp(this,0,-2,1,4,0,4,0));
    if(on){ Chronometer c=new Chronometer(this); c.setBase(recAt); c.setTextSize(16); c.setTextColor(Ui.RED); c.setTypeface(android.graphics.Typeface.DEFAULT_BOLD); r.addView(c); c.start(); }
  }
  /* one thin line: play, name, its own volume, and edit / delete for the person's own tones. Tapping the line ticks it */
  void toneRow(LinearLayout l,int id,boolean choose){
    boolean mine=picked==id; LinearLayout k=Ui.card(l,mine), r=Ui.row(k); k.setLayoutParams(Ui.lp(this,-1,-2,0,0,3,0,3)); k.setPadding(Ui.dp(this,4),Ui.dp(this,2),Ui.dp(this,4),Ui.dp(this,2)); k.setSelected(mine); k.setOnClickListener(v->{ picked=id; hush(); screen.run(); });
    ImageView[] b={null}; b[0]=small(r,R.drawable.i_play,"سنیں",Ui.ACC,()->{ if(player!=null && playing==id) hush(); else hearTone(id,b[0]); }); if(player!=null && playing==id) showStop(b[0]);
    if(mine) Ui.pic(r,R.drawable.i_check,Ui.GREEN,18); TextView t=Ui.text(r,tone(id),14,Ui.INK); t.setTextAlignment(View.TEXT_ALIGNMENT_VIEW_START); t.setMaxLines(1); t.setEllipsize(TextUtils.TruncateAt.END); t.setLayoutParams(Ui.lp(this,0,-2,1,4,0,4,0));
    Ui.pic(r,R.drawable.i_vol,Ui.DIM,16); SeekBar s=new SeekBar(this); s.setMax(100); s.setMin(20); s.setProgress(Store.prefs(this).getInt("vol"+id,100)); s.setContentDescription("والیوم"); int p=Ui.dp(this,10); s.setPadding(p,0,p,0); r.addView(s,new LinearLayout.LayoutParams(Ui.dp(this,id>0?72:110),Ui.dp(this,40)));
    s.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener(){
      public void onStartTrackingTouch(SeekBar x){ if(player==null || playing!=id) hearTone(id,b[0]); }
      public void onProgressChanged(SeekBar x,int v,boolean me){ if(!me) return; Store.prefs(Main.this).edit().putInt("vol"+id,v).apply(); t.setText("والیوم "+v); if(player!=null && playing==id){ float f=Store.loud(Main.this,id); player.setVolume(f,f); } }
      public void onStopTrackingTouch(SeekBar x){ t.setText(tone(id)); } });
    if(id>0){ ImageView[] e={ small(r,R.drawable.i_cut,"حصہ چنیں",Clip.to(this,id)>0?Ui.GREEN:Ui.ACC,()->openCut(id,choose)), small(r,R.drawable.i_edit,"نام",Ui.ACC,()->rename("s",id)), small(r,R.drawable.i_trash,"حذف",Ui.RED,()->{ if(Store.used(this,"s",id)) say("یہ ٹون ایک الارم میں لگی ہوئی ہے"); else ask("ٹون حذف کریں؟",()->{ hush(); Store.remove(this,"s",id); Store.file(this,"snd",id).delete(); SharedPreferences q=Store.prefs(this); q.edit().remove("vol"+id).remove("from"+id).remove("to"+id).commit(); if(q.getInt("snd",0)==id) q.edit().remove("snd").commit(); if(picked==id) picked=0; screen.run(); }); }) }; int w=Ui.dp(this,3.5f); for(ImageView i:e){ i.getLayoutParams().width=Ui.dp(this,35); i.setPadding(w*2,w*3,w*2,w*3); } }
  }
  void showStop(ImageView b){ b.setImageResource(R.drawable.i_stop); b.setContentDescription("روکیں"); unplay=()->{ b.setImageResource(R.drawable.i_play); b.setContentDescription("سنیں"); }; }
  /* exactly as loud as the alarm will be: on the alarm stream at full, times the tone's own volume. The phone's volume is put back afterwards */
  void hearTone(int id,ImageView b){ if(!loadTone(id)) return; Clip.keep(this,player,id); player.start(); showStop(b); }
  boolean loadTone(int id){
    if(rec!=null){ say("پہلے ریکارڈنگ روکیں"); return false; } hush(); AudioManager a=getSystemService(AudioManager.class); playing=id;
    try{ Uri u=id>0?Uri.fromFile(Store.file(this,"snd",id)):id==-1?Uri.fromFile(Svc.bell(this)):RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM); player=new MediaPlayer(); player.setAudioAttributes(new AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_ALARM).build()); player.setDataSource(this,u); player.setLooping(true); player.prepare(); float f=Store.loud(this,id); player.setVolume(f,f);
      try{ streamWas=a.getStreamVolume(AudioManager.STREAM_ALARM); a.setStreamVolume(AudioManager.STREAM_ALARM,a.getStreamMaxVolume(AudioManager.STREAM_ALARM),0); }catch(Exception e){} return true;
    }catch(Exception e){ hush(); say("یہ آواز نہیں چل سکی"); return false; } }

  /* ---------- only a part of a tone ---------- */
  void toTones(boolean choose,Integer tick){ quietAll(); shown=null; picked=tick; screen=()->tones(choose); screen.run(); }
  void openCut(int id,boolean choose){ Integer was=picked; int[] v={Clip.from(this,id),Clip.to(this,id)}; go(()->cut(id,choose,was,v)); }
  /* v: start and end. Play the file, and press "from here" and "up to here" at the right moments; the handles and +1 / -1 second do the same by hand */
  void cut(int id,boolean choose,Integer was,int[] v){
    LinearLayout l=page("آواز کا حصہ چنیں",-1,()->toTones(choose,was)); if(!loadTone(id)){ ui.post(()->toTones(choose,was)); return; } MediaPlayer m=player; int total=m.getDuration(); if(total<=Cut.LEAST){ say("یہ آواز بہت چھوٹی ہے، پوری بجے گی"); ui.post(()->toTones(choose,was)); return; }
    if(v[1]<=v[0] || v[1]>total){ v[0]=0; v[1]=total; } TextView n=Ui.text(l,tone(id),16,Ui.INK); n.setGravity(Gravity.CENTER); n.setMaxLines(1); n.setEllipsize(TextUtils.TruncateAt.END);
    /* a video shows its picture here, only to find the place; the alarm uses its sound */
    TextureView film=new TextureView(this); film.setVisibility(View.GONE); LinearLayout.LayoutParams q=Ui.lp(this,-2,Ui.dp(this,190),0,0,4,0,4); q.gravity=Gravity.CENTER_HORIZONTAL; l.addView(film,q);
    film.setSurfaceTextureListener(new TextureView.SurfaceTextureListener(){ public void onSurfaceTextureAvailable(android.graphics.SurfaceTexture t,int w,int h){ if(player==m) m.setSurface(new Surface(t)); } public void onSurfaceTextureSizeChanged(android.graphics.SurfaceTexture t,int w,int h){} public boolean onSurfaceTextureDestroyed(android.graphics.SurfaceTexture t){ if(player==m) m.setSurface(null); return true; } public void onSurfaceTextureUpdated(android.graphics.SurfaceTexture t){} });
    m.setOnVideoSizeChangedListener((x,w,h)->{ if(w>0 && h>0){ q.width=Math.min(l.getWidth()-l.getPaddingLeft()*2,q.height*w/h); film.setLayoutParams(q); film.setVisibility(View.VISIBLE); } });
    Cut c=new Cut(this); c.total=total; c.from=v[0]; c.to=v[1]; c.at=v[0]; m.seekTo(v[0],MediaPlayer.SEEK_CLOSEST); l.addView(c,Ui.lp(this,-1,-2,0,0,6,0,4));
    LinearLayout r=Ui.row(l); r.setLayoutDirection(View.LAYOUT_DIRECTION_LTR); TextView[] t=new TextView[2]; boolean[] part={false}; long[] wait={0};
    Runnable show=()->{ v[0]=c.from; v[1]=c.to; t[0].setText(Cut.time(c.from)); t[1].setText(Cut.time(c.to)); c.invalidate(); };
    java.util.function.IntConsumer seek=x->{ m.seekTo(x,MediaPlayer.SEEK_CLOSEST); c.at=x; wait[0]=SystemClock.uptimeMillis()+400; };
    for(int i=0;i<2;i++){ boolean end=i==1; LinearLayout k=Ui.card(r,false); k.setClickable(false); k.setLayoutParams(Ui.lp(this,0,-2,1,end?4:0,0,end?0:4,0)); int p=Ui.dp(this,8); k.setPadding(p,p,p,p); k.setGravity(Gravity.CENTER_HORIZONTAL);
      java.util.function.IntConsumer set=x->{ if(end){ if(x<c.from+Cut.LEAST){ say("آخر، شروع سے کم از کم 2 سیکنڈ بعد ہو"); return; } c.to=Math.min(total,x); } else { c.from=Math.max(0,Math.min(x,total-Cut.LEAST)); if(c.to<c.from+Cut.LEAST) c.to=total; } show.run(); };
      Ui.button(k,0,end?"یہاں تک":"یہاں سے شروع",Ui.PILL,Ui.ACC,()->set.accept(m.getCurrentPosition())).setLayoutParams(Ui.lp(this,-1,Ui.dp(this,44),0,0,0,0,4));
      LinearLayout g=Ui.row(k); small(g,R.drawable.i_minus,end?"آخر ایک سیکنڈ پہلے":"شروع ایک سیکنڈ پہلے",Ui.ACC,()->{ set.accept((end?c.to:c.from)-1000); seek.accept(end?Math.max(c.from,c.to-2000):c.from); }); t[i]=Ui.text(g,"",16,Ui.INK); t[i].setTypeface(android.graphics.Typeface.DEFAULT_BOLD); t[i].setTextSize(17); t[i].setPadding(0,0,0,0); t[i].setGravity(Gravity.CENTER); t[i].setLayoutParams(new LinearLayout.LayoutParams(0,-2,1)); small(g,R.drawable.i_plus,end?"آخر ایک سیکنڈ بعد":"شروع ایک سیکنڈ بعد",Ui.ACC,()->{ set.accept((end?c.to:c.from)+1000); seek.accept(end?Math.max(c.from,c.to-2000):c.from); }); }
    Ui.text(l,"چلائیں، پسند کی جگہ آئے تو «یہاں سے شروع»، ختم ہو تو «یہاں تک» دبائیں",13,Ui.DIM).setGravity(Gravity.CENTER);
    c.seek=seek; c.changed=show; show.run();
    ImageView go=Ui.icon(foot(),R.drawable.i_play,"چلائیں",Ui.ACC,()->{}); go.setLayoutParams(Ui.lp(this,Ui.dp(this,48),Ui.dp(this,48),0,4,0,4,0)); int p=Ui.dp(this,13); go.setPadding(p,p,p,p); go.setBackground(Ui.press(this,Ui.CARD,Ui.LINE,16));
    Runnable face=()->{ boolean on=m.isPlaying(); go.setImageResource(on?R.drawable.i_pause:R.drawable.i_play); go.setContentDescription(on?"ٹھہریں":"چلائیں"); };
    go.setOnClickListener(x->{ part[0]=false; if(m.isPlaying()) m.pause(); else m.start(); face.run(); });
    Ui.side(foot(),0,"حصہ سنیں",()->{ part[0]=true; seek.accept(c.from); m.start(); face.run(); });
    Ui.main(foot(),R.drawable.i_check,"محفوظ کریں",()->{ boolean all=c.from<300 && c.to>total-300; Clip.save(this,id,all?0:c.from,all?0:c.to); toTones(choose,id); });
    ui.post(new Runnable(){ public void run(){ if(player!=m) return; if(!c.moving && SystemClock.uptimeMillis()>wait[0]){ c.at=m.getCurrentPosition(); if(part[0] && m.isPlaying() && (c.at>=Math.min(c.to,total-150) || c.at<c.from-400)) seek.accept(c.from); c.invalidate(); } ui.postDelayed(this,60); } });
  }
  /* OK on the tones tab: one alarm, or all of them and every new one */
  void whichAlarm(int id){
    hush(); JSONArray a=Store.list(this,"l"); if(a.length()==0){ Store.prefs(this).edit().putInt("snd",id).commit(); say("نئے الارم میں یہی ٹون لگے گی"); return; }
    LinearLayout box=new LinearLayout(this); box.setOrientation(1); box.setLayoutDirection(View.LAYOUT_DIRECTION_RTL); int p=Ui.dp(this,18); box.setPadding(p,p,p,p/2); ScrollView s=new ScrollView(this); s.addView(box); Ui.text(box,"یہ ٹون کس الارم میں لگانی ہے؟",17,Ui.INK); LinearLayout k=new LinearLayout(this); k.setOrientation(1); box.addView(k); AlertDialog w=new AlertDialog.Builder(this).setView(s).create();
    Ui.line(k,R.drawable.i_check,"سب الارم","آئندہ نئے الارم میں بھی",Ui.ACC,()->{ for(int i=0;i<a.length();i++) setTone(a.optJSONObject(i),id); Store.prefs(this).edit().putInt("snd",id).commit(); w.dismiss(); say("ٹون سب الارم میں لگ گئی"); });
    for(int i=0;i<a.length();i++){ JSONObject o=a.optJSONObject(i); String n=o.optString("name"); Ui.line(k,R.drawable.i_alarm,Ui.clock(o.optInt("h"),o.optInt("m")),(n.isEmpty()?"":n+"، ")+"ابھی: "+tone(o.optInt("snd")),Ui.ACC,()->{ setTone(o,id); w.dismiss(); say("ٹون لگ گئی"); }); }
    w.show(); }
  void setTone(JSONObject o,int id){ try{ o.put("snd",id); }catch(JSONException e){} Store.put(this,"l",o); }
  boolean startRec(){
    if(!has(NEED[0])){ requestPermissions(new String[]{NEED[0]},9); return false; } hush(); recTo=new File(getCacheDir(),"rec");
    try{ rec=new MediaRecorder(); rec.setAudioSource(1); rec.setOutputFormat(2); rec.setAudioEncoder(3); rec.setAudioSamplingRate(44100); rec.setAudioEncodingBitRate(128000); rec.setOutputFile(recTo.getPath()); rec.prepare(); rec.start(); recAt=SystemClock.elapsedRealtime(); return true; }
    catch(Exception e){ rec.release(); rec=null; say("مائیک نہیں کھل سکا"); return false; }
  }
  int stopRec(){ boolean ok=true; try{ rec.stop(); }catch(Exception e){ ok=false; } rec.release(); rec=null; if(!ok){ say("ریکارڈنگ بہت چھوٹی تھی"); return 0; }
    try{ return addTone(new FileInputStream(recTo),"میری آواز "+(Store.list(this,"s").length()+1)); }catch(Exception e){ say("محفوظ نہیں ہو سکی"); return 0; } }
  int addTone(InputStream in,String name) throws Exception { int id=Store.newId(this); Store.copy(in,Store.file(this,"snd",id)); listTone(id,name); return id; }
  void listTone(int id,String name) throws JSONException { Store.save(this,"s",Store.list(this,"s").put(new JSONObject().put("id",id).put("name",name))); }
  /* chosen files become tones. The app keeps its own copy, so the tone stays even if the file is deleted. Copied away from the screen: a video can be large */
  void addFiles(List<Uri> us,boolean choose){
    say("ٹون محفوظ ہو رہی ہے"); JSONObject at=d; new Thread(()->{ int ok=0, last=0;
      for(Uri u:us){ int id=Store.newId(this); File f=Store.file(this,"snd",id); String n=fileName(u); boolean good=false; try{ Store.copy(getContentResolver().openInputStream(u),f); good=plays(f); }catch(Exception e){} if(!good){ f.delete(); continue; }
        ok++; last=id; ui.post(()->{ try{ listTone(id,n==null?"ٹون "+(Store.list(this,"s").length()+1):n); }catch(JSONException e){} }); }
      int k=ok, id=last; ui.post(()->{ say(k==0?"اس فائل میں آواز نہیں ملی، دوسری فائل چنیں":k<us.size()?k+" ٹون محفوظ، باقی فائلوں میں آواز نہیں ملی":k>1?k+" ٹون محفوظ ہو گئیں":"ٹون محفوظ ہو گئی"); if(isDestroyed()) return; if(k==0 || rec!=null) return; if(picked!=null){ picked=id; if(k==1){ openCut(id,choose); return; } } /* Android had closed the page meanwhile: the form is open again */ else if(choose && d==at && back!=null) put("snd",id); screen.run(); });
    }).start(); }
  String fileName(Uri u){ try(Cursor c=getContentResolver().query(u,new String[]{OpenableColumns.DISPLAY_NAME},null,null,null)){ if(c!=null && c.moveToFirst() && c.getString(0)!=null){ String n=c.getString(0).replaceAll("\\.[A-Za-z0-9]{2,4}$","").trim(); return n.isEmpty()?null:n.length()>40?n.substring(0,40):n; } }catch(Exception e){} return null; }
  /* opens it exactly as the alarm will; a video without sound is refused */
  boolean plays(File f){ MediaPlayer m=new MediaPlayer(); try{ m.setDataSource(f.getPath()); m.prepare(); MediaPlayer.TrackInfo[] t=m.getTrackInfo(); boolean any=t.length==0; for(MediaPlayer.TrackInfo x:t) any|=x.getTrackType()==MediaPlayer.TrackInfo.MEDIA_TRACK_TYPE_AUDIO; return any; }catch(Exception e){ return false; }finally{ m.release(); } }

  /* ---------- photos ---------- */
  void photos(boolean choose){
    LinearLayout l=page(choose?"تصویر چنیں":"تصویریں",choose?-1:3,choose?this::form:this::home); JSONArray a=Store.list(this,"p");
    if(a.length()==0) empty(l,R.drawable.i_image,"ایسی چیز کی تصویر لیں جو بستر سے دور ہو\nمثلاً واش بیسن"); else Ui.text(l,choose?"جتنی چنیں گے، الارم پر سب دوبارہ لینی ہوں گی":"ایسی چیز کی تصویر لیں جو بستر سے دور ہو، مثلاً واش بیسن",15,Ui.DIM);
    JSONArray now=d.optJSONArray("photos"); Set<Integer> on=new LinkedHashSet<>(); for(int i=0;now!=null && i<now.length();i++) on.add(now.optInt(i)); LinearLayout r=null;
    for(int i=0;i<a.length();i++){ int id=a.optJSONObject(i).optInt("id"); if(i%2==0) r=Ui.row(l); boolean mine=choose && on.contains(id);
      LinearLayout k=Ui.card(r,mine); int p=Ui.dp(this,8); k.setPadding(p,p,p,p); k.setLayoutParams(Ui.lp(this,0,-2,1,4,4,4,4));
      ImageView v=new ImageView(this); v.setImageBitmap(Ui.load(Store.file(this,"img",id),500)); v.setScaleType(ImageView.ScaleType.CENTER_CROP); v.setContentDescription("محفوظ تصویر"); v.setBackground(Ui.shape(this,Ui.WHITE,0,16)); v.setClipToOutline(true); k.addView(v,new LinearLayout.LayoutParams(-1,Ui.dp(this,150)));
      LinearLayout b=Ui.row(k); b.setPadding(0,p,0,0); b.setGravity(Gravity.CENTER);
      if(choose){ Ui.pic(b,mine?R.drawable.i_check:R.drawable.i_plus,mine?Ui.GREEN:Ui.DIM,20); TextView t=Ui.text(b,mine?"چنی ہوئی":"چنیں",15,mine?Ui.GREEN:Ui.DIM); t.setLayoutParams(Ui.lp(this,-2,-2,0,8,0,8,0)); k.setOnClickListener(x->{ if(!on.remove(id)) on.add(id); put("photos",new JSONArray(on)); screen.run(); }); }
      else { k.setClickable(false); Ui.icon(b,R.drawable.i_trash,"حذف",Ui.RED,()->{ if(Store.used(this,"p",id)) say("یہ تصویر ایک الارم میں لگی ہوئی ہے"); else ask("تصویر حذف کریں؟",()->{ Store.remove(this,"p",id); Store.file(this,"img",id).delete(); photos(false); }); }); } }
    if(a.length()%2==1) r.addView(new View(this),Ui.lp(this,0,1,1,4,4,4,4));
    Runnable snap=()->{ if(!has(NEED[1])){ requestPermissions(new String[]{NEED[1]},9); return; } go(()->shoot(choose)); }, pick=()->{ try{ startActivityForResult(new Intent(Intent.ACTION_GET_CONTENT).setType("image/*"),choose?4:3); }catch(Exception e){ say("گیلری نہیں ملی"); } };
    if(choose && !on.isEmpty()){ LinearLayout b=Ui.row(l); b.setPadding(0,Ui.dp(this,10),0,0); Ui.pill(b,R.drawable.i_camera,"نئی تصویر",Ui.INK,snap); Ui.pill(b,R.drawable.i_folder,"گیلری",Ui.INK,pick); Ui.main(foot(),R.drawable.i_check,"ہو گیا",()->go(this::form)); }
    else { Ui.main(foot(),R.drawable.i_camera,"تصویر کھینچیں",snap); Ui.side(foot(),R.drawable.i_folder,"گیلری",pick); }
  }
  void shoot(boolean choose){
    LinearLayout l=page("نئی تصویر",-1,()->photos(choose)); Cam c=new Cam(this,()->{ say("کیمرہ نہیں کھل سکا"); go(()->photos(choose)); }); l.addView(c,Ui.lp(this,-1,-2,0,0,8,0,8));
    Ui.main(foot(),R.drawable.i_camera,"تصویر لیں",()->{ Bitmap b=c.shot(); if(b==null) return; try{ addPhoto(b,choose); }catch(Exception e){ say("محفوظ نہیں ہو سکی"); } go(()->photos(choose)); }); Ui.side(foot(),R.drawable.i_torch,"ٹارچ",c::torch);
  }
  void addPhoto(Bitmap b,boolean choose) throws Exception {
    int id=Store.newId(this); try(OutputStream out=new FileOutputStream(Store.file(this,"img",id))){ b.compress(Bitmap.CompressFormat.JPEG,90,out); } Store.save(this,"p",Store.list(this,"p").put(new JSONObject().put("id",id)));
    if(choose){ JSONArray p=d.optJSONArray("photos"); if(p==null) p=new JSONArray(); put("photos",p.put(id)); } say("تصویر محفوظ ہو گئی");
  }
  protected void onActivityResult(int code,int res,Intent i){
    if(res!=RESULT_OK || i==null) return; ClipData many=i.getClipData();
    if(code==2 || code==6){ List<Uri> us=new ArrayList<>(); if(many!=null) for(int k=0;k<many.getItemCount();k++) us.add(many.getItemAt(k).getUri()); else if(i.getData()!=null) us.add(i.getData()); if(!us.isEmpty()) addFiles(us,code==6); return; }
    if(i.getData()==null) return; Uri u=i.getData();
    try{
      File f=new File(getCacheDir(),"pick"); Store.copy(getContentResolver().openInputStream(u),f); Bitmap b=Ui.load(f,1200); f.delete(); if(b==null){ say("تصویر نہیں کھل سکی"); return; } addPhoto(b,code==4);
    }catch(Exception e){ say("فائل نہیں پڑھی جا سکی"); }
  }
}
