package com.pbtcodelabs.missionalarm;
import android.animation.ValueAnimator; import android.content.Context; import android.graphics.*; import android.view.View;
/* big round dial: progress ring, number in the middle, glow that follows the voice */
class Dial extends View {
  float at, level; String big="", small=""; int color=Ui.DAWN; ValueAnimator an; final Paint p=new Paint(Paint.ANTI_ALIAS_FLAG); final RectF r=new RectF();
  Dial(Context c){ super(c); }
  protected void onMeasure(int w,int h){ int s=Ui.dp(getContext(),270); if(MeasureSpec.getMode(w)!=MeasureSpec.UNSPECIFIED) s=Math.min(s,MeasureSpec.getSize(w)); if(MeasureSpec.getMode(h)!=MeasureSpec.UNSPECIFIED) s=Math.min(s,MeasureSpec.getSize(h)); setMeasuredDimension(s,s); }
  void set(float to,String big,String small){ this.big=big; this.small=small; setContentDescription(big+" "+small); if(an!=null) an.cancel(); an=ValueAnimator.ofFloat(at,to); an.setDuration(450); an.addUpdateListener(a->{ at=(Float)a.getAnimatedValue(); invalidate(); }); an.start(); invalidate(); }
  void level(float v){ level+=(v-level)*(v>level?.6f:.2f); invalidate(); }
  void color(int c){ color=c; invalidate(); }
  protected void onDraw(Canvas c){
    float m=getWidth()/2f, line=m*.075f, rad=m*.78f;
    p.setStyle(Paint.Style.FILL); p.setShader(new RadialGradient(m,m,m,new int[]{color,color&0xFFFFFF|0x66000000,color&0xFFFFFF},new float[]{0,rad/m,1},Shader.TileMode.CLAMP)); p.setAlpha(255); c.drawCircle(m,m,rad+(m-rad)*(.45f+.55f*Math.min(1,level)),p); p.setShader(null);
    p.setColor(0xFF161D44); c.drawCircle(m,m,rad,p);
    p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(line); p.setColor(Ui.LINE); c.drawCircle(m,m,rad,p);
    p.setColor(color); p.setStrokeCap(Paint.Cap.ROUND); r.set(m-rad,m-rad,m+rad,m+rad); if(at>.002f) c.drawArc(r,-90,360*at,false,p);
    p.setStyle(Paint.Style.FILL); p.setTextAlign(Paint.Align.CENTER);
    p.setTypeface(Typeface.create("sans-serif-light",0)); p.setColor(Ui.CREAM); fit(big,m*.62f,rad*1.45f); c.drawText(big,m,m+p.getTextSize()*(small.isEmpty()?.35f:.22f),p);
    p.setTypeface(Ui.font(getContext())); p.setColor(Ui.DIM); fit(small,m*.18f,rad*1.35f); c.drawText(small,m,m+rad*.55f,p);
  }
  void fit(String s,float size,float max){ p.setTextSize(size); float w=p.measureText(s); if(w>max) p.setTextSize(size*max/w); }
}
