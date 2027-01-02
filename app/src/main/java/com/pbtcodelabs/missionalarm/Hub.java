package com.pbtcodelabs.missionalarm;
import android.app.*; import android.content.*; import android.net.Uri; import android.os.*; import android.view.*; import android.webkit.*; import android.widget.*; import java.util.*;
/* Other Apps and HELP: the same pages every PBT app shows (help/widget.js), opened over the home page. Needs internet; nothing else in the app does */
public class Hub extends Activity {
  static final String SITE="pbtcodelabs-pbt.github.io"; WebView web; ValueCallback<Uri[]> pick; boolean up;
  static void open(Activity a,String what,String ver){ a.startActivity(new Intent(a,Hub.class).putExtra("do",what).putExtra("v",ver)); }
  void bye(String s){ if(isFinishing()) return; if(s!=null) Toast.makeText(this,s,Toast.LENGTH_LONG).show(); finish(); }
  /* our own APK in the list: no browser, no file to search for; the app updates itself (Upd, which lives in the main process) */
  void out(Uri u){ if(u.toString().startsWith(Upd.APK)){ startActivity(new Intent(this,Main.class).putExtra("update",true).addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP|Intent.FLAG_ACTIVITY_SINGLE_TOP)); finish(); return; } try{ startActivity(new Intent(Intent.ACTION_VIEW,u)); }catch(Exception e){ Toast.makeText(this,"یہ لنک اس فون پر نہیں کھل سکا",Toast.LENGTH_LONG).show(); } }
  static boolean ours(Uri u){ return "https".equals(u.getScheme()) && SITE.equals(u.getHost()); }
  public class App {
    @JavascriptInterface public void share(String s){ runOnUiThread(()->send(Hub.this,s)); }
    @JavascriptInterface public void ready(){ runOnUiThread(()->{ up=true; findViewById(1).setVisibility(View.GONE); }); }
    @JavascriptInterface public void close(){ runOnUiThread(()->bye(null)); }
  }
  static void send(Activity a,String s){ a.startActivity(Intent.createChooser(new Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT,s),null)); }
  public void onCreate(Bundle b){ super.onCreate(b); FrameLayout f=new FrameLayout(this); f.setFitsSystemWindows(true);
    try{ web=new WebView(this); }catch(Exception e){ bye("فون کا Android System WebView اپڈیٹ کریں"); return; }
    web.setBackgroundColor(0); WebSettings s=web.getSettings(); s.setJavaScriptEnabled(true); s.setDomStorageEnabled(true); s.setAllowFileAccess(false); s.setMediaPlaybackRequiresUserGesture(false); s.setTextZoom(100); web.addJavascriptInterface(new App(),"ALApp");
    web.setDownloadListener((u,a,c,m,n)->{ if(u.startsWith("https:")) out(Uri.parse(u)); });
    web.setWebViewClient(new WebViewClient(){
      public boolean shouldOverrideUrlLoading(WebView v,WebResourceRequest r){ Uri u=r.getUrl(); String h=String.valueOf(u.getScheme()); if(h.startsWith("http") && (ours(u) && String.valueOf(u.getPath()).startsWith("/help/") || !r.isForMainFrame())) return false; if(h.equals("about") || h.equals("blob")) return false; if(!h.equals("intent") && !h.equals("javascript") && !h.equals("file")) out(u); return true; }
      public void onReceivedError(WebView v,WebResourceRequest r,WebResourceError e){ if(r.isForMainFrame()) bye("انٹرنیٹ آن کر کے دوبارہ دبائیں"); }
      public void onReceivedHttpError(WebView v,WebResourceRequest r,WebResourceResponse e){ if(r.isForMainFrame()) bye("یہ صفحہ ابھی نہیں کھل سکا، کچھ دیر بعد دبائیں"); }
      public boolean onRenderProcessGone(WebView v,RenderProcessGoneDetail x){ web=null; v.destroy(); bye(null); return true; } });
    web.setWebChromeClient(new WebChromeClient(){
      public boolean onShowFileChooser(WebView v,ValueCallback<Uri[]> c,FileChooserParams p){ if(pick!=null) pick.onReceiveValue(null); pick=c; try{ startActivityForResult(p.createIntent(),5); return true; }catch(Exception e){ pick=null; return false; } }
      public void onPermissionRequest(PermissionRequest q){ List<String> ok=new ArrayList<>(); if(ours(q.getOrigin())) for(String r:q.getResources()) if(r.equals(PermissionRequest.RESOURCE_AUDIO_CAPTURE) && checkSelfPermission(Main.NEED[0])==0 || r.equals(PermissionRequest.RESOURCE_VIDEO_CAPTURE) && checkSelfPermission(Main.NEED[1])==0) ok.add(r); if(ok.isEmpty()) q.deny(); else q.grant(ok.toArray(new String[0])); } });
    f.addView(web,new FrameLayout.LayoutParams(-1,-1)); ProgressBar w=new ProgressBar(this); w.setId(1); f.addView(w,new FrameLayout.LayoutParams(-2,-2,Gravity.CENTER)); setContentView(f);
    web.loadUrl("https://"+SITE+"/help/al.html?do="+getIntent().getStringExtra("do")+"&v="+Uri.encode(getIntent().getStringExtra("v")));
    new Handler(Looper.getMainLooper()).postDelayed(()->{ if(!up) bye("انٹرنیٹ سست ہے، دوبارہ دبائیں"); },25000); }
  protected void onActivityResult(int q,int r,Intent i){ if(q==5 && pick!=null){ pick.onReceiveValue(WebChromeClient.FileChooserParams.parseResult(r,i)); pick=null; } }
  protected void onResume(){ super.onResume(); if(Store.ringing(this)!=0) finish(); else if(web!=null) web.onResume(); }
  protected void onPause(){ super.onPause(); if(web!=null) web.onPause(); }
  protected void onDestroy(){ super.onDestroy(); if(web!=null) web.destroy(); }
  public void onBackPressed(){ if(web!=null && web.canGoBack()) web.goBack(); else finish(); }
}
