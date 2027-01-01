import subprocess as sp,time,re,json,html,datetime,os
P='com.pbtcodelabs.missionalarm'; os.makedirs('out',exist_ok=True); log=open('out/log.txt','w')
def sh(c,**k): return sp.run(['adb','shell',c],capture_output=True,text=True,**k).stdout
def say(*a): print(*a,flush=True); print(*a,file=log,flush=True)
def shot(n): open(f'out/{n}.png','wb').write(sp.run(['adb','exec-out','screencap','-p'],capture_output=True).stdout)
def nodes():
  for _ in range(4):
    sh('uiautomator dump /sdcard/u.xml'); x=sh('cat /sdcard/u.xml')
    if '<node' in x: break
  r=[]
  for m in re.finditer(r'<node [^>]*?text="([^"]*)"[^>]*?content-desc="([^"]*)"[^>]*?bounds="\[(\d+),(\d+)\]\[(\d+),(\d+)\]"',x): r.append((html.unescape(m[1]),html.unescape(m[2]),*map(int,m.groups()[2:])))
  return r
def tap(t,i=0,wait=1.5):
  f=[n for n in nodes() if t==n[0] or t==n[1]] or [n for n in nodes() if t in n[0] or t in n[1]]
  if len(f)<=i: say('NOT FOUND',t); return False
  n=f[i]; sh(f'input tap {(n[2]+n[4])//2} {(n[3]+n[5])//2}'); time.sleep(wait); return True
def swipe(): sh('input swipe 500 1500 500 500 400'); time.sleep(1.2)
def top(): return (re.findall(r'topResumedActivity=.*?/(\S+)',sh('dumpsys activity activities')) or ['?'])[0]
D=f'/data/user_de/0/{P}/shared_prefs/a.xml'
def prefs(): return sh(f'run-as {P} cat {D}')
def seed(alarms,extra=''):
  sh(f'am force-stop {P}'); x="<?xml version='1.0' encoding='utf-8' standalone='yes' ?>\n<map><string name=\"l\">"+html.escape(json.dumps(alarms,ensure_ascii=False))+'</string><string name="v">'+html.escape('[{"id":71,"name":"اللہ اکبر"}]')+'</string><string name="s">'+html.escape('[{"id":81,"name":"اذان فجر"}]')+'</string>'+extra+'</map>'
  open('a.xml','w').write(x); sp.run(['adb','push','a.xml','/data/local/tmp/a.xml'],capture_output=True); sh(f'chmod 644 /data/local/tmp/a.xml; run-as {P} mkdir -p /data/user_de/0/{P}/shared_prefs; run-as {P} cp /data/local/tmp/a.xml {D}')
def start():
  sh(f'am start -n {P}/.Main'); time.sleep(4)
  if 'isn' in sh('dumpsys window | grep -i mCurrentFocus') or 'Not Responding' in sh('dumpsys window | grep mCurrentFocus'): tap('Wait')
u=sp.run(['adb','install','-r','-g','app/build/outputs/apk/debug/app-debug.apk'],capture_output=True,text=True); say('install',u.stdout,u.stderr[-300:],sh(f'dumpsys package {P} | grep -E "versionCode|versionName"')); sh('settings put system screen_off_timeout 1800000')
sh('locksettings set-disabled true'); sh('settings put global hide_error_dialogs 1'); sh('settings put secure immersive_mode_confirmations confirmed'); time.sleep(25); [sh('input keyevent 4') for _ in range(2)]; start(); shot('01_empty')
for c in [f'appops set {P} SYSTEM_ALERT_WINDOW allow',f'appops set {P} USE_FULL_SCREEN_INTENT allow',f'dumpsys deviceidle whitelist +{P}']: sh(c)
now=datetime.datetime.fromisoformat(sh('date +%Y-%m-%dT%H:%M:%S').strip()); say('device',now)
A=[dict(id=1,h=5,m=15,on=True,times=33,kind='t',say='سبحان اللہ',name='فجر',rise=True,again=True),
 dict(id=2,h=7,m=0,on=True,times=10,kind='v',voice=71,snd=81,rep=1,days=62),
 dict(id=3,h=12,m=45,on=False,times=3,kind='q',rep=0,name='قیلولہ'),
 dict(id=4,h=(now.hour-1)%24,m=0,on=True,times=5,kind='q',rep=2),
 dict(id=5,h=6,m=5,on=True,times=5,kind='q',rep=1,days=1<<((now.isoweekday())%7))]
seed(A); start(); shot('02_home')
p=prefs()
for a in A:
  got=re.search(rf'name="next{a["id"]}" value="(\d+)"',p); t=now.replace(hour=a['h'],minute=a['m'],second=0); mask=a.get('days',127) if a.get('rep')==1 else 127
  while t<=now or not mask>>(t.isoweekday()%7)&1: t+=datetime.timedelta(days=1)
  tz=sh('date +%z').strip(); g=datetime.datetime.utcfromtimestamp(int(got[1])/1000) if got else None
  say('next',a['id'],'want',t if a['on'] else None,'got',g,'tz',tz,'OK' if (g==t if a['on'] else g is None) else 'BAD')
