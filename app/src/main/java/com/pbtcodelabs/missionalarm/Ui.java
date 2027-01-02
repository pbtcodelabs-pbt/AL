package com.pbtcodelabs.missionalarm;
import android.content.*; import android.content.res.ColorStateList; import android.graphics.*; import android.graphics.drawable.*; import android.media.ExifInterface; import android.text.TextUtils; import android.view.*; import android.widget.*; import java.io.*; import java.util.Locale;
/* One button system for the whole app:
   MAIN  blue, 48dp, one per page, always in the footer
   SIDE  outlined, 48dp, stands next to MAIN
   PILL  soft, 44dp, only as wide as its text, for actions inside a card
   seg   thin strip, for choosing one (or some) of several
   pick  small drop-down, as wide as its text
   icon  44dp round, icon only
   thin  settings line, 42dp: icon, title, quiet hint, arrow or switch
   line  taller row with the value under the title */
class Ui {
  /* light, calm palette: INK text, DIM quiet text, ACC the one strong colour */
  static final int WHITE=0xFFFFFFFF, CARD=0xF7FFFFFF, LINE=0xFFB7CBDD, SOFT=0x170B5F9E, INK=0xFF14304B, DIM=0xFF50667D, ACC=0xFF0B5F9E, TINT=0x240B5F9E, GREEN=0xFF0A7A4B, RED=0xFFC2352B;
  static final int MAIN=0, SIDE=1, PILL=2;
  /* Nastaleeq looks small at a given size, so Urdu text is enlarged by K */
  static final float K=1.22f; static Typeface font;
  static Typeface font(Context c){ if(font==null) try{ font=c.getResources().getFont(R.font.nastaleeq); }catch(Exception e){ font=Typeface.DEFAULT; } return font; }
  static void clockFont(TextView t,float size){ t.setTypeface(Typeface.create("sans-serif-light",0)); t.setTextSize(size); t.setPadding(0,0,0,0); }
  static int dp(Context c,float v){ return (int)(v*c.getResources().getDisplayMetrics().density+.5f); }
  static Drawable shape(Context c,int fill,int edge,float radius){ GradientDrawable g=new GradientDrawable(); g.setColor(fill); g.setCornerRadius(dp(c,radius)); if(edge!=0) g.setStroke(dp(c,1.5f),edge); return g; }
  static Drawable press(Context c,int fill,int edge,float radius){ return new RippleDrawable(ColorStateList.valueOf(0x33406C94),shape(c,fill,edge,radius),shape(c,-1,0,radius)); }
  static LinearLayout.LayoutParams lp(Context c,int w,int h,float weight,int l,int t,int r,int b){ LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(w,h,weight); p.setMargins(dp(c,l),dp(c,t),dp(c,r),dp(c,b)); return p; }
  static TextView text(LinearLayout l,String s,float size,int color){ TextView t=new TextView(l.getContext()); t.setText(s); t.setTypeface(font(l.getContext())); t.setTextSize(size*K); t.setLineSpacing(0,1.05f); t.setIncludeFontPadding(false); /* room for dots and the arm of kaf, which rise above the line */ t.setPadding(0,(int)(size*K*.36f*l.getResources().getDisplayMetrics().scaledDensity),0,0); t.setTextColor(color); l.addView(t,lp(l.getContext(),-1,-2,0,0,2,0,2)); return t; }
  static ImageView pic(LinearLayout l,int icon,int color,float size){ Context c=l.getContext(); ImageView v=new ImageView(c); v.setImageResource(icon); v.setImageTintList(ColorStateList.valueOf(color)); l.addView(v,new LinearLayout.LayoutParams(dp(c,size),dp(c,size))); return v; }

