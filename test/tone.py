# ٹون: فون کی آڈیو / ویڈیو + سے، پھر اصل الارم اسی سے بجے
for f in ['Azan Fajr.mp3','Naat Video.mp4','Silent Video.mp4']: sp.run(['adb','push','test/media/'+f,'/sdcard/Download/'+f],capture_output=True)
sh('content call --uri content://media/ --method scan_volume --arg external_primary'); time.sleep(3)
names=lambda: re.findall(r'"name":"([^"]*)"',(re.findall(r'name="s">(.*?)</string>',html.unescape(prefs())) or [''])[0])
def pick(f):
  time.sleep(3); shot('60_picker')
  if not any(f in n[0] for n in nodes()): tap('Show roots',wait=2); tap('Downloads',wait=3)
  shot('61_picker_'+f.split()[0]); tap(f,wait=4)
tap('ٹون'); shot('61_list'); z=[n for n in nodes() if n[1]=='ریکارڈ'][0]; tap('اپنی آواز ریکارڈ',wait=5); shot('61_recording'); sh(f'input tap {(z[2]+z[4])//2} {(z[3]+z[5])//2}'); time.sleep(2); shot('61_recorded'); say('recorded',names()); tap('محفوظ') or sh('input keyevent 4'); shot('61_after_name'); i=len([n for n in nodes() if n[1]=='سنیں'])-1; tap('سنیں',i); say('own voice plays',len([x for x in sh('dumpsys audio').splitlines() if 'USAGE_ALARM' in x and 'state:started' in x])); tap('روکیں'); tap('آڈیو ڈالیں'); pick('Azan Fajr.mp3'); shot('62_cut_mp3'); tap('محفوظ کریں'); shot('62_tone_mp3'); say('tones after mp3',names())
tap('آڈیو ڈالیں'); pick('Silent Video.mp4'); shot('63_tone_silent'); say('after silent video',names())
stream=lambda: (re.findall(r'STREAM_ALARM:.*?streamVolume:(\d+)',sh('dumpsys audio'),re.S) or ['?'])[0]
sh('cmd media_session volume --stream 4 --set 3'); say('alarm stream before',stream()); tap('سنیں',len([n for n in nodes() if n[1]=='سنیں'])-1); shot('64_playing')
live=lambda: len([x for x in sh('dumpsys audio').splitlines() if 'USAGE_ALARM' in x and 'state:started' in x]); say('playing',stream(),live(),[n[1] for n in nodes() if n[1]=='روکیں'])
v=[n for n in nodes() if n[1]=='والیوم'][-1]; m=(v[3]+v[5])//2; sp.Popen(['adb','shell',f'input swipe {v[2]+30} {m} {v[4]-60} {m} 4000']); time.sleep(3); shot('65_dragging'); time.sleep(2.5); shot('65_volume'); say('still playing',live()); tap('روکیں'); say('after stop',stream(),live(),'vol',re.findall(r'name="(vol[^"]*)" value="(\d+)"',prefs()))
tap('تیز گھنٹی'); shot('65_picked_other'); tap('سنیں',1); say('bell',live()); tap('آوازیں'); say('left page',live(),stream()); tap('ٹون'); tap('Azan Fajr')
tap('اوکے'); shot('66_which'); tap('سب الارم'); say('all alarms snd',re.findall(r'"snd":(-?\d+)',html.unescape(prefs())),'default',re.findall(r'name="snd" value="(-?\d+)"',prefs()))
tap('الارم'); tap('بدلیں'); swipe(); swipe(); tap('ٹون'); shot('67_choose'); tap('آڈیو ڈالیں'); pick('Naat Video.mp4'); shot('68_cut_video')
clips=lambda: re.findall(r'Clip *: (at.*)',sp.run(['adb','logcat','-d','-s','Clip:I'],capture_output=True,text=True).stdout)
tap('چلائیں',wait=9); tap('یہاں سے شروع',wait=5); tap('یہاں تک',wait=.5); shot('68_cut_chosen'); tap('ٹھہریں'); tap('شروع ایک سیکنڈ پہلے'); tap('آخر ایک سیکنڈ بعد'); tap('حصہ سنیں',wait=4); shot('68_cut_part'); tap('محفوظ کریں'); say('part',re.findall(r'name="((?:from|to)[0-9]+)" value="(\d+)"',prefs()))
shot('68_choose_added'); i=[n for n in nodes() if n[1]=='سنیں']; sp.run(['adb','logcat','-c']); tap('سنیں',len(i)-1,wait=25); say('list preview loops',clips()); tap('روکیں'); say('after mp4',names()); tap('اوکے'); shot('69_form_with_tone'); say('form tone',[n[0] for n in nodes() if 'Naat' in n[0]]); tap('الارم محفوظ کریں')
ids=dict(re.findall(r'"id":(\d+),"name":"([^"]*)"',(re.findall(r'name="s">(.*?)</string>',html.unescape(prefs())) or [''])[0])); say('ids',ids,'alarms',re.findall(r'"snd":(\d+)',html.unescape(prefs())))
say('files',sh(f'run-as {P} ls -l /data/user_de/0/{P}/files')); sh("rm -f /sdcard/Download/*.mp3 /sdcard/Download/*.mp4")
for i,n in ids.items():
  if n not in('Azan Fajr','Naat Video'): continue
  seed([dict(id=9,h=(now.hour+3)%24,m=0,on=True,times=3,kind='q',rep=2,snd=int(i),name=n)],'<int name="ringing" value="9" /><int name="vol'+i+'" value="50" />'+('<int name="from'+i+'" value="8000" /><int name="to'+i+'" value="15000" />' if 'Naat' in n else '')); sp.run(['adb','logcat','-c']); start(); time.sleep(22 if 'Naat' in n else 1); say('alarm loops',clips()); a=''; say('ring with',n,top()); say([x for x in sh('dumpsys audio').splitlines() if 'USAGE_ALARM' in x and 'state:started' in x][:2])
  sh(f'am force-stop {P}')
