package com.pbtcodelabs.missionalarm;
import android.content.*; import android.graphics.*; import android.view.*; import android.widget.*;
/* The three edge buttons every PBT app has: share, Other Apps, HELP. Home page only.
   Same size, place and colours as .pbthd-edge in help/widget.js; change them there and here together */
class Rail {
  static final int SHARE=0, APPS=1, HELP=2;
  static void on(FrameLayout f,Runnable share,Runnable apps,Runnable help){
    Context c=f.getContext(); LinearLayout l=new LinearLayout(c); l.setOrientation(1); l.setClipChildren(false); l.setClipToPadding(false);
    Runnable[] r={share,apps,help}; String[] n={"Share","Other Apps","HELP"};
    for(int i=0;i<3;i++){ int k=i; Knob b=new Knob(c,i); b.setContentDescription(n[i]); b.setOnClickListener(v->r[k].run()); LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(Ui.dp(c,48),Ui.dp(c,45)); l.addView(b,p); }
    f.addView(l,new FrameLayout.LayoutParams(-2,-2,Gravity.RIGHT|Gravity.CENTER_VERTICAL));
  }
  /* 36dp circle drawn inside a 48x45dp touch area: 2dp from the edge, 9dp between circles */
  static class Knob extends View {
    final int kind; final Paint p=new Paint(Paint.ANTI_ALIAS_FLAG); Bitmap pic;
    Knob(Context c,int k){ super(c); kind=k; setLayerType(LAYER_TYPE_SOFTWARE,null); setClickable(true); setFocusable(true); if(k==HELP) pic=BitmapFactory.decodeResource(getResources(),R.drawable.help); }
    protected void drawableStateChanged(){ super.drawableStateChanged(); invalidate(); }
    protected void onDraw(Canvas g){
      float d=getResources().getDisplayMetrics().density, r=18*d, x=getWidth()-20*d, y=getHeight()/2f-1.5f*d, down=isPressed()?3*d:0;
      p.setStyle(Paint.Style.FILL); p.setShader(null); p.setColor(kind==HELP?0xFF8A5A12:0xFF9FB0C2); p.setShadowLayer(3*d,0,2*d,0x520F2846); g.drawCircle(x,y+3*d,r,p); p.clearShadowLayer(); y+=down;
      if(kind==HELP){ p.setColor(0xFF0C1A52); g.drawCircle(x,y,r,p); p.setFilterBitmap(true); g.drawBitmap(pic,null,new RectF(x-r,y-r,x+r,y+r),p); return; }
      p.setShader(new RadialGradient(x-r+.34f*2*r,y-r+.24f*2*r,2*r,new int[]{0xFFFFFFFF,0xFFFFFFFF,0xFFEDF2F7,0xFFD3DDE8},new float[]{0,.32f,.66f,1},Shader.TileMode.CLAMP)); g.drawCircle(x,y,r,p); p.setShader(null);
      float u=20*d/24; g.save(); g.translate(x-12*u,y-12*u); g.scale(u,u);
      if(kind==APPS){ int[] q={0xFFEF4444,0xFFFACC15,0xFF22C55E,0xFF3B82F6}; for(int i=0;i<4;i++){ p.setColor(q[i]); float a=i%2*11+2, b=i/2*11+2; g.drawRoundRect(a,b,a+9,b+9,2.5f,2.5f,p); } }
      else { p.setColor(0xFF0F766E); g.drawCircle(18,5,3,p); g.drawCircle(6,12,3,p); g.drawCircle(18,19,3,p); p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(2); g.drawLine(8.6f,10.7f,15.4f,6.7f,p); g.drawLine(8.6f,13.3f,15.4f,17.3f,p); }
      g.restore();
    }
  }
}
