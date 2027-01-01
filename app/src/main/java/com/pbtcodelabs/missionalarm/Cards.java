package com.pbtcodelabs.missionalarm;
import android.animation.Animator; import android.content.*; import android.content.res.ColorStateList; import android.graphics.*; import android.graphics.drawable.*; import android.net.Uri; import android.text.TextUtils; import android.view.*; import android.view.animation.*; import android.widget.*;
/* Our other apps, one visiting card after another, at the foot of the home page. Same cards, words, colours, movements and speeds as
   help/cards.js (the "new issue" page of the help desk); change them there and here together. One card in Urdu, the next in English, the other way round on the second lap.
   Never a price here. Works without internet; only the button needs it */
class Cards extends LinearLayout {
  static final String GH="https://github.com/pbtcodelabs-pbt/", SITE=GH+"pbtcodelabs-pbt.github.io/releases/download/", PLAY="https://play.google.com/store/apps/details?id=";
  /* name, link, title Urdu, title English, then four times: sign, Urdu, English */
  static final String[][] A={
    {"AIO POS",PLAY+"com.pbtcodelabs.aiopos","دکان کا مکمل حساب، ایک ایپ میں","Your whole shop in one app","🧾","فوری بل اور پرنٹ","Fast bill & print","📦","سٹاک اور منافع","Stock & profit","📒","گاہک کا کھاتہ","Customer khata","👥","ملازم، الگ PIN","Staff with own PIN"},
    {"My City Shines",PLAY+"com.pbtcodelabs.mycityshines","آپ کا شہر، آپ کی پہچان","Your city, your identity","🏪","شہر کے کاروبار","Local businesses","👨‍⚕️","ڈاکٹر اور سروسز","Doctors & services","🪪","اپنا بزنس کارڈ","Business card","📢","اپنا اشتہار","Your own ad"},
    {"Hifz Pro",PLAY+"io.github.pbtcodelabs_pbt.twa","حفظِ قرآن کا بہترین ساتھی","Your Quran hifz companion","🎧","پسند کے قاری","Choose your qari","🔁","آیت بار بار سنیں","Repeat any ayah","📖","اردو ترجمہ","Urdu translation","🗓️","روز کا شیڈول","Daily schedule"},
    {"Sabzi Mandi",GH+"SM/releases/download/sm-webview-apk/SabziMandi.apk","منڈی کا سارا حساب، آسان اردو میں","Complete mandi accounts","🧾","گاہک کا بل","Customer bills","🚚","بیوپاری اور چالان","Traders & challan","📦","سٹاک اور بکنگ","Stock & booking","💵","وصولی اور بقایا","Recovery & dues"},
    {"Maktaba",SITE+"apk-maktaba/Maktaba.apk","علماء اور طلبہ کی ڈیجیٹل لائبریری","A digital library for scholars","📚","کتابوں کی فہرست","Book catalogue","🔍","فوری تلاش","Quick search","📔","علمی ڈائری","Research diary","⏰","میری مصروفیات","My engagements"},
    {"Madrasa",GH+"Hifz-progress/releases/download/madrasa-apk/Madrasa.apk","مدرسے کا پورا نظام، موبائل پر","Run your madrasa on mobile","✅","روزانہ حاضری","Daily attendance","📈","حفظ کی پروگریس","Hifz progress","📝","امتحانی رپورٹ","Exam reports","👨‍👦","والدین کا لنک","Parents link"},
    {"Doodh Diary",SITE+"apk-doodhdiary/DoodhDiary.apk","دودھ اور گھر کا روز کا کھاتہ","Daily milk & home khata","🥛","روز کا اندراج","Daily entry","🧮","مہینے کا حساب","Monthly total","💰","ادائیگی اور بقایا","Payments & dues","☁️","ڈرائیو بیک اپ","Drive backup"},
    {"Medicine Record",SITE+"apk-medicineshelf/MedicineShelf.apk","گھر بھر کی دوائیں، ایک جگہ","Family medicines in one place","💊","دوا، تصویر کے ساتھ","Medicine photos","📋","ڈاکٹر کے نسخے","Prescriptions","👤","مریض کا ریکارڈ","Patient record","🔍","نام سے تلاش","Search by name"},
    {"Shopping List",SITE+"apk-shoppinglist/ShoppingList.apk","سامان کی خوبصورت لسٹ، فوراً","Beautiful lists in seconds","🛒","سامان کی لسٹ","Shopping list","💰","پرائس لسٹ","Price list","🎨","رنگین پوسٹر","Colourful poster","📲","واٹس ایپ شیئر","WhatsApp share"},
    {"Meter Tracker",SITE+"apk-metertracker/MeterTracker.apk","میٹر کی ریڈنگ، ہر وقت نظر میں","All your readings in view","⚡","کئی میٹر اکٹھے","Many meters","📊","مکمل رپورٹ","Full report","🔔","الرٹ","Alerts","💾","خودکار بیک اپ","Auto backup"}};
  static final int[] PIC={R.drawable.a_aio,R.drawable.a_mcs,R.drawable.a_hifzpro,R.drawable.a_sm,R.drawable.a_ma,R.drawable.a_hifz,R.drawable.a_ddl,R.drawable.a_ms,R.drawable.a_list,R.drawable.a_mt};
  /* start, end, title */
  static final int[][] C={{0xFF0B3B52,0xFF0D9488,0xFF5EEAD4},{0xFF581C87,0xFFDB2777,0xFFFBCFE8},{0xFF0F1F4D,0xFF1D4ED8,0xFFFDE68A},{0xFF1A5C12,0xFF4D9A0C,0xFFD9F99D},{0xFF4A1C10,0xFF92400E,0xFFFCD34D},{0xFF064E3B,0xFF059669,0xFFA7F3D0},{0xFF075985,0xFF0284C7,0xFFE0F2FE},{0xFF881337,0xFFE11D48,0xFFFECDD3},{0xFF7C2D12,0xFFD9480F,0xFFFED7AA},{0xFF18181B,0xFF52525B,0xFFFACC15}};
  static final int[] SPEED={10000,7000,4500,3000,2000};
  /* kept while the app is open, so a redrawn page goes on with the same card */
  static int at, fx; int sp; final FrameLayout stage; final LinearLayout dots; final TextView slow, fast; final Runnable next=()->{ step(); run(); };
  Cards(Context c){ super(c); setOrientation(VERTICAL); setClipChildren(false); sp=Math.max(0,Math.min(4,Store.prefs(c).getInt("cards",2)));
    stage=new FrameLayout(c); stage.setClipChildren(false); addView(stage,new LayoutParams(-1,-2)); stage.addView(card(at));
    LinearLayout r=Ui.row(this); r.setPadding(0,Ui.dp(c,6),0,0); slow=speed(r,"🐢 آہستہ",-1); dots=new LinearLayout(c); dots.setGravity(Gravity.CENTER); r.addView(dots,new LayoutParams(0,-2,1)); fast=speed(r,"🐇 تیز",1); for(int i=0;i<A.length;i++) dots.addView(new View(c)); mark(); }
  TextView speed(LinearLayout r,String s,int d){ Context c=getContext(); TextView t=new TextView(c); t.setText(s); t.setTypeface(Ui.font(c)); t.setTextSize(13*Ui.K); t.setTextColor(Ui.INK); t.setGravity(Gravity.CENTER); t.setMaxLines(1); t.setPadding(Ui.dp(c,12),0,Ui.dp(c,12),0); t.setBackground(Ui.press(c,Ui.CARD,Ui.LINE,17)); r.addView(t,new LayoutParams(-2,Ui.dp(c,34)));
    t.setOnClickListener(v->{ sp=Math.max(0,Math.min(4,sp+d)); Store.prefs(c).edit().putInt("cards",sp).apply(); mark(); step(); run(); }); return t; }
  void mark(){ Context c=getContext(); for(int i=0;i<A.length;i++){ boolean on=i==at%A.length; View v=dots.getChildAt(i); v.setBackground(Ui.shape(c,on?Ui.ACC:Ui.LINE,0,3)); v.setLayoutParams(Ui.lp(c,Ui.dp(c,on?16:6),Ui.dp(c,6),0,2,0,2,0)); } slow.setEnabled(sp>0); slow.setAlpha(sp>0?1:.4f); fast.setEnabled(sp<4); fast.setAlpha(sp<4?1:.4f); }
  void run(){ removeCallbacks(next); if(getWindowVisibility()==VISIBLE) postDelayed(next,SPEED[sp]); }
  /* no work at all while the page is not on the screen */
  protected void onWindowVisibilityChanged(int v){ super.onWindowVisibilityChanged(v); run(); }
  protected void onDetachedFromWindow(){ super.onDetachedFromWindow(); removeCallbacks(next); }
  void step(){
    at=(at+1)%(A.length*2); fx=(fx+1)%6; while(stage.getChildCount()>1) stage.removeViewAt(0);
    View old=stage.getChildAt(0), v=card(at); stage.addView(v); mark(); old.animate().cancel(); old.animate().alpha(0).scaleX(.94f).scaleY(.94f).setDuration(450).withEndAction(()->stage.removeView(old)).start();
    float w=stage.getWidth(), h=stage.getHeight();
    if(fx==4){ v.setVisibility(INVISIBLE); v.post(()->{ if(!v.isAttachedToWindow()) return; v.setVisibility(VISIBLE); Animator a=ViewAnimationUtils.createCircularReveal(v,v.getWidth()/2,v.getHeight()/2,0,(float)Math.hypot(v.getWidth(),v.getHeight())/2); a.setDuration(750); a.start(); }); return; }
    v.setAlpha(0); if(fx==0){ v.setScaleX(.7f); v.setScaleY(.7f); } if(fx==1) v.setTranslationX(w*.7f); if(fx==2){ v.setCameraDistance(8000*getResources().getDisplayMetrics().density); v.setRotationY(88); } if(fx==3) v.setTranslationY(h*.45f); if(fx==5){ v.setTranslationX(-w*.7f); v.setRotation(-5); }
    v.animate().alpha(1).scaleX(1).scaleY(1).translationX(0).translationY(0).rotation(0).rotationY(0).setDuration(700).setInterpolator(new DecelerateInterpolator(2)).start();
  }
  View card(int k){
    Context c=getContext(); int n=A.length, i=k%n; boolean en=(k+(k<n?0:1))%2==1, play=A[i][1].startsWith(PLAY); String[] a=A[i]; int[] q=C[i];
    LinearLayout l=new LinearLayout(c); l.setOrientation(VERTICAL); l.setLayoutDirection(en?LAYOUT_DIRECTION_LTR:LAYOUT_DIRECTION_RTL); int p=Ui.dp(c,12); l.setPadding(p,p,p,p);
    GradientDrawable g=new GradientDrawable(GradientDrawable.Orientation.TL_BR,new int[]{q[0],q[1]}); g.setCornerRadius(Ui.dp(c,20)); l.setBackground(new RippleDrawable(ColorStateList.valueOf(0x40FFFFFF),g,null)); l.setElevation(Ui.dp(c,3));
    LinearLayout r=Ui.row(l); ImageView v=new ImageView(c); v.setImageResource(PIC[i]); v.setScaleType(ImageView.ScaleType.CENTER_CROP); v.setBackground(Ui.shape(c,-1,0,14)); v.setClipToOutline(true); r.addView(v,new LayoutParams(Ui.dp(c,52),Ui.dp(c,52)));
    LinearLayout t=new LinearLayout(c); t.setOrientation(VERTICAL); r.addView(t,Ui.lp(c,0,-2,1,12,0,12,0)); word(t,a[0],20,-1,true,true); word(t,a[en?3:2],en?13.5f:15,q[2],en,false);
    for(int y=0;y<2;y++){ LinearLayout f=Ui.row(l); ((LayoutParams)f.getLayoutParams()).topMargin=Ui.dp(c,y==0?9:6); for(int x=0;x<2;x++){ int o=4+(y*2+x)*3; TextView w=word(f,a[o]+"  "+a[o+(en?2:1)],en?12.5f:13.5f,-1,en,false); w.setGravity(Gravity.CENTER_VERTICAL|Gravity.START); w.setPadding(Ui.dp(c,9),0,Ui.dp(c,6),0); w.setBackground(Ui.shape(c,0x24FFFFFF,0,11)); w.setLayoutParams(Ui.lp(c,0,Ui.dp(c,31),1,x==0^!en?0:3,0,x==0^!en?3:0,0)); } }
    TextView b=word(l,play?en?"▶ Install from Google Play":"▶ Google Play سے انسٹال کریں":en?"⬇️ Download the app":"⬇️ ایپ ڈاؤن لوڈ کریں",en?14.5f:15,q[0],en,true); b.setTextAlignment(TEXT_ALIGNMENT_GRAVITY); b.setGravity(Gravity.CENTER); b.setBackground(Ui.shape(c,-1,0,19)); b.setPadding(0,0,0,0); b.setLayoutParams(Ui.lp(c,-1,Ui.dp(c,38),0,0,10,0,0));
    l.setContentDescription(a[0]+" card"); l.setOnClickListener(z->{ try{ c.startActivity(new Intent(Intent.ACTION_VIEW,Uri.parse(a[1]))); if(!play) Toast.makeText(c,en?"Downloading. Open the file and tap Install":"ڈاؤن لوڈ شروع، فائل کھول کر Install دبائیں",Toast.LENGTH_LONG).show(); }catch(Exception e){ Toast.makeText(c,"یہ لنک اس فون پر نہیں کھل سکا",Toast.LENGTH_LONG).show(); } });
    l.setLayoutParams(new FrameLayout.LayoutParams(-1,-2)); return l;
  }
  TextView word(LinearLayout to,String s,float size,int color,boolean latin,boolean bold){ Context c=getContext(); TextView t=new TextView(c); t.setText(s); t.setTypeface(latin?Typeface.create("sans-serif",bold?Typeface.BOLD:Typeface.NORMAL):Ui.font(c)); t.setTextSize(latin?size:size*Ui.K); t.setTextColor(color); t.setMaxLines(1); t.setEllipsize(TextUtils.TruncateAt.END); if(!latin) t.setIncludeFontPadding(false); t.setTextAlignment(TEXT_ALIGNMENT_VIEW_START); t.setTextDirection(latin?TEXT_DIRECTION_LTR:TEXT_DIRECTION_RTL); to.addView(t,new LayoutParams(-1,-2)); return t; }
}
