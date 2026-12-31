package com.pbtcodelabs.missionalarm;
import android.media.*; import java.util.*;
class Voice {
  interface Sink { void frame(boolean on, double[] v); }
  volatile boolean run=true; volatile float level; Thread th;
  private final java.io.ByteArrayOutputStream pcm=new java.io.ByteArrayOutputStream();
  byte[] audio(){ return pcm.toByteArray(); }
  /* 16kHz mic, one frame every 10 ms */
  Voice(Sink sink){
    int min=AudioRecord.getMinBufferSize(16000,16,2);
    AudioRecord r=new AudioRecord(MediaRecorder.AudioSource.VOICE_RECOGNITION,16000,16,2,Math.max(min,6400));
    if(r.getState()!=1){ r.release(); throw new IllegalStateException("mic"); }
    try{ r.startRecording(); if(r.getRecordingState()!=3) throw new IllegalStateException("mic busy"); }catch(RuntimeException e){ r.release(); throw e; }
    th=new Thread(()->{ short[] hop=new short[160]; double[] x=new double[400]; Gate gate=new Gate();
      while(run){ int n=0; while(n<160 && run){ int k=r.read(hop,n,160-n); if(k<=0){ run=false; break; } n+=k; }
        if(pcm.size()<32000*12) for(int i=0;i<160;i++){ pcm.write(hop[i]&255); pcm.write((hop[i]>>8)&255); }
        System.arraycopy(x,160,x,0,240); for(int i=0;i<160;i++) x[240+i]=hop[i]/32768.0;
        double e=0; for(double v:x) e+=v*v; e=Math.sqrt(e/400); 
        level=(float)Math.min(1,Math.sqrt(e*4)); boolean on=gate.on(e); if(run) sink.frame(on,on?mfcc(x):null); }
      try{ r.stop(); }catch(Exception e){} r.release(); }); th.start();
  }
  void stop(){ run=false; }
  /* speech or silence? the noise estimate may only creep up slowly, otherwise long recitation without a pause is taken for noise */
  static class Gate { static double MIN=.005, GROW=1.0004, CAP=.006, K=2.5; double floor=.002; boolean on(double e){ floor=e<floor?Math.max(1e-5,e):Math.min(CAP,floor*GROW+1e-7); return e>Math.max(MIN,floor*K); } }
  static double mel(double f){ return 2595*Math.log10(1+f/700); }
  static double[] mfcc(double[] x){
    double[] re=new double[512], im=new double[512];
    for(int i=0;i<400;i++) re[i]=(x[i]-.97*(i>0?x[i-1]:0))*(.54-.46*Math.cos(2*Math.PI*i/399));
    for(int i=1,j=0;i<512;i++){ int b=256; for(;(j&b)!=0;b>>=1) j^=b; j^=b; if(i<j){ double t=re[i]; re[i]=re[j]; re[j]=t; } }
    for(int n=2;n<=512;n<<=1) for(int i=0;i<512;i+=n) for(int k=0;k<n/2;k++){ double a=-2*Math.PI*k/n, c=Math.cos(a), s=Math.sin(a); int u=i+k, v=u+n/2; double tr=re[v]*c-im[v]*s, ti=re[v]*s+im[v]*c; re[v]=re[u]-tr; im[v]=im[u]-ti; re[u]+=tr; im[u]+=ti; }
    int[] p=new int[28]; for(int i=0;i<28;i++){ double m=mel(100)+(mel(7600)-mel(100))*i/27; p[i]=(int)(513*700*(Math.pow(10,m/2595)-1)/16000); }
    double[] e=new double[26];
    for(int m=1;m<=26;m++){ double s=0; for(int k=p[m-1];k<p[m+1];k++){ double w=k<p[m]?(double)(k-p[m-1])/Math.max(1,p[m]-p[m-1]):(double)(p[m+1]-k)/Math.max(1,p[m+1]-p[m]); s+=w*(re[k]*re[k]+im[k]*im[k]); } e[m-1]=Math.log(s+1e-6); }
    double[] o=new double[12]; for(int c=1;c<=12;c++) for(int m=0;m<26;m++) o[c-1]+=e[m]*Math.cos(Math.PI*c*(m+.5)/26);
    return o;
  }
  static double[] avg(double[][] f){ double[] a=new double[12]; for(double[] v:f) for(int i=0;i<12;i++) a[i]+=v[i]/f.length; return a; }
  static double[][] norm(double[][] f){ double[] a=avg(f); double[][] o=new double[f.length][12]; for(int j=0;j<f.length;j++) for(int i=0;i<12;i++) o[j][i]=f[j][i]-a[i]; return o; }
  static double gap(double[] a,double[] b){ double s=0; for(int i=0;i<12;i++) s+=(a[i]-b[i])*(a[i]-b[i]); return Math.sqrt(s); }
  static double dtw(double[][] A,double[][] B){ double[][] a=norm(A), b=norm(B); double[] p=new double[a.length];
    for(int j=0;j<b.length;j++){ double[] c=new double[a.length]; for(int i=0;i<a.length;i++){ double m=(i==0&&j==0)?0:1e9; if(i>0) m=Math.min(m,c[i-1]); if(j>0) m=Math.min(m,p[i]); if(i>0&&j>0) m=Math.min(m,p[i-1]); c[i]=gap(a[i],b[j])+m; } p=c; }
    return p[a.length-1]/a.length; }
  /* is the third take much further from the first two than they are from each other? */
  static boolean odd(double[][] a,double[][] b,double[][] c){ return Math.min(dtw(a,c),dtw(b,c))>1.8*Math.max(FLOOR*.6,dtw(a,b)); }
  static double FLOOR=11, SPREAD=1.5, SHORT=.5, LONG=1.9; /* tolerance for a sleepy voice; higher counts more easily */
  /* counts repeats even without pauses */
  static class Spot {
    double[][][] T=new double[3][][]; double[][] D=new double[3][]; int[][] S=new int[3][]; double[] sum=new double[12]; double thr,best; int n=60,t,end,count; boolean has;
    Spot(double[][][] tp){ for(int k=0;k<3;k++){ T[k]=norm(tp[k]); D[k]=new double[tp[k].length]; Arrays.fill(D[k],1e9); S[k]=new int[tp[k].length]; double[] a=avg(tp[k]); for(int i=0;i<12;i++) sum[i]+=a[i]*20; }
      thr=Math.max(FLOOR,SPREAD*Math.max(dtw(tp[0],tp[1]),Math.max(dtw(tp[0],tp[2]),dtw(tp[1],tp[2])))); }
    void flush(){ if(!has) return; for(int k=0;k<3;k++) for(int i=0;i<D[k].length;i++) if(S[k][i]<=end) D[k][i]=1e9; has=false; count++; }
    void push(double[] v){ t++; n++; double[] x=new double[12]; for(int i=0;i<12;i++){ sum[i]+=v[i]; x[i]=v[i]-sum[i]/n; }
      for(int k=0;k<3;k++){ double[] d=D[k]; int[] s=S[k]; double pd=0; int ps=t, M=d.length;
        for(int i=0;i<M;i++){ double od=d[i]; int os=s[i]; double m=pd; int st=ps; if(i>0&&d[i-1]<m){ m=d[i-1]; st=s[i-1]; } if(od<m){ m=od; st=os; } d[i]=gap(T[k][i],x)+m; s[i]=st; pd=od; ps=os; }
        double sc=d[M-1]/M; int len=t-s[M-1]+1;
        if(sc<=thr && len>M*SHORT && len<M*LONG && (!has || (sc<best && s[M-1]<=end))){ has=true; best=sc; end=t; } }
      if(has && t-end>=12) flush(); }
  }
}
