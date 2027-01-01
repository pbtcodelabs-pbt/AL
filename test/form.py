# نیا الارم کا فارم: ایک اسکرین، ڈراپ ڈاؤن، محفوظ
tap('نیا الارم'); shot('05_form'); tap('سبحان اللہ'); shot('05_say'); tap('استغفر اللہ'); tap('10 بار'); shot('05_count'); tap('33 بار'); tap('زیادہ'); shot('05_changed'); tap('میری آواز'); shot('05_voice'); tap('تصویر'); shot('05_photo'); tap('تسبیح'); tap('خاص دن'); shot('06_form_days'); tap('جمعہ'); shot('07_form_friday')
tap('حساب'); shot('09_form_sums'); tap('الارم محفوظ کریں'); time.sleep(1); shot('10_saved'); say('saved',re.findall(r'"name="l">.*?</string>',prefs()) or html.unescape(prefs())[:1500])
