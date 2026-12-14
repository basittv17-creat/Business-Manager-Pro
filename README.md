# Business Manager Pro

نجی Android ایپ، پیکیج `com.awasigogera.business`، سورس ورژن 1.0.0 (1)۔ مکمل ہدایات [MASTER_COMMAND.md](MASTER_COMMAND.md) میں محفوظ ہیں۔ اس دستاویز میں کوڈ کی ترتیب بیان ہوئی ہے۔ سرور کی موجودہ تعیناتی، سائننگ اور حقیقی اکاؤنٹ کی جانچ الگ مراحل ہیں۔

## مخصوص Cloudflare وسائل

- [API](https://business-manager-pro-api.votingpostermaker.workers.dev/health) اور Worker `business-manager-pro-api`
- D1 ڈیٹابیس `business-manager-pro-prod`، ID `85194cf9-1be3-41ae-9f9e-da3a6c61924b`، بائنڈنگ `DB`، ادارہ `bmp-main`
- [Worker](backend/cloudflare-worker/src/index.js) اور [مائیگریشن](backend/cloudflare-worker/migrations/)

موجودہ اسکیمہ پر migrations ترتیب سے لگائیں۔ `0003_google_verification.sql` سابقہ ڈیٹا کے ساتھ Google اکاؤنٹ کی شناخت اور دوبارہ استعمال روکنے کے لیے ٹوکن ہیش کی جدول شامل کرتی ہے۔ ہر migration صرف ایک بار لگائیں۔

## مالک کی محفوظ ابتدائی ترتیب

- Google OAuth، OTP، mailbox verification اور company code درکار نہیں۔ ملازم اپنا email اور app password استعمال کر کے فوراً اکاؤنٹ بنا سکتا ہے؛ email ownership کی آزاد تصدیق نہیں ہوتی۔
- Admin کی پہلے سے مقرر email عام signup کے لیے reserved ہے۔ Firebase استعمال نہیں ہوتا؛ Admin login dedicated Cloudflare Worker/D1 سے ہوتا ہے۔ مالک اپنے trusted PC پر Node.js اور Python نصب کرکے `npm install --global wrangler`، پھر `wrangler login` چلائے۔ اس کے بعد `cd backend/cloudflare-worker` اور `python provision_admin.py` (Windows) یا `python3 provision_admin.py` (macOS/Linux) چلائیں۔ اسکرپٹ password کو hidden terminal prompt میں دو مرتبہ لیتا ہے، reserved `ADMIN_EMAIL` Worker secret سیٹ کرتا ہے اور صرف salted hash مخصوص D1 میں رکھتا ہے۔ پاس ورڈ کو command argument، environment variable، chat، GitHub یا کسی فائل میں نہ لکھیں۔ عارضی پاس ورڈ 8–128 حروف ہو سکتا ہے؛ پہلی login پر ایپ لازماً 15–128 حروف اور کم از کم 7 مختلف حروف والا نیا password مانگے گی۔ Gmail کا اصل password کبھی استعمال نہ کریں۔
- Admin Panel read-only business records دکھاتا ہے۔ ضرورت پر الگ Employee access setup سے account disable/enable ہو سکتا ہے۔ روزمرہ approval نہیں۔ بھولا app password صرف محفوظ owner-operated recovery سے بدل سکتا ہے؛ email سے خودکار reset موجود نہیں۔
- نئی device پر اسی app email/password سے login کے بعد D1 میں موجود synchronized business records اور settings واپس آتے ہیں۔ unsynced offline changes اور local-only license credentials واپس نہیں آ سکتے۔

## حفاظت اور سنک

ایپ PBKDF2-HMAC-SHA256 کے 600000 مراحل سے ایپ اور ای میل سے وابستہ ثبوت بناتی ہے۔ سرور الگ بے ترتیب سالٹ اور مزید 12000 مراحل استعمال کرتا ہے۔ ثبوت بھی حساس ہے۔ درخواست کے مندرجات، ٹوکن، کوڈ اور پاس ورڈ لاگ نہ کریں۔ سیشن کی مقامی معلومات Android Keystore سے محفوظ ہیں۔ سرور پر صرف ٹوکن کا ہیش رہتا ہے۔ رسائی دس منٹ، ریفریش سات دن اور مقامی آف لائن مہلت آخری محفوظ سیشن سے زیادہ سے زیادہ تیس منٹ ہے۔

SQLite v3 میں سابقہ ریکارڈ محفوظ رہتے ہیں۔ ہر کھاتے کی الگ فائل، ہر ریکارڈ کی UUID اور ہر بھیجی جانے والی تبدیلی کی مستقل شناخت ہے۔ لائسنس کی اسناد اور ایپ کا پاس ورڈ کاروباری ڈیٹا میں نہیں بھیجے جاتے۔ اپنی تبدیلیاں نیٹ ورک ملنے پر WorkManager بھیجتا ہے۔ عارضی نیٹ ورک، کوٹے یا سروس کی ناکامی پر زیر التوا قطار خودکار backoff کے ساتھ دوبارہ کوشش کرتی ہے؛ سیشن بدلنے پر پرانی درخواست نئے اکاؤنٹ کو نہیں چھوتی۔ Admin کے لیے آف لائن لاگ اِن نہیں کھلتا۔ سیشن کی تجدید کے بعد مقامی میعاد بھی اپڈیٹ ہوتی ہے۔ Admin صرف پڑھنے والی الگ اسکرین پر ریکارڈ دیکھتا ہے۔ ورک اسپیس سنک اور برآمد اپنی شناخت تک محدود ہیں۔ اگر دوسرے آلے سے تبدیلی ہو تو Cancel مقامی تبدیلیاں رکھتا ہے۔ سرور کی نقل قبول کرنے سے پہلے حفاظتی بیک اپ بنتا ہے۔ اسی انسٹالیشن اور اسی کھاتے میں Settings سے اسے بحال کریں۔ ایپ ان انسٹال کرنے سے یہ کلید ضائع ہو جاتی ہے۔ بیک اپ کی حد 32 MiB ہے۔

## بیک اپ اور سنک

تازہ نجی ایپ ہدایت کے مطابق Google Drive/Sheets integration ختم ہے۔ Cloudflare D1 خودکار synchronized business records اور SQLite آف لائن data کے لیے استعمال ہوتے ہیں۔ Settings میں encrypted local backup/restore اور PDF/CSV برآمد برقرار ہیں۔

## جانچ اور Testing APK

JDK 17، Android SDK 35، Gradle 8.9 اور Node 24 استعمال ہوتے ہیں۔ Android کے لیے `gradle :app:testDebugUnitTest :app:lintDebug` اور Worker فولڈر میں `npm test` چلائیں۔ CI میں Miniflare D1، ریلیز کمپائلیشن و lint، اور Android 14 کے PDF و HTTPS ٹیسٹ الگ ہیں۔ مقامی ٹیسٹ میں open registration، owner-only provisioned fixture اور fresh-device restore شامل ہیں۔ اصل Admin password کی نجی provisioning الگ ہے۔

نجی authentication کی تعیناتی اور automated checks کے بعد `main` پر GitHub Actions کا `testing_apk` اختیار چلائیں، یا منظور شدہ آخری commit میں [testing-apk] marker رکھیں۔ صرف ایک debug-signed APK بنے گا۔ Workflow فیصلے سے پہلے خودکار ٹیسٹ، private-auth configuration، package ID اور دستخط چیک کرتا ہے۔ APK کا install اور launch پاس ہو تو سات دن کا artifact دستیاب ہوگا۔ size اور SHA-256 run logs میں درج ہوں گے۔

### مالک کے فون پر جانچ

1. ایپ انسٹال اور کھولیں، تین ڈاٹس، Sign Up اور Log In دیکھیں۔
2. بغیر کمپنی کوڈ فوری ملازم registration اور دوبارہ ایپ کھولنے پر سیشن کی جانچ کریں۔
3. آف لائن کسٹمر اور فروخت درج کریں، پھر نیٹ بحال کرکے سنک اور duplicate نہ بننے کی جانچ کریں۔
4. Admin پہلی بار عارضی app password بدل کر دوبارہ لاگ اِن کرے۔ ملازم کے نام، فون، پتہ اور ریکارڈ تلاش کرے۔ لاگ آؤٹ اور اکاؤنٹ کی علیحدگی بھی چیک کریں۔
5. مقامی encrypted backup/restore اور PDF/CSV برآمد آزمائیں۔