# ہوم کے تین بٹن: شیئر، Other Apps، HELP (انٹرنیٹ چاہیے)
tap('Share',wait=3); say('share top:',top()); shot('50_share'); sh('input keyevent 4'); time.sleep(1)
tap('Other Apps',wait=12); say('apps top:',top(),[n[0] for n in nodes() if n[0]][:14]); shot('51_apps'); sh('input keyevent 4'); time.sleep(2); say('back to:',top())
tap('HELP',wait=25); say('processes:',sh('ps -A -o PID,NAME | grep missionalarm').split()); web=sh(f'pidof {P}:web').strip(); main=sh(f'pidof {P}').strip(); say('help top:',top(),[n[0] for n in nodes() if n[0]][:10]); shot('52_help'); sh('input keyevent 4'); time.sleep(2); say('back 1:',top())
sh(f'run-as {P} kill -9 {web}'); time.sleep(2); say('web killed, main alive:',sh(f'pidof {P}').strip()==main!='',top())
if 'Hub' in top(): sh('input keyevent 4'); time.sleep(1.5); say('back 2:',top())
start(); tap('آوازیں'); say('buttons on other tab:',[n[1] for n in nodes() if n[1] in('Share','Other Apps','HELP')]); tap('الارم')
[(time.sleep(3.2),shot(f'02_card{i}')) for i in range(4)]; tap('تیز',wait=.3); shot('02_cardfast'); tap('آہستہ'); tap('card',wait=6); say('card top:',top()); sh('input keyevent 4'); time.sleep(1); start(); tap('مشن بدلیں'); shot('03_mission'); sh('input keyevent 4'); time.sleep(1); swipe(); shot('03_home2')
tap('اجازتیں'); shot('04_perms'); sh('input keyevent 4'); time.sleep(1)
tap('نیا الارم'); shot('05_form'); tap('خاص دن'); shot('06_form_days'); tap('جمعہ'); swipe(); shot('07_form_mid'); swipe(); shot('08_form_end')
tap('حساب'); shot('09_form_sums'); tap('الارم محفوظ کریں'); time.sleep(1); shot('10_saved'); say('saved',re.findall(r'"name="l">.*?</string>',prefs()) or html.unescape(prefs())[:1500])
time.sleep(3)
for t,n in [('آوازیں','11_voices'),('ٹون','12_tones'),('تصویریں','13_photos')]: tap(t); shot(n)
# ٹون: فون کی آڈیو / ویڈیو + سے، پھر اصل الارم اسی سے بجے
for f in ['Azan Fajr.mp3','Naat Video.mp4','Silent Video.mp4']: sp.run(['adb','push','test/media/'+f,'/sdcard/Download/'+f],capture_output=True)
sh('content call --uri content://media/ --method scan_volume --arg external_primary'); time.sleep(3)
names=lambda: re.findall(r'"name":"([^"]*)"',(re.findall(r'name="s">(.*?)</string>',html.unescape(prefs())) or [''])[0])
def pick(f):
  time.sleep(3); shot('60_picker')
  if not any(f in n[0] for n in nodes()): tap('Show roots',wait=2); tap('Downloads',wait=3)
  shot('61_picker_'+f.split()[0]); tap(f,wait=4)
tap('ٹون'); tap('آڈیو ڈالیں'); pick('Azan Fajr.mp3'); shot('62_tone_mp3'); say('tones after mp3',names())
tap('آڈیو ڈالیں'); pick('Silent Video.mp4'); shot('63_tone_silent'); say('after silent video',names())
stream=lambda: (re.findall(r'STREAM_ALARM:.*?streamVolume:(\d+)',sh('dumpsys audio'),re.S) or ['?'])[0]
say('alarm stream before',stream()); tap('سنیں',2); shot('64_playing'); say('playing',stream(),[n[1] for n in nodes() if n[1]=='روکیں'])
v=[n for n in nodes() if n[1]=='والیوم'][2]; x=v[4]-(v[4]-v[2])*4//10; sh(f'input swipe {v[4]-40} {(v[3]+v[5])//2} {x} {(v[3]+v[5])//2} 900'); time.sleep(.5); shot('65_volume'); tap('روکیں'); say('after stop',stream(),'vol',re.findall(r'name="(vol[^"]*)" value="(\d+)"',prefs()))
tap('اوکے'); shot('66_which'); tap('سب الارم'); say('all alarms snd',re.findall(r'"snd":(-?\d+)',html.unescape(prefs())),'default',re.findall(r'name="snd" value="(-?\d+)"',prefs()))
tap('الارم'); tap('بدلیں'); swipe(); swipe(); tap('ٹون'); shot('67_choose'); tap('آڈیو ڈالیں'); pick('Naat Video.mp4'); shot('68_choose_added'); say('after mp4',names()); tap('اوکے'); shot('69_form_with_tone'); say('form tone',[n[0] for n in nodes() if 'Naat' in n[0]]); tap('الارم محفوظ کریں')
ids=dict(re.findall(r'"id":(\d+),"name":"([^"]*)"',(re.findall(r'name="s">(.*?)</string>',html.unescape(prefs())) or [''])[0])); say('ids',ids,'alarms',re.findall(r'"snd":(\d+)',html.unescape(prefs())))
say('files',sh(f'run-as {P} ls -l /data/user_de/0/{P}/files')); sh("rm -f /sdcard/Download/*.mp3 /sdcard/Download/*.mp4")
for i,n in ids.items():
  if n not in('Azan Fajr','Naat Video'): continue
  seed([dict(id=9,h=(now.hour+3)%24,m=0,on=True,times=3,kind='q',rep=2,snd=int(i),name=n)],'<int name="ringing" value="9" /><int name="vol'+i+'" value="50" />'); start(); a=sh('dumpsys media.player'); say('ring with',n,top(),re.findall(r'(?:duration|position)[^\n]*',a)[:6]); say([x for x in sh('dumpsys audio').splitlines() if 'USAGE_ALARM' in x and 'state:started' in x][:2]); say('open file',sh(f'run-as {P} sh -c "ls -l /proc/$(pidof {P})/fd" | grep snd'))
  sh(f'am force-stop {P}')
