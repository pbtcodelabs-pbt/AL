# گاہک والی (پکی چابی) APK: لگے، کھلے، نیا الارم محفوظ ہو، کریش نہ ہو
import subprocess as sp,time,re,os,html
P='com.pbtcodelabs.missionalarm'; os.makedirs('out',exist_ok=True); log=open('out/log.txt','w')
def sh(c): return sp.run(['adb','shell',c],capture_output=True,text=True).stdout
def say(*a): print(*a,flush=True); print(*a,file=log,flush=True)
def shot(n): open(f'out/{n}.png','wb').write(sp.run(['adb','exec-out','screencap','-p'],capture_output=True).stdout)
def ui():   # نقلی فون کے لانچر کا «isn't responding» ڈبہ سامنے ہو تو ہٹا کر دوبارہ
  for _ in range(4):
    sh('uiautomator dump /sdcard/u.xml'); x=html.unescape(sh('cat /sdcard/u.xml'))
    m=re.search(r'<node [^>]*?text="Wait"[^>]*?bounds="\[(\d+),(\d+)\]\[(\d+),(\d+)\]"',x)
    if not m: return x
    say('system dialog closed:',re.findall(r'text="([^"]*responding)"',x)); a,b,c,d=map(int,m.groups()); sh(f'input tap {(a+c)//2} {(b+d)//2}'); time.sleep(3)
  return x
def tap(t,exact=False):
  x=ui()
  m=re.search(r'<node [^>]*?(?:text|content-desc)="'+(t if exact else '[^"]*'+t+'[^"]*')+r'"[^>]*?bounds="\[(\d+),(\d+)\]\[(\d+),(\d+)\]"',x)
  if not m: say('NOT FOUND',t); return
  a,b,c,d=map(int,m.groups()); sh(f'input tap {(a+c)//2} {(b+d)//2}'); time.sleep(2)
r=sp.run(['adb','install','-g','public.apk'],capture_output=True,text=True); say('install',r.stdout,r.stderr[-300:])
say(sh(f'dumpsys package {P} | grep -E "versionCode|versionName"'),'debuggable' if 'DEBUGGABLE' in sh(f'dumpsys package {P} | grep -i flags') else 'not debuggable')
sh('settings put global hide_error_dialogs 1'); time.sleep(20); sh(f'am start -n {P}/.Main'); time.sleep(5); shot('1_open')
tap('نیا الارم'); shot('2_form'); tap('الارم محفوظ کریں'); shot('3_saved')
say('alarm set in old:','missionalarm' in sh('dumpsys alarm'))
if os.path.exists('newer.apk'):   # پرانی کے اوپر نئی: لگے، اور محفوظ الارم باقی رہے
  r=sp.run(['adb','install','-r','newer.apk'],capture_output=True,text=True); say('OVER install',r.stdout,r.stderr[-300:])
  say(sh(f'dumpsys package {P} | grep -E "versionCode|versionName"')); time.sleep(4); say('alarm kept before open:','missionalarm' in sh('dumpsys alarm'))
  sh(f'am start -n {P}/.Main'); time.sleep(5); ui(); shot('3_after_update'); say('alarm card kept:','بدلیں' in ui())
if os.path.exists('self'):   # گاہک کی طرح: پرانی ایپ خود نیا ورژن ڈھونڈے، اتارے، لگائے
  V=lambda: re.findall(r'versionName=(\S+)',sh(f'dumpsys package {P}'))[:1]; say('before self update',V()); sh(f'am force-stop {P}'); sh(f'am start -n {P}/.Main'); time.sleep(12); shot('3_offer'); say('alarms after reopening:',[x.strip()[:150] for x in sh('dumpsys alarm').split('\n') if 'missionalarm' in x][:6])
  if 'اپڈیٹ کریں' in ui(): tap('اپڈیٹ کریں')
  time.sleep(20); shot('3_ask')
  for t in ('Settings','Allow from this source','Update'):
    if f'text="{t}"' in ui(): tap(t,True); time.sleep(2); shot('3_'+t.split()[0])
  time.sleep(15); ui(); shot('3_after_update'); say('after self update',V(),'alarm card kept:','بدلیں' in ui(),'alarm set:','missionalarm' in sh('dumpsys alarm'))
if os.path.exists('stop'):   # زبردستی بند (صفائی والی ایپ کی طرح)، پھر کھولنے پر الارم واپس لگ جائے
  al=lambda: 'missionalarm' in sh('dumpsys alarm')
  for w in (0,1,3,8):
    sh(f'am force-stop {P}'); time.sleep(w); b=al(); sh(f'am start -n {P}/.Main'); time.sleep(6); say('closed, wait',w,'alarm while closed',b,'after opening',al()); sh('input keyevent 3'); time.sleep(2); sh(f'am start -n {P}/.Main'); time.sleep(4); say('   home and back:',al())
  raise SystemExit
def top(): return (re.findall(r'topResumedActivity=.*?/(\S+)',sh('dumpsys activity activities')) or ['?'])[0]
def pid(): return sh(f'pidof {P}').strip()
sp.run(['adb','logcat','-c'])
for n in ('HELP','Other Apps'):
  sh(f'am start -n {P}/.Main'); time.sleep(3); say(n,'before',top(),pid()); tap(n)
  for w in (6,14,20): time.sleep(w); say(n,'+',w,top(),pid()); shot(f'{"4_help" if n=="HELP" else "5_apps"}_{w}')
  sh('input keyevent 4'); time.sleep(3); say(n,'back ->',top(),pid())
say('alarm set:','missionalarm' in sh('dumpsys alarm'))
L=sp.run(['adb','logcat','-d'],capture_output=True,text=True,errors='replace').stdout.split('\n')
say('\n'.join([x[:260] for x in L if re.search(r'missionalarm.*(died|kill|crash|force|finish)|Killing|Force stopping|FATAL|F DEBUG|AndroidRuntime.*(Exception|Error|at )|chromium.*(ERROR|CONSOLE)|WebViewUpdate|RenderProcessGone',x)][-90:]))
