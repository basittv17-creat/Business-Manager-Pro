# Business Manager Pro

نجی کاروباری استعمال کے لیے Kotlin اور SQLite پر مبنی Android ایپ۔ پیکیج com.awasigogera.business۔ مکمل requirements کے لیے MASTER_COMMAND.md پڑھیں۔

## Backend: Cloudflare (dedicated resources)

Firebase اب اس منصوبے کا backend نہیں ہے۔ Business Manager Pro کے لیے الگ Cloudflare وسائل بنائے گئے ہیں:
- Worker: business-manager-pro-api
- API base: https://business-manager-pro-api.votingpostermaker.workers.dev
- D1 database: business-manager-pro-prod
- D1 database ID: 85194cf9-1be3-41ae-9f9e-da3a6c61924b
- D1 organization ID: bmp-main
- Primary region: APAC

یہ وسائل صرف Business Manager Pro کے ہیں۔ موجودہ voting-poster-referrals Worker اور D1 database کو تبدیل نہ کریں۔

## موجودہ ابتدائی backend حالت

- Dedicated D1 database اور ابتدائی tables provisioned ہیں۔
- Worker API کا ابتدائی version deploy ہے۔
- ابتدائی routes: health, pending sign-up, email/password login, session logout, initial admin bootstrap, employee approval/deactivation, customer CRUD, admin overview اور audit history۔
- اصل device/app integration اور end-to-end acceptance tests ابھی باقی ہیں۔
- Bootstrap secret ابھی configure نہیں کیا گیا اور کوئی Admin account seed نہیں کیا گیا۔ مالک کی تصدیق کے بغیر Admin email یا password فرض نہ کریں۔
- Email verification/password reset، Google Sign-In، تمام business modules کی sync، secure Android session storage، rate limiting، conflict resolution اور production security review مکمل ہونے تک حقیقی کاروباری معلومات استعمال نہ کریں۔

## Authentication اور Admin bootstrap

1. مالک سے Admin کے لیے درست email کی تصدیق لیں۔ App-specific password استعمال ہوگا؛ Google/Gmail password کبھی نہ مانگیں۔
2. Admin email سے پہلے pending signup بنے گا، پھر ایک محفوظ one-time bootstrap secret کے ذریعے اسی pending account کو Admin بنایا جائے گا۔
3. Bootstrap secret صرف Cloudflare Worker secret کے طور پر configure ہو؛ GitHub، app source یا Android BuildConfig میں ہرگز نہ لکھیں۔ Bootstrap کے بعد secret rotate/remove کریں۔
4. Employee signup pending رہے گا۔ صرف Admin approval کے بعد login ممکن ہوگا۔
5. Passwords PBKDF2-HMAC-SHA-256 کے per-user salt کے ساتھ hash ہوتے ہیں؛ plaintext password ذخیرہ نہیں ہوتا۔ Sessions opaque random tokens ہیں جن کا hash D1 میں رکھا جاتا ہے۔

## Android app

- SQLite offline-first رہے گا۔ Internet نہ ہونے پر مقامی entry جاری رہے گی۔
- Android app ابھی Cloudflare Worker کے ساتھ مکمل طور پر integrate نہیں ہوئی؛ موجودہ Firebase-specific Android code کو مرحلہ وار replace کرنا ہوگا۔
- Local data کو migration کے بغیر reset یا delete نہ کریں۔
- Final APK صرف تب بنے گا جب تمام Kotlin integration، backend security، role isolation، offline sync، tests اور main branch verification مکمل ہوں۔ AAB نہ بنائیں۔

## Cloudflare local development

Worker source: backend/cloudflare-worker/src/index.js
Configuration: backend/cloudflare-worker/wrangler.toml
D1 migrations: backend/cloudflare-worker/migrations/

Production deployment یا secrets میں تبدیلی سے پہلے Cloudflare plan limits، permissions اور security review چیک کریں۔ کوئی paid upgrade یا billing enablement خودکار طور پر نہ کریں۔