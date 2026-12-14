# Business Manager Pro

نجی Android ایپ، پیکیج `com.awasigogera.business`، سورس ورژن 1.0.0 (1)۔ مکمل ہدایات [MASTER_COMMAND.md](MASTER_COMMAND.md) میں محفوظ ہیں۔ اس دستاویز میں کوڈ کی ترتیب بیان ہوئی ہے۔ سرور کی موجودہ تعیناتی، سائننگ اور حقیقی اکاؤنٹ کی جانچ الگ مراحل ہیں۔

## مخصوص Cloudflare وسائل

- [API](https://business-manager-pro-api.votingpostermaker.workers.dev/health) اور Worker `business-manager-pro-api`
- D1 ڈیٹابیس `business-manager-pro-prod`، ID `85194cf9-1be3-41ae-9f9e-da3a6c61924b`، بائنڈنگ `DB`، ادارہ `bmp-main`
- [Worker](backend/cloudflare-worker/src/index.js) اور [مائیگریشن](backend/cloudflare-worker/migrations/)

موجودہ اسکیمہ پر migrations ترتیب سے لگائیں۔ `0003_google_verification.sql` سابقہ ڈیٹا کے ساتھ Google اکاؤنٹ کی شناخت اور دوبارہ استعمال روکنے کے لیے ٹوکن ہیش کی جدول شامل کرتی ہے۔ ہر migration صرف ایک بار لگائیں۔

## مالک کی محفوظ ابتدائی ترتیب

- Google OAuth، Google Cloud Console اور Gmail API درکار نہیں۔ ایپ کا اپنا email/password login ہے؛ Gmail کا اصل password کبھی نہ دیں۔
- ابتدائی Admin کے مقررہ mailbox میں صرف مجاز operator ایک random one-time 32 lowercase hex verification code نجی طور پر پہنچائے۔ dedicated D1 کی `challenges` table میں email، purpose=`bootstrap`، SHA-256 of UTF-8 `bmp-admin-setup:v1:<email>:<code>` اور مختصر millisecond expiry محفوظ کریں؛ plaintext code نہیں۔ پہلے سے مقرر Worker ADMIN_EMAIL اور BOOTSTRAP_SECRET برقرار رکھیں۔ code ایک مرتبہ استعمال ہوگا؛ mailbox verification کے بغیر Admin activate نہ کریں۔
- ⋮ > Admin > Login > First Admin setup میں مالک اپنا email، code اور عارضی app password خود نجی طور پر درج کرے۔ پہلی لاگ اِن پر password change اور session revocation لازم ہے۔
- Admin کے Employee access setup میں Generate / rotate company code سے ایک مشترکہ 30-day code بنائیں۔ صرف ملازمین کو نجی طور پر دیں۔ ملازم email، نام، کمپنی کوڈ اور app password سے فوراً account بنا کر Log In کرے؛ انفرادی Admin approval نہیں۔ ملازم کا email محض login identifier ہے، mailbox ownership verified نہیں۔ سابقہ pending account اپنے اصل app password اور موجودہ company code سے فعال ہو سکتا ہے۔
- Admin Panel صرف synchronized business records پڑھتا ہے؛ نام، فون، پتہ، sales، ہر کسٹمر کی recorded sales count اور متعلقہ sale/customer دکھتے ہیں۔ حقیقی فروخت کی آزاد تصدیق نہیں ہوتی۔ Employee access setup الگ ہے؛ سابق ملازم کو disable کیا جا سکتا ہے۔ موجودہ users کو code rotation سے logout نہیں کیا جاتا۔
- Google OAuth نہ ہونے کی وجہ سے email-based password recovery موجود نہیں؛ password بھولنے پر owner سے محفوظ account assistance لیں۔ Signed-in password change فعال ہے۔

## حفاظت اور سنک

ایپ PBKDF2-HMAC-SHA256 کے 600000 مراحل سے ایپ اور ای میل سے وابستہ ثبوت بناتی ہے۔ سرور الگ بے ترتیب سالٹ اور مزید 12000 مراحل استعمال کرتا ہے۔ ثبوت بھی حساس ہے۔ درخواست کے مندرجات، ٹوکن، کوڈ اور پاس ورڈ لاگ نہ کریں۔ سیشن کی مقامی معلومات Android Keystore سے محفوظ ہیں۔ سرور پر صرف ٹوکن کا ہیش رہتا ہے۔ رسائی دس منٹ، ریفریش سات دن اور مقامی آف لائن مہلت آخری محفوظ سیشن سے زیادہ سے زیادہ تیس منٹ ہے۔

SQLite v3 میں سابقہ ریکارڈ محفوظ رہتے ہیں۔ ہر کھاتے کی الگ فائل، ہر ریکارڈ کی UUID اور ہر بھیجی جانے والی تبدیلی کی مستقل شناخت ہے۔ لائسنس کی اسناد اور ایپ کا پاس ورڈ کاروباری ڈیٹا میں نہیں بھیجے جاتے۔ اپنی تبدیلیاں نیٹ ورک ملنے پر WorkManager بھیجتا ہے۔ عارضی نیٹ ورک، کوٹے یا سروس کی ناکامی پر زیر التوا قطار خودکار backoff کے ساتھ دوبارہ کوشش کرتی ہے؛ سیشن بدلنے پر پرانی درخواست نئے اکاؤنٹ کو نہیں چھوتی۔ Admin کے لیے آف لائن لاگ اِن نہیں کھلتا۔ سیشن کی تجدید کے بعد مقامی میعاد بھی اپڈیٹ ہوتی ہے۔ Admin صرف پڑھنے والی الگ اسکرین پر ریکارڈ دیکھتا ہے۔ ورک اسپیس سنک اور برآمد اپنی شناخت تک محدود ہیں۔ اگر دوسرے آلے سے تبدیلی ہو تو Cancel مقامی تبدیلیاں رکھتا ہے۔ سرور کی نقل قبول کرنے سے پہلے حفاظتی بیک اپ بنتا ہے۔ اسی انسٹالیشن اور اسی کھاتے میں Settings سے اسے بحال کریں۔ ایپ ان انسٹال کرنے سے یہ کلید ضائع ہو جاتی ہے۔ بیک اپ کی حد 32 MiB ہے۔

## بیک اپ اور سنک

تازہ نجی ایپ ہدایت کے مطابق Google Drive/Sheets integration ختم ہے۔ Cloudflare D1 خودکار synchronized business records اور SQLite آف لائن data کے لیے استعمال ہوتے ہیں۔ Settings میں encrypted local backup/restore اور PDF/CSV برآمد برقرار ہیں۔

## جانچ اور Testing APK

JDK 17، Android SDK 35، Gradle 8.9 اور Node 24 استعمال ہوتے ہیں۔ Android کے لیے `gradle :app:testDebugUnitTest :app:lintDebug` اور Worker فولڈر میں `npm test` چلائیں۔ CI میں Miniflare D1، ریلیز کمپائلیشن و lint، اور Android 14 کے PDF و HTTPS ٹیسٹ الگ ہیں۔ مقامی ٹیسٹ میں الگ نقلی private registration اور one-time mailbox codes استعمال ہوتے ہیں۔ اصل Admin mailbox setup الگ ہے۔

نجی authentication کی تعیناتی اور automated checks کے بعد `main` پر GitHub Actions کا `testing_apk` اختیار چلائیں، یا منظور شدہ آخری commit میں [testing-apk] marker رکھیں۔ صرف ایک debug-signed APK بنے گا۔ Workflow فیصلے سے پہلے خودکار ٹیسٹ، private-auth configuration، package ID اور دستخط چیک کرتا ہے۔ APK کا install اور launch پاس ہو تو سات دن کا artifact دستیاب ہوگا۔ size اور SHA-256 run logs میں درج ہوں گے۔

### مالک کے فون پر جانچ

1. ایپ انسٹال اور کھولیں، تین ڈاٹس، Sign Up اور Log In دیکھیں۔
2. کمپنی کوڈ سے فوری ملازم registration اور دوبارہ ایپ کھولنے پر سیشن کی جانچ کریں۔
3. آف لائن کسٹمر اور فروخت درج کریں، پھر نیٹ بحال کرکے سنک اور duplicate نہ بننے کی جانچ کریں۔
4. Admin پہلی بار عارضی app password بدل کر دوبارہ لاگ اِن کرے۔ ملازم کے نام، فون، پتہ اور ریکارڈ تلاش کرے۔ لاگ آؤٹ اور اکاؤنٹ کی علیحدگی بھی چیک کریں۔
5. مقامی encrypted backup/restore اور PDF/CSV برآمد آزمائیں۔
