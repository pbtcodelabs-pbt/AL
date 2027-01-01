# گاہک والی (پکی چابی) APK: لگے، کھلے، نیا الارم محفوظ ہو، کریش نہ ہو
import subprocess as sp,time,re,os,html
P='com.pbtcodelabs.missionalarm'; os.makedirs('out',exist_ok=True); log=open('out/log.txt','w')
def sh(c): return sp.run(['adb','shell',c],capture_output=True,text=True).stdout
def say(*a): print(*a,flush=True); print(*a,file=log,flush=True)
def shot(n): open(f'out/{n}.png','wb').write(sp.run(['adb','exec-out','screencap','-p'],capture_output=True).stdout)
def tap(t):
  sh('uiautomator dump /sdcard/u.xml'); x=html.unescape(sh('cat /sdcard/u.xml'))
  m=re.search(r'<node [^>]*?(?:text|content-desc)="[^"]*'+t+r'[^"]*"[^>]*?bounds="\[(\d+),(\d+)\]\[(\d+),(\d+)\]"',x)
  if not m: say('NOT FOUND',t); return
  a,b,c,d=map(int,m.groups()); sh(f'input tap {(a+c)//2} {(b+d)//2}'); time.sleep(2)
r=sp.run(['adb','install','-g','public.apk'],capture_output=True,text=True); say('install',r.stdout,r.stderr[-300:])
say(sh(f'dumpsys package {P} | grep -E "versionCode|versionName"'),'debuggable' if 'DEBUGGABLE' in sh(f'dumpsys package {P} | grep -i flags') else 'not debuggable')
sh('settings put global hide_error_dialogs 1'); time.sleep(20); sh(f'am start -n {P}/.Main'); time.sleep(5); shot('1_open')
tap('نیا الارم'); shot('2_form'); tap('الارم محفوظ کریں'); shot('3_saved')
tap('HELP'); time.sleep(40); shot('4_help'); sh('input keyevent 4'); time.sleep(3); tap('Other Apps'); time.sleep(10); shot('5_apps')
say('alarm set:','missionalarm' in sh('dumpsys alarm'),'| crash:',sp.run(['adb','logcat','-d','-s','AndroidRuntime:E'],capture_output=True,text=True).stdout[-1500:])