  static LinearLayout button(LinearLayout to,int icon,String s,int style,int color,Runnable r){
    Context c=to.getContext(); boolean pill=style==PILL; LinearLayout b=new LinearLayout(c); b.setGravity(Gravity.CENTER); int p=dp(c,pill?13:12); b.setPadding(p,0,p,0);
    if(icon!=0) pic(b,icon,color,pill?18:22);
    TextView t=new TextView(c); t.setText(s); t.setTypeface(font(c)); t.setTextSize((pill?14:17)*K); t.setTextColor(color); t.setMaxLines(1); t.setEllipsize(TextUtils.TruncateAt.END); t.setTranslationY(-dp(c,2)); b.addView(t,lp(c,-2,-2,0,icon==0?0:7,0,icon==0?0:7,0));
    b.setBackground(style==MAIN?press(c,ACC,0,16):style==SIDE?press(c,CARD,LINE,16):press(c,SOFT,0,16)); b.setClickable(true); b.setFocusable(true); b.setContentDescription(s); b.setOnClickListener(v->r.run());
    to.addView(b,pill?lp(c,-2,dp(c,44),0,0,0,8,0):lp(c,0,dp(c,48),1,4,0,4,0)); return b; }
  static LinearLayout main(LinearLayout to,int icon,String s,Runnable r){ return button(to,icon,s,MAIN,WHITE,r); }
  static LinearLayout side(LinearLayout to,int icon,String s,Runnable r){ return button(to,icon,s,SIDE,INK,r); }
  static LinearLayout pill(LinearLayout to,int icon,String s,int color,Runnable r){ LinearLayout b=button(to,icon,s,PILL,color,r); ((LinearLayout.LayoutParams)b.getLayoutParams()).setMargins(0,0,0,0); ((LinearLayout.LayoutParams)b.getLayoutParams()).setMarginEnd(dp(to.getContext(),8)); return b; }
  static ImageView icon(LinearLayout to,int icon,String what,int color,Runnable r){ Context c=to.getContext(); ImageView v=pic(to,icon,color,44); int p=dp(c,11); v.setPadding(p,p,p,p); v.setBackground(press(c,SOFT,0,22)); v.setContentDescription(what); v.setOnClickListener(x->r.run()); return v; }
  static TextView chip(ViewGroup to,String s,boolean on,Runnable r){ Context c=to.getContext(); TextView t=new TextView(c); t.setText(s); t.setTypeface(font(c)); t.setTextSize(15*K); t.setGravity(Gravity.CENTER); t.setMaxLines(1); t.setPadding(dp(c,14),0,dp(c,14),0); t.setTextColor(on?WHITE:INK); t.setBackground(on?press(c,ACC,0,16):press(c,CARD,LINE,16)); t.setSelected(on); t.setOnClickListener(v->r.run()); to.addView(t,new LinearLayout.LayoutParams(-2,dp(c,44))); return t; }
  static LinearLayout card(LinearLayout l,boolean marked){ Context c=l.getContext(); LinearLayout k=new LinearLayout(c); k.setOrientation(1); k.setPadding(dp(c,16),dp(c,10),dp(c,16),dp(c,12)); k.setBackground(press(c,CARD,marked?ACC:0xFFD5E2EE,22)); l.addView(k,lp(c,-1,-2,0,0,6,0,6)); return k; }
  static LinearLayout row(LinearLayout l){ LinearLayout r=new LinearLayout(l.getContext()); r.setGravity(Gravity.CENTER_VERTICAL); l.addView(r,new LinearLayout.LayoutParams(-1,-2)); return r; }
  static LinearLayout line(LinearLayout card,int icon,String title,String value,int color,Runnable r){
    Context c=card.getContext(); if(card.getChildCount()>0){ View d=new View(c); d.setBackgroundColor(0x1F14304B); card.addView(d,new LinearLayout.LayoutParams(-1,Math.max(1,dp(c,.7f)))); }
    LinearLayout k=row(card); k.setMinimumHeight(dp(c,60)); pic(k,icon,color,24); LinearLayout t=new LinearLayout(c); t.setOrientation(1); k.addView(t,lp(c,0,-2,1,12,0,12,0));
    TextView h=text(t,title,16,INK); h.setTextAlignment(View.TEXT_ALIGNMENT_VIEW_START); h.setLayoutParams(new LinearLayout.LayoutParams(-1,-2)); if(value!=null && !value.isEmpty()) text(t,value,13,DIM).setLayoutParams(new LinearLayout.LayoutParams(-1,-2));
    if(r!=null){ pic(k,R.drawable.i_go,DIM,20); k.setBackground(press(c,0,0,12)); k.setOnClickListener(v->r.run()); } return k; }
  /* a short screen: the alarm form is set tighter so that it still fits without scrolling */
  static boolean low(Context c){ return c.getResources().getConfiguration().screenHeightDp<700; }
  /* several choices side by side in one thin strip */
  static LinearLayout seg(LinearLayout to){ Context c=to.getContext(); LinearLayout r=row(to); int p=dp(c,2); r.setPadding(p,p,p,p); r.setBackground(shape(c,SOFT,0,12)); r.setLayoutParams(lp(c,-1,-2,0,0,3,0,3)); return r; }
  static void cell(LinearLayout seg,int icon,String s,boolean on,Runnable r){ Context c=seg.getContext(); int col=on?WHITE:INK; LinearLayout b=new LinearLayout(c); b.setGravity(Gravity.CENTER); b.setBackground(press(c,on?ACC:0,0,10)); b.setSelected(on); b.setContentDescription(s); b.setOnClickListener(v->r.run()); seg.addView(b,lp(c,-2,dp(c,low(c)?30:34),1,1,0,1,0));
    if(icon!=0) pic(b,icon,col,16); TextView t=new TextView(c); t.setText(s); t.setTypeface(font(c)); t.setTextSize(13*K); t.setTextColor(col); t.setMaxLines(1); t.setTranslationY(-dp(c,2)); LinearLayout.LayoutParams q=lp(c,-2,-2,0,0,0,0,0); if(icon!=0) q.setMarginStart(dp(c,5)); b.addView(t,q); }
  /* a small drop-down, only as wide as its text; returns the text so it can change */
  static TextView pick(LinearLayout to,String s,java.util.function.Consumer<View> f){ Context c=to.getContext(); LinearLayout b=new LinearLayout(c); b.setGravity(Gravity.CENTER); b.setPadding(dp(c,10),0,dp(c,8),0); b.setBackground(press(c,SOFT,0,10)); b.setOnClickListener(v->f.accept(b)); to.addView(b,new LinearLayout.LayoutParams(-2,dp(c,32)));
    TextView t=new TextView(c); t.setText(s); t.setTypeface(font(c)); t.setTextSize(14*K); t.setTextColor(INK); t.setMaxLines(1); t.setEllipsize(TextUtils.TruncateAt.END); t.setTranslationY(-dp(c,2)); b.addView(t,new LinearLayout.LayoutParams(-2,-2,1)); pic(b,R.drawable.i_go,ACC,14).setRotation(-90); return t; }
  static void drop(View at,String[] s,String now,java.util.function.IntConsumer f){ Context c=at.getContext(); LinearLayout l=new LinearLayout(c); l.setOrientation(1); l.setLayoutDirection(View.LAYOUT_DIRECTION_RTL); int p=dp(c,5); l.setPadding(p,p,p,p); PopupWindow w=new PopupWindow(l,-2,-2,true); w.setBackgroundDrawable(shape(c,WHITE,LINE,14)); w.setElevation(dp(c,8));
    for(int i=0;i<s.length;i++){ int k=i; boolean on=s[i].equals(now); TextView t=text(l,s[i],14,on?ACC:INK); t.setMaxLines(1); t.setEllipsize(TextUtils.TruncateAt.END); t.setPadding(dp(c,14),0,dp(c,14),dp(c,3)); t.setGravity(Gravity.CENTER_VERTICAL); t.setBackground(press(c,on?TINT:0,0,10)); t.setOnClickListener(v->{ w.dismiss(); f.accept(k); }); t.setLayoutParams(new LinearLayout.LayoutParams(-1,dp(c,38))); } w.showAsDropDown(at,0,dp(c,2)); }
  /* one thin settings line: icon, title, and the rest of it quieter on the same line */
  static LinearLayout thin(LinearLayout card,int icon,String title,String hint){ Context c=card.getContext(); View d=new View(c); d.setBackgroundColor(0x1F14304B); card.addView(d,new LinearLayout.LayoutParams(-1,Math.max(1,dp(c,.7f)))); LinearLayout k=row(card); k.setMinimumHeight(dp(c,low(c)?35:42)); pic(k,icon,ACC,20); if(title==null) return k;
    TextView h=text(k,title,15,INK), v=text(k,hint,12,DIM); h.setMaxLines(1); h.setLayoutParams(lp(c,-2,-2,0,10,0,10,0)); v.setMaxLines(1); v.setEllipsize(TextUtils.TruncateAt.END); v.setTextAlignment(View.TEXT_ALIGNMENT_VIEW_START); v.setLayoutParams(new LinearLayout.LayoutParams(0,-2,1)); k.setBackground(press(c,0,0,10)); return k; }
  static void toggle(LinearLayout card,int icon,String title,String hint,boolean on,java.util.function.Consumer<Boolean> f){ LinearLayout k=thin(card,icon,title,hint); Switch s=flip(k,on,title,f); s.setMinHeight(0); s.setMinimumHeight(0); k.setOnClickListener(v->s.toggle()); }
  static Switch flip(LinearLayout k,boolean on,String what,java.util.function.Consumer<Boolean> f){ Switch s=new Switch(k.getContext()); s.setChecked(on); s.setContentDescription(what); s.setMinHeight(dp(k.getContext(),48)); s.setOnCheckedChangeListener((v,x)->f.accept(x)); k.addView(s); return s; }

