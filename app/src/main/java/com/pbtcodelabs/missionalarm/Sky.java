package com.pbtcodelabs.missionalarm;
import android.graphics.*; import android.graphics.drawable.Drawable;
/* the background: a night sky over hills. "sun" 0..1 brings the dawn; on the ringing screen it rises with the mission */
class Sky extends Drawable {
  float sun; final float unit; final Paint p=new Paint(Paint.ANTI_ALIAS_FLAG); Shader air, glow; float made=-1;
  Sky(float density,float sun){ unit=density; this.sun=sun; }
  void sun(float s){ sun=s; invalidateSelf(); }
  static int mix(int a,int b,float t){ t=Math.max(0,Math.min(1,t)); return Color.rgb((int)(Color.red(a)+(Color.red(b)-Color.red(a))*t),(int)(Color.green(a)+(Color.green(b)-Color.green(a))*t),(int)(Color.blue(a)+(Color.blue(b)-Color.blue(a))*t)); }
  protected void onBoundsChange(Rect b){ made=-1; }
  public void draw(Canvas c){
    Rect b=getBounds(); float W=b.width(), H=b.height(), s=sun; if(W<=0 || H<=0) return; c.save(); c.translate(b.left,b.top); float sy=H*(1.0f-.17f*s);
    if(made!=s){ made=s;
      air=new LinearGradient(0,0,0,H,new int[]{mix(0xFF0A0F2A,0xFF1C2A62,s),mix(0xFF161C48,0xFF454086,s),mix(0xFF33285F,0xFF8A5583,s),mix(0xFF5C3A66,0xFFE08D6E,s)},new float[]{0,.45f,.75f,1},Shader.TileMode.CLAMP);
      int g=Math.min(255,(int)(70+150*s)); glow=new RadialGradient(W/2,sy,W*(.75f+.3f*s),new int[]{Color.argb(g,255,196,120),Color.argb(g/3,255,150,110),0},new float[]{0,.45f,1},Shader.TileMode.CLAMP); }
    p.setStyle(Paint.Style.FILL); p.setShader(air); p.setAlpha(255); c.drawRect(0,0,W,H,p);
    p.setShader(null); java.util.Random r=new java.util.Random(7);
    for(int i=0;i<70;i++){ float x=r.nextFloat()*W, y=r.nextFloat(), z=r.nextFloat(); p.setColor(0xFFFFF7E8); p.setAlpha((int)((60+150*z)*(1-y)*(1-.75f*s))); c.drawCircle(x,y*H*.7f,unit*(.5f+z*z*1.1f),p); }
    p.setAlpha(255); p.setShader(glow); c.drawRect(0,0,W,H,p); p.setShader(null);
    if(s>.3f){ p.setColor(0xFFFFE3AE); p.setAlpha((int)(255*Math.min(1,(s-.3f)*2))); c.drawCircle(W/2,sy,W*.11f,p); }
    hill(c,W,H,.885f,.035f,.6f,mix(0xFF231F52,0xFF5A3F70,s)); hill(c,W,H,.93f,.028f,2.4f,mix(0xFF131539,0xFF2C2550,s)); c.restore();
  }
  void hill(Canvas c,float W,float H,float y,float up,float at,int color){ Path q=new Path(); q.moveTo(0,H); for(int i=0;i<=40;i++){ double t=i/40.0; q.lineTo((float)(W*t),(float)(H*(y-up*(.6*Math.sin(at+t*5)+.4*Math.sin(at*2+t*9))))); } q.lineTo(W,H); q.close(); p.setColor(color); p.setAlpha(255); c.drawPath(q,p); }
  public void setAlpha(int a){} public void setColorFilter(ColorFilter f){} public int getOpacity(){ return PixelFormat.OPAQUE; }
}
