# AL (مشن الارم) — Claude کے لیے ہدایات

> مالک کے تمام پکے قانون `pbtcodelabs-pbt/pbtcodelabs-pbt.github.io` کی `CLAUDE.md` میں ہیں: کام سے پہلے `origin/main` سے تازہ پڑھیں، وہ سب یہاں بھی لاگو ہیں (صرف اردو، «عالی جاہ»، جواب کا آغاز اور اختتام، لنک الگ code block میں، ورژن نمبر)۔

- **یہ ویب ایپ نہیں، اصل اینڈرائیڈ ایپ ہے (Java)۔** پیکج `com.pbtcodelabs.missionalarm`؛ `index.html` / `sw.js` نہیں۔ زبان اردو۔ **ہمیشہ مفت، سب کے لیے** (مالک، 1 جنوری 2027): پیکج / ٹرائل / لاک کبھی نہیں۔
- **ورژن** `AL#001`، صرف `app/build.gradle` کی `ver` لائن میں؛ `versionCode` خود بنتا ہے۔ سیریل ہمیشہ ایک آگے۔
- **🔑 چابی:** صرف پرائیویٹ `APP-BUILDER` ← `keystores/com.pbtcodelabs.missionalarm.*`۔ کبھی نہ بدلیں، یہاں کبھی نہ رکھیں (ریپو پبلک ہے)۔ بدلی تو گاہک کی ایپ اپڈیٹ نہیں ہوگی اور الارم / آوازیں ضائع ہوں گی۔
- **گاہک والی APK:** کوڈ main میں ← APP-BUILDER میں `build-al.yml` چلائیں ← برانچ `apk-com.pbtcodelabs.missionalarm` کی `app.apk` ویب سائٹ ریپو کے `apk-drop/MissionAlarm.apk` میں ← ریلیز `apk-missionalarm` (لنک ہمیشہ ایک ہی)۔ پھر `test.yml` اسی لنک کے ساتھ چلائیں۔
- **جانچ:** `.github/workflows/test.yml` (یا برانچ `al-test/…` پر push) اصل اینڈرائیڈ پر؛ تصویریں اور `log.txt` برانچ `al-test-out` میں۔
- **ہیلپ ڈیسک کی زپ:** `AL….zip` ← `auto-unzip.yml` (ورژن آگے، کوڈ بنے، تب لگتی ہے)۔ زپ سے صرف کوڈ بدلتا ہے، گاہک والی APK اوپر والے طریقے سے۔
- ڈیٹا (`a.xml` کی کلیدیں `l`، `v`، `s`، `next…`، ریکارڈ کی آوازیں، تصویریں) صرف فون میں؛ کلیدوں کے نام کبھی نہ بدلیں۔