seed(A); start(); tap('تصویریں')
tap('تصویر کھینچیں',wait=4); shot('14_shoot'); tap('تصویر لیں',wait=3); shot('15_photo_saved'); tap('حذف'); shot('16_dialog'); tap('نہیں')
tap('آوازیں'); tap('نئی آواز ریکارڈ کریں'); shot('17_newvoice'); sh('input keyevent 4')
# real alarm through the test button of the one-time alarm, screen off
one=[dict(id=9,h=(now.hour+3)%24,m=0,on=True,times=3,kind='q',rep=2,name='فجر',rise=True,again=True)]
seed(one); start(); tap('بدلیں'); shot('19_edit'); tap('آزمائیں'); sh('input keyevent 223'); time.sleep(20); say('after test top:',top()); shot('20_ring_sums')
W,H=map(int,re.findall(r'(\d+)x(\d+)',sh('wm size'))[-1]); mid=int(H*.47)
sh(f'input tap {W//2} {mid}'); time.sleep(1.5); shot('21_quiz')
for k in range(12):
  ns=nodes(); q=[n for n in ns if '= ?' in n[0]]
  if not q: break
  a,o,b=re.match(r'(\d+) ([+-]) (\d+)',q[0][0]).groups(); v=int(a)+int(b) if o=='+' else int(a)-int(b)
  c=[n for n in ns if n[0]==str(v)]
  if not c: say('no answer',q); break
  n=c[0]; sh(f'input tap {(n[2]+n[4])//2} {(n[3]+n[5])//2}'); time.sleep(.5)
  if k==1: shot('22_quiz_sun')
shot('23_done'); time.sleep(4); p=html.unescape(prefs()); say('after quiz top:',top(),'ringing' if 'name="ringing"' in p else 'stopped','still on after test:', bool(re.search(r'"on":\s*true',p)))
# a real ring of a one-time alarm: must switch itself off; and rings while another screen is open
sh('svc wifi disable; settings put global auto_time 0'); 
t=datetime.datetime.fromisoformat(sh('date +%Y-%m-%dT%H:%M:%S').strip())+datetime.timedelta(seconds=75)
seed([dict(id=9,h=t.hour,m=t.minute,on=True,times=33,kind='t',say='سبحان اللہ',rep=2,name='فجر',rise=False)]); start(); sh('input keyevent 3'); time.sleep(85); shot('30_ring_tasbeeh'); p=html.unescape(prefs()); say('real one-time: top',top(),'ringing','name="ringing"' in p,'switched off','"on":false' in p, 'next gone','next9' not in p)
sh(f'input tap {W//2} {mid}'); time.sleep(1.2); shot('31_tasbeeh_on')
# are you awake
seed(one,'<int name="ringing" value="9" /><long name="check" value="%d" />'%(int(sh('date +%s'))*1000+55000)); start(); time.sleep(2); shot('32_check'); sh(f'input tap {W//2} {mid}'); time.sleep(4); say('check answered top:',top(),'ringing' if 'name="ringing"' in prefs() else 'stopped')
# small phone, large text
sh('wm size 720x1280; wm density 320; settings put system font_scale 1.15'); time.sleep(3); seed(A); start(); shot('40_small_home'); tap('نیا الارم'); shot('41_small_form'); tap('خاص دن'); swipe(); shot('42_small_form2'); sh('input keyevent 4'); time.sleep(1); tap('ٹون'); shot('43_small_tones')
seed(one,'<int name="ringing" value="9" />'); start(); time.sleep(1); shot('44_small_ring')
say(sp.run(['adb','logcat','-d','-s','AndroidRuntime:E'],capture_output=True,text=True).stdout[-4000:])
