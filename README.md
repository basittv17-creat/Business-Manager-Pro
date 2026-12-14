# Business Manager Pro

نجی Android ایپ، پیکیج `com.awasigogera.business`، سورس ورژن 1.0.0 (1)۔ مکمل ہدایات [MASTER_COMMAND.md](MASTER_COMMAND.md) میں محفوظ ہیں۔ اس دستاویز میں کوڈ کی ترتیب بیان ہوئی ہے۔ سرور کی موجودہ تعیناتی، سائننگ اور حقیقی اکاؤنٹ کی جانچ الگ مراحل ہیں۔

## مخصوص Cloudflare وسائل

- [API](https://business-manager-pro-api.votingpostermaker.workers.dev/health) اور Worker `business-manager-pro-api`
- D1 ڈیٹابیس `business-manager-pro-prod`، ID `85194cf9-1be3-41ae-9f9e-da3a6c61924b`، بائنڈنگ `DB`، ادارہ `bmp-main`
- [Worker](backend/cloudflare-worker/src/index.js) اور [مائیگریشن](backend/cloudflare-worker/migrations/)

موجودہ اسکیمہ پر migrations ترتیب سے لگائیں۔ `0003_google_verification.sql` سابقہ ڈیٹا کے ساتھ Google اکاؤنٹ کی شناخت اور دوبارہ استعمال روکنے کے لیے ٹوکن ہیش کی جدول شامل کرتی ہے۔ ہر migration صرف ایک بار لگائیں۔

## مالک کی محفوظ ابتدائی ترتیب

1. مخصوص Worker میں موجودہ `ADMIN_EMAIL` اور `BOOTSTRAP_SECRET` کی نجی ترتیب استعمال کریں۔ عارضی app password صرف مالک نجی Admin setup میں خود درج کرے۔
2. Business Manager Pro کے Google Cloud پروجیکٹ میں Android OAuth client کو `com.awasigogera.business` اور ٹیسٹنگ کی debug certificate fingerprint کے ساتھ رجسٹر کریں۔ اسی پروجیکٹ کا Web OAuth client ID مخصوص Worker کے `GOOGLE_CLIENT_ID` میں رکھیں۔ Drive/Sheets کی اجازت الگ ہے۔ Gmail کی ترسیل یا OTP کی ضرورت ختم ہو گئی ہے۔
3. ⋮، Admin، Login، First Admin setup کھولیں۔ اپنا مقررہ Gmail پتہ اور نام درج کریں، Verify with Google سے اسی اکاؤنٹ کی تصدیق کریں، پھر عارضی Business Manager Pro password نجی فرم میں درج کریں۔ پہلی کامیاب Admin لاگ اِن پر پاس ورڈ تبدیل کرنا لازم ہے اور اس سے پچھلے سیشن ختم ہوتے ہیں۔
4. ملازم Sign Up میں اپنے Gmail کی تصدیق اور الگ app password سیٹ کرے۔ مالک اپنے اکاؤنٹ کے Employee access setup سے اسے منظور، فعال یا معطل کر سکتا ہے۔ Admin Panel میں کاروباری ریکارڈ اور آخری سرور سنک کا وقت دکھتا ہے۔ فون پر زیرِ التوا آف لائن تبدیلیاں سرور پر پہنچنے کے بعد دکھتی ہیں۔
5. Account سے پاس ورڈ تبدیل یا Logout کریں۔ بھولا ہوا پاس ورڈ اسی تصدیق شدہ Google اکاؤنٹ سے دوبارہ تصدیق کے بعد بدل سکتا ہے۔ تازہ Admin کے عارضی پاس ورڈ پر پہلی لاگ اِن کی پابندی لاگو رہتی ہے۔

## حفاظت اور سنک

ایپ PBKDF2-HMAC-SHA256 کے 600000 مراحل سے ایپ اور ای میل سے وابستہ ثبوت بناتی ہے۔ سرور الگ بے ترتیب سالٹ اور مزید 12000 مراحل استعمال کرتا ہے۔ ثبوت بھی حساس ہے۔ درخواست کے مندرجات، ٹوکن، کوڈ اور پاس ورڈ لاگ نہ کریں۔ سیشن کی مقامی معلومات Android Keystore سے محفوظ ہیں۔ سرور پر صرف ٹوکن کا ہیش رہتا ہے۔ رسائی دس منٹ، ریفریش سات دن اور مقامی آف لائن مہلت آخری محفوظ سیشن سے زیادہ سے زیادہ تیس منٹ ہے۔

SQLite v3 میں سابقہ ریکارڈ محفوظ رہتے ہیں۔ ہر کھاتے کی الگ فائل، ہر ریکارڈ کی UUID اور ہر بھیجی جانے والی تبدیلی کی مستقل شناخت ہے۔ لائسنس کی اسناد اور ایپ کا پاس ورڈ کاروباری ڈیٹا میں نہیں بھیجے جاتے۔ اپنی تبدیلیاں نیٹ ورک ملنے پر WorkManager بھیجتا ہے۔ Admin صرف پڑھنے والی الگ اسکرین پر ریکارڈ دیکھتا ہے۔ ورک اسپیس سنک اور برآمد اپنی شناخت تک محدود ہیں۔ اگر دوسرے آلے سے تبدیلی ہو تو Cancel مقامی تبدیلیاں رکھتا ہے۔ سرور کی نقل قبول کرنے سے پہلے حفاظتی بیک اپ بنتا ہے۔ اسی انسٹالیشن اور اسی کھاتے میں Settings سے اسے بحال کریں۔ ایپ ان انسٹال کرنے سے یہ کلید ضائع ہو جاتی ہے۔ بیک اپ کی حد 32 MiB ہے۔

## Google Drive اور Sheets

Settings سے اپنے ہی Gmail کی رضامندی کے ساتھ Drive اور Sheets کے نجی snapshots محفوظ کیے جا سکتے ہیں۔ خودکار سنک مخصوص Cloudflare D1 پر چلتی ہے۔ Drive/Sheets کی خودکار بیک اپ، restore اور مستقل فائل میپنگ اس ورژن میں موجود نہیں۔ حقیقی OAuth اور Google API کی جانچ اکاؤنٹ سیٹ اپ کے بعد کریں۔

## جانچ اور Testing APK

JDK 17، Android SDK 35، Gradle 8.9 اور Node 24 استعمال ہوتے ہیں۔ Android کے لیے `gradle :app:testDebugUnitTest :app:lintDebug` اور Worker فولڈر میں `npm test` چلائیں۔ CI میں Miniflare D1، ریلیز کمپائلیشن و lint، اور Android 14 کے PDF و HTTPS ٹیسٹ الگ ہیں۔ مقامی ٹیسٹ میں نقلی دستخط والے Google ٹوکن استعمال ہوتے ہیں۔ اصل Google اکاؤنٹ کی تصدیق الگ ہے۔

Gmail اور Google OAuth کی عملی جانچ مکمل ہونے کے بعد `main` پر GitHub Actions کا `testing_apk` اختیار چلائیں۔ صرف ایک debug-signed APK بنے گا۔ Workflow فیصلے سے پہلے خودکار ٹیسٹ، Google client کی موجودگی، package ID اور دستخط چیک کرتا ہے۔ APK کا install اور launch پاس ہو تو سات دن کا artifact دستیاب ہوگا۔ size اور SHA-256 run logs میں درج ہوں گے۔

### مالک کے فون پر جانچ

1. ایپ انسٹال اور کھولیں، تین ڈاٹس، Sign Up اور Log In دیکھیں۔
2. اپنے Gmail کی تصدیق، ملازم کی منظوری اور دوبارہ ایپ کھولنے پر سیشن کی جانچ کریں۔
3. آف لائن کسٹمر اور فروخت درج کریں، پھر نیٹ بحال کرکے سنک اور duplicate نہ بننے کی جانچ کریں۔
4. Admin پہلی بار عارضی app password بدل کر دوبارہ لاگ اِن کرے۔ ملازم کے نام، فون، پتہ اور ریکارڈ تلاش کرے۔ لاگ آؤٹ اور اکاؤنٹ کی علیحدگی بھی چیک کریں۔
5. اسی صارف کے Google اکاؤنٹ میں نجی برآمد، اور مقامی encrypted backup/restore آزمائیں۔
