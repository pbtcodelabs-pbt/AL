package com.pbtcodelabs.missionalarm;
import android.content.*; import android.graphics.*; import android.view.*; import java.util.Locale;
/* The whole file as one bar, left to right. Blue: the chosen part, with a handle at each end. Dark line: where it is playing now */
class Cut extends View {
  int total=1, from, to, at, drag=-1; boolean moving; final Paint p=new Paint(1); final RectF r=new RectF(); java.util.function.IntConsumer seek; Runnable changed;
  Cut(Context c){ super(c); }
  static final int LEAST=2000;
  static String time(int ms){ int s=ms/1000; return s>=3600?String.format(Locale.US,"%d:%02d:%02d",s/3600,s/60%60,s%60):String.format(Locale.US,"%d:%02d",s/60,s%60); }
  float d(float v){ return Ui.dp(getContext(),v); }
  float x(int ms){ return d(14)+(getWidth()-d(28))*Math.min(1f,ms/(float)total); }
  int ms(float x){ return (int)(Math.max(0,Math.min(1,(x-d(14))/(getWidth()-d(28))))*total); }
  protected void onMeasure(int w,int h){ setMeasuredDimension(MeasureSpec.getSize(w),(int)d(84)); }
  void bar(Canvas c,float a,float b,float top,float bottom,int color,float round){ p.setColor(color); r.set(a,top,b,bottom); c.drawRoundRect(r,round,round,p); }
  protected void onDraw(Canvas c){
    float top=d(30), bottom=d(74); bar(c,x(0),x(total),top,bottom,0xFFD5E2EE,d(8)); bar(c,x(from),x(to),top,bottom,0x550B5F9E,d(4));
    for(int v:new int[]{from,to}){ bar(c,x(v)-d(5),x(v)+d(5),top-d(4),bottom+d(4),Ui.ACC,d(5)); bar(c,x(v)-d(1),x(v)+d(1),top+d(12),bottom-d(12),-1,d(1)); }
    bar(c,x(at)-d(1.5f),x(at)+d(1.5f),top-d(6),bottom+d(6),Ui.INK,d(1.5f));
    p.setTextSize(d(15)); p.setTypeface(Typeface.DEFAULT_BOLD); p.setColor(Ui.INK); p.setTextAlign(Paint.Align.LEFT); c.drawText(time(at),x(0),d(17),p); p.setTypeface(Typeface.DEFAULT); p.setColor(Ui.DIM); p.setTextAlign(Paint.Align.RIGHT); c.drawText(time(total),x(total),d(17),p);
  }
  /* a handle moves that end; anywhere else moves the playing point */
  public boolean onTouchEvent(MotionEvent e){
    float X=e.getX(); int v=ms(X);
    if(e.getAction()==MotionEvent.ACTION_DOWN){ getParent().requestDisallowInterceptTouchEvent(true); float a=Math.abs(X-x(from)), b=Math.abs(X-x(to)); drag=Math.min(a,b)>d(20)?0:a<b?1:2; moving=true; }
    if(drag==1) from=Math.max(0,Math.min(v,to-LEAST)); else if(drag==2) to=Math.min(total,Math.max(v,from+LEAST)); else at=v;
    if(drag>0) changed.run();
    if(e.getAction()==MotionEvent.ACTION_UP || e.getAction()==MotionEvent.ACTION_CANCEL){ moving=false; seek.accept(drag==1?from:drag==2?Math.max(from,to-2000):v); drag=-1; } invalidate(); return true; }
}
