package com.pbtcodelabs.missionalarm;
import android.app.Activity; import android.graphics.*; import android.hardware.Camera; import android.view.*; import java.util.List;
/* own camera: works on top of the lock screen, so nobody has to unlock the phone to finish the mission */
@SuppressWarnings("deprecation")
class Cam extends TextureView implements TextureView.SurfaceTextureListener {
  static Cam open; Camera cam; float ratio=4f/3; boolean torch; final Runnable fail;
  Cam(Activity a,Runnable fail){ super(a); this.fail=fail; setSurfaceTextureListener(this); }
  protected void onMeasure(int w,int h){ int W=MeasureSpec.getSize(w), H=(int)(W*ratio); if(MeasureSpec.getMode(h)!=MeasureSpec.UNSPECIFIED && H>MeasureSpec.getSize(h)){ H=MeasureSpec.getSize(h); W=(int)(H/ratio); } setMeasuredDimension(W,H); }
  public void onSurfaceTextureAvailable(SurfaceTexture s,int w,int h){
    if(open!=null) open.close();
    try{
      int id=0; Camera.CameraInfo in=new Camera.CameraInfo(); for(int i=0;i<Camera.getNumberOfCameras();i++){ Camera.getCameraInfo(i,in); if(in.facing==Camera.CameraInfo.CAMERA_FACING_BACK){ id=i; break; } }
      Camera.getCameraInfo(id,in); cam=Camera.open(id); open=this; Camera.Parameters p=cam.getParameters();
      Camera.Size best=null; for(Camera.Size z:p.getSupportedPreviewSizes()) if(z.width<=1440 && Math.abs(z.width*3-z.height*4)<=16 && (best==null || z.width>best.width)) best=z;
      if(best!=null) p.setPreviewSize(best.width,best.height); else { Camera.Size z=p.getPreviewSize(); ratio=(float)z.width/z.height; }
      List<String> f=p.getSupportedFocusModes(); if(f!=null && f.contains("continuous-picture")) p.setFocusMode("continuous-picture");
      cam.setParameters(p);
      cam.setDisplayOrientation(in.facing==Camera.CameraInfo.CAMERA_FACING_FRONT?(360-in.orientation)%360:in.orientation); /* both screens are portrait only */
      cam.setPreviewTexture(s); cam.startPreview(); requestLayout();
    }catch(Exception e){ close(); post(fail); }
  }
  void torch(){ if(cam==null) return; try{ Camera.Parameters p=cam.getParameters(); p.setFlashMode(torch?"off":"torch"); cam.setParameters(p); torch=!torch; }catch(Exception e){} }
  /* exactly what the person sees, already upright */
  Bitmap shot(){ return cam==null || !isAvailable()?null:getBitmap((int)(1000/ratio),1000); }
  void close(){ if(cam!=null){ try{ cam.stopPreview(); }catch(Exception e){} cam.release(); cam=null; } if(open==this) open=null; }
  static void closeAny(){ if(open!=null) open.close(); }
  public void onSurfaceTextureSizeChanged(SurfaceTexture s,int w,int h){}
  public boolean onSurfaceTextureDestroyed(SurfaceTexture s){ close(); return true; }
  public void onSurfaceTextureUpdated(SurfaceTexture s){}
}
