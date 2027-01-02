# اپڈیٹ: ایپ خود نیا ورژن لائے، پٹی، پراگریس، لگے، دوبارہ کھلے، الارم محفوظ رہیں
import http.server,threading,hashlib,json
U='/tmp/upd/'; B=open(U+'MissionAlarm.apk','rb').read(); BAD=[False]
info=dict(v='AL#999',code=1005,size=len(B),sha256=hashlib.sha256(B).hexdigest(),news=open(U+'news.txt',encoding='utf-8').read())
class Hd(http.server.BaseHTTPRequestHandler):
  def log_message(s,*a): pass
  def do_GET(s):
    b=json.dumps(info).encode() if '.json' in s.path else B[:-9]+b'x'*9 if BAD[0] else B; s.send_response(200); s.send_header('Content-Length',str(len(b))); s.end_headers()
    try:
      for i in range(0,len(b),len(b)//40+1): s.wfile.write(b[i:i+len(b)//40+1]); time.sleep(.6 if len(b)>99999 and not BAD[0] else 0)
    except OSError: pass
threading.Thread(target=http.server.ThreadingHTTPServer(('127.0.0.1',8099),Hd).serve_forever,daemon=True).start(); sp.run(['adb','reverse','tcp:8099','tcp:8099'])
words=lambda: [n[0] for n in nodes() if n[0]]
ver=lambda: re.findall(r'versionName=(\S+)',sh(f'dumpsys package {P}'))[:1]
S='<string name="updurl">http://localhost:8099</string>'
seed(A); start(); shot('70_after_old_update'); say('old user sees news:',words()[:9]); tap('ٹھیک ہے'); shot('70_closed'); tap('ورژن'); shot('70_version_tapped'); say('tapped:',words()[:8])
NEW=dict(info); info['code']=1; seed(A,S+'<string name="seen">%s</string>'%ver()[0]); start(); sh('svc wifi disable; svc data disable'); time.sleep(3); sp.run(['adb','reverse','--remove-all']); tap('اپڈیٹ دیکھیں',wait=2); shot('70_offline'); say('offline answer seen, strip:',[w for w in words() if 'ورژن' in w]); sh('svc wifi enable; svc data enable'); time.sleep(8); sp.run(['adb','reverse','tcp:8099','tcp:8099']); tap('اپڈیٹ دیکھیں',wait=3); shot('70_refresh_none'); say('refresh, nothing new:',words()[:8]); info.update(NEW); tap('اپڈیٹ دیکھیں',wait=3); shot('70_refresh_found'); say('refresh, found:',words()[:8]); BAD[0]=True; seed(A,S+'<string name="seen">%s</string>'%ver()[0]); start(); time.sleep(5); say('broken file refused:',[w for w in words() if 'اپڈیٹ' in w],sh(f'run-as {P} ls cache').split()); shot('71_broken')
BAD[0]=False; seed(A,S+'<string name="seen">%s</string>'%ver()[0]); start(); 
if any('MB' in w for w in words()): say('metered: offered'); shot('71_offer'); tap('اپڈیٹ کریں',wait=2)
shot('72_loading'); say('loading:',words()[:10]); time.sleep(28); shot('73_ready'); say('ready:',words()[:10]); w0=ver()
if 'MB' not in str(words()) and ver()==w0 and top()=='.Main': tap('اپڈیٹ کریں',wait=4)
shot('74_installing'); say('asks:',top(),words()[:8])
for t in ['Settings','Allow from this source','Update','Install']:
  if any(n[0]==t for n in nodes()):
    tap(t,wait=3); shot('74_'+t.split()[0]); say(t,top())
time.sleep(12); say('version now',ver(),'top',top()); shot('75_after'); say('after:',words()[:10])
if top()!='.Main': sh(f'am start -n {P}/.Main'); time.sleep(4); shot('75_opened'); say('opened by hand:',words()[:10])
p=prefs(); say('alarms kept:',html.unescape(p).count('"rep"'),'next kept:',len(re.findall(r'name="next',p)),'scheduled:','missionalarm' in sh('dumpsys alarm')); tap('ٹھیک ہے'); shot('76_closed'); say('news closed:',re.findall(r'name="seen">([^<]*)',prefs()))
# Other Apps کی فہرست میں خود مشن الارم: ایپ کے اندر ہی اپڈیٹ کی تلاش (انٹرنیٹ اور لائیو صفحہ)
seed(A,'<string name="seen">%s</string>'%ver()[0]); start(); tap('Other Apps',wait=14); shot('77_list'); w=words(); say('list has itself:',[x for x in w if 'Mission' in x]); n=[x for x in nodes() if 'Mission Alarm' in x[0]+x[1]]; x=n[0] if n else None
sh(f'input tap {(x[2]+x[4])//2} {(x[3]+x[5])//2}' if x else 'input tap 200 300'); time.sleep(7); shot('78_from_list'); say('from list:',top(),words()[:6])