  static String clock(int h,int m){ return String.format(Locale.US,"%d:%02d %s",h%12==0?12:h%12,m,h<12?"AM":"PM"); }
  /* longest side up to "max" px, turned upright; null if unreadable */
  static Bitmap load(File f,int max){
    BitmapFactory.Options o=new BitmapFactory.Options(); o.inJustDecodeBounds=true; BitmapFactory.decodeFile(f.getPath(),o);
    int big=Math.max(o.outWidth,o.outHeight), k=1; while(big/k>max) k*=2; o.inJustDecodeBounds=false; o.inSampleSize=k;
    Bitmap b=BitmapFactory.decodeFile(f.getPath(),o); if(b==null) return null;
    int turn=0; try{ int e=new ExifInterface(f.getPath()).getAttributeInt(ExifInterface.TAG_ORIENTATION,1); turn=e==6?90:e==3?180:e==8?270:0; }catch(IOException x){}
    if(turn==0) return b; Matrix m=new Matrix(); m.postRotate(turn); return Bitmap.createBitmap(b,0,0,b.getWidth(),b.getHeight(),m,true);
  }
  /* edge-direction signature of the centre of a photo */
  static double[] sig(Bitmap src,double zoom,double dx,double dy){
    int N=64; int s=(int)(Math.min(src.getWidth(),src.getHeight())*zoom);
    int x=Math.max(0,Math.min(src.getWidth()-s,(int)((src.getWidth()-s)/2+dx*s))), y=Math.max(0,Math.min(src.getHeight()-s,(int)((src.getHeight()-s)/2+dy*s)));
    Bitmap b=Bitmap.createScaledBitmap(Bitmap.createBitmap(src,x,y,s,s),N,N,true);
    double[] g=new double[N*N], h=new double[4*4*8]; for(int i=0;i<N*N;i++){ int c=b.getPixel(i%N,i/N); g[i]=.3*Color.red(c)+.59*Color.green(c)+.11*Color.blue(c); }
    for(int r=1;r<N-1;r++) for(int k=1;k<N-1;k++){ int i=r*N+k; double gx=g[i+1]-g[i-1], gy=g[i+N]-g[i-N], m=Math.hypot(gx,gy); if(m<4) continue; double a=Math.atan2(gy,gx); if(a<0) a+=Math.PI; h[((r*4/N)*4+(k*4/N))*8+((int)(a/Math.PI*8))%8]+=m; }
    double mean=0; for(int i=0;i<h.length;i++){ h[i]=Math.sqrt(h[i]); mean+=h[i]/h.length; } double n=0; for(int i=0;i<h.length;i++){ h[i]-=mean; n+=h[i]*h[i]; } n=Math.sqrt(n); if(n==0) n=1; for(int i=0;i<h.length;i++) h[i]/=n; return h;
  }
  static double match(Bitmap ref,Bitmap shot){ double[] a=sig(ref,.9,0,0); double best=-1; for(double z:new double[]{.75,.85,.95}) for(double dx=-.1;dx<=.11;dx+=.05) for(double dy=-.1;dy<=.11;dy+=.05){ double[] b=sig(shot,z,dx,dy); double s=0; for(int i=0;i<a.length;i++) s+=a[i]*b[i]; best=Math.max(best,s); } return best; }
}
