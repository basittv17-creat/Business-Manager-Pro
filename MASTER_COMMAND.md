# Business Manager Pro — Master Command
# مرکزی ماسٹر ہدایات برائے ڈیزائن، فنکشنز، ڈیٹا بیس اور APK بلڈ

> یہ فائل اس پروجیکٹ کی بنیادی اور مستقل ہدایات ہے۔ ہر نئی coding session یا GitHub push سے پہلے اسے مکمل پڑھیں۔ اس فائل کو حذف، خالی، یا خاموشی سے replace نہ کریں۔ نئی ضروریات اسی فائل کے آخر میں تاریخ کے ساتھ شامل کریں اور موجودہ ہدایات برقرار رکھیں۔

## 1. Project Identity — لازمی شناخت

- **App name:** Business Manager Pro
- **Android applicationId / package ID:** `com.awasigogera.business`
- **Repository:** `basittv17-creat/Business-Manager-Pro`
- **Primary branch:** `main`
- **Platform:** Android native application
- **Primary language:** Kotlin
- **UI language:** بنیادی UI English labels کے ساتھ تیار ہو؛ بعد میں Urdu localization شامل کرنے کی گنجائش رکھی جائے۔ صارف کی ہدایت کے مطابق تمام وضاحتیں اور project documentation اردو (پاکستان) میں لکھی جائیں۔
- **Operating mode:** Offline-first؛ بنیادی کام کے لیے انٹرنیٹ لازمی نہ ہو۔
- **Database:** فون کے اندر SQLite۔
- **Theme:** مکمل Golden theme؛ سنہری background/surfaces، ہلکے cream cards، گہرا readable متن اور واضح contrast۔ غیر ضروری رنگوں سے گریز کریں۔
- **Project goal:** ایک ہلکی، تیز، کم سائز والی کاروباری Data Entry، Sales، Customers، Vendors، Stock، Expenses، History اور Reports ایپ۔

## 2. سب سے اہم Build پابندی — صرف ایک APK

یہ شرط باقی تمام build ہدایات پر فوقیت رکھتی ہے:

1. اس پروجیکٹ کا مطلوبہ build artifact **صرف ایک installable APK** ہے۔
2. **AAB / Android App Bundle ہرگز تیار نہ کریں۔**
3. AAB، Play Store bundle، APK set، متعدد ABI APKs، اضافی flavor APKs یا غیر ضروری دوسری package files تیار نہ کریں۔
4. آخری deliverable ایک APK ہو؛ build output اور نام واضح رکھیں۔
5. APK کے علاوہ PDF/CSV جیسے user data exports ایپ کے اندر استعمال ہو سکتے ہیں، مگر وہ Android app installation package نہیں ہیں۔
6. Build verification میں APK کی موجودگی، package ID، version، installability اور بنیادی launch چیک کریں۔ کسی بھی workflow میں `bundle` یا `bundleRelease` task نہ چلائیں۔
7. Debug اور Release کی متعدد APK فائلیں بطور final deliverables نہ دیں۔ آخری مرحلے میں صرف ایک منتخب APK فراہم کریں۔
8. Signing کے لیے محفوظ release configuration استعمال کریں؛ keystore یا passwords کو GitHub پر commit نہ کریں۔ اگر محفوظ signing setup موجود نہ ہو تو پہلے واضح طور پر بتائیں، signing secrets خود سے نہ بنائیں اور نہ ظاہر کریں۔

## 3. تکنیکی اصول — سائز کم رکھیں

- Native Kotlin استعمال کریں؛ غیر ضروری WebView، cross-platform runtime یا بھاری framework نہ لائیں۔
- ترجیحاً Android XML layouts اور native Android Views استعمال کریں تاکہ ابتدائی package size کم رہے۔
- ڈیٹا کے لیے Android کا native `SQLiteOpenHelper` استعمال کریں؛ Room یا الگ database framework شامل نہ کریں جب تک واضح ضرورت ثابت نہ ہو۔
- کم سے کم ضروری dependencies رکھیں۔ ہر نئی library شامل کرنے سے پہلے اس کے APK size اور فائدے کا جائزہ لیں۔
- Firebase، cloud database، analytics، ads، login server، remote API یا background sync شامل نہ کریں۔
- بنیادی ایپ کے لیے INTERNET permission کی ضرورت نہیں ہونی چاہیے؛ مستقبل میں Google Drive integration فعال کرنے سے پہلے اس فیصلے کا دوبارہ جائزہ لیا جائے۔
- UI موبائل کی چھوٹی اور بڑی دونوں اسکرینز پر درست رہے؛ scrolling، keyboard، date fields اور buttons ایک دوسرے پر نہ چڑھیں۔
- غیر ضروری تصاویر، بڑی animations، video، بڑے icon packs اور heavy fonts شامل نہ کریں۔ جہاں مناسب ہو native vector/drawable استعمال کریں۔
- database operations کو main UI thread پر نہ چلائیں؛ UI freeze یا ANR سے بچائیں۔

## 4. Golden UI Design System

تمام screens ایک ہی مربوط Golden design زبان میں ہوں:

- **Main background:** ہلکا warm gold / cream۔
- **Primary surfaces:** نرم سنہری panels یا cards۔
- **Primary buttons:** واضح golden fill اور گہرا readable متن۔
- **Secondary buttons:** cream/white surface، golden border۔
- **Text:** گہرا charcoal یا dark brown؛ ہلکے gold پر متن کا contrast مضبوط ہو۔
- **Status colors:** کامیابی، overdue، expired اور warning کے لیے صرف محدود semantic accents؛ مکمل ایپ کا بنیادی تاثر Golden رہے۔
- **Cards:** rounded corners، باریک border اور بہت ہلکا shadow؛ ضرورت سے زیادہ gradients/shadows نہیں۔
- **Icons:** یکساں سائز اور ایک جیسے visual style کے سادہ icons۔
- **Forms:** واضح labels، بڑے touch targets، consistent spacing، required fields پر نشان، مناسب input keyboard۔
- **Lists:** ہر ریکارڈ ایک صاف card/row میں؛ رقم، نام اور status فوراً نظر آئیں۔
- **Bottom navigation:** مستقل چار tabs: Dashboard، Sale، History، Menu۔
- **Top app bar:** ایپ کا نام، global search، refresh؛ کسی اضافی header icon کا غیر واضح عمل مت گھڑیں۔

Golden palette کو centralized resources میں رکھیں تاکہ بعد میں ایک جگہ سے رنگ تبدیل ہو سکیں۔ Accessibility، contrast، font scaling اور touch target size کا خیال رکھیں۔

## 5. App Navigation اور Menu

### Bottom Navigation
1. **Dashboard** — خلاصہ اور alerts
2. **Sale** — نئی sale درج کرنا
3. **History** — محفوظ شدہ sales/records
4. **Menu** — تمام انتظامی modules

### Main Menu — دو کالم والے cards
1. Customers
2. Vendors
3. Stock
4. Expenses & Purchases
5. Reports
6. Settings

مینیو cards کے labels اور icons مستقل رہیں۔ ہر card متعلقہ module کھولے، inert/decorative button نہ ہو۔

## 6. Dashboard — ڈیش بورڈ

اصل reference screenshots کے مطابق dashboard میں یہ summary cards ہوں:

- Today Sales — آج کی کل فروخت
- Today Profit — آج کا منافع
- Current Customer Due — کسٹمرز سے موجودہ بقایا
- Current Vendor Due — وینڈرز کو موجودہ ادائیگی
- Expiring Customers — قریب expiry والے customer licenses/accounts
- Expiring Stock — قریب expiry والا stock

مزید dashboard controls:
- تمام dashboard alerts کے لیے search field۔
- Calendar/date filter۔
- Urgency sorting، مثلاً Most Urgent۔
- Alert-before-days setting یا quick control۔
- Customer Expiry Alerts list۔
- Stock Expiry Alerts list۔
- Change Days action۔
- Rows count selector (default 30، اگر مناسب ہو)۔
- ہر alert متعلقہ customer، sale یا stock record کھولے۔

Dashboard کے تمام totals SQLite سے calculate ہوں؛ hard-coded یا sample numbers نہ دکھائے جائیں۔ پہلی بار database خالی ہو تو تمام figures صفر اور lists empty-state دکھائیں۔

## 7. Sale — نئی فروخت

Sale screen پر **Sale Source** کے دو modes ہوں:

- **From Stock:** پہلے سے محفوظ stock/license میں سے انتخاب۔
- **Manual:** موجودہ stock record کے بغیر دستی sale entry۔

### Sale Form Fields
- Sale Source: From Stock / Manual
- Date (لازمی)
- Customer (لازمی selection)
- + New Customer shortcut
- Available Stock / Select stock account or license (From Stock mode میں)
- + New Stock shortcut
- App / Software
- Username / User ID
- Password (show/hide eye control)
- Vendor
- Purchase Ref
- Cost
- Sale Price (لازمی)
- Paid
- Activation Date
- Expiry Date (لازمی جہاں متعلقہ product/license کے لیے درکار ہو)
- Payment Method (مثلاً Cash؛ فہرست قابل توسیع)
- Notes
- Profit (auto-calculated؛ جہاں دستی اجازت ہو وہاں واضح validation کے ساتھ)

### Sale Form Rules
- Required fields واضح ہوں اور save سے پہلے validate ہوں۔
- From Stock میں صرف دستیاب stock منتخب ہو؛ فروخت کے بعد quantity/availability درست update ہو۔
- Manual sale میں stock selector لازمی نہ ہو۔
- Customer اور Stock کے shortcut سے فارم کا موجودہ data ضائع نہ ہو۔
- Cost، Sale Price اور Paid numeric currency inputs ہوں؛ منفی یا invalid رقم قبول نہ ہو۔
- Default currency display reference کے مطابق `Rs.` ہو؛ currency formatting ایک مرکزی helper سے ہو۔
- Profit کا بنیادی حساب: Sale Price minus Cost۔ Reports میں expenses الگ دکھائے جائیں تاکہ gross profit اور net profit میں فرق واضح رہے۔
- Customer Due کا بنیادی حساب: sale amount minus paid amount، اس کے بعد درج شدہ additional receipts/adjustments کو ledger کے مطابق شامل کیا جائے۔
- Save Sale پر ایک SQLite transaction میں sale، payment/ledger اور stock update مکمل ہوں؛ درمیان میں failure ہو تو آدھا ریکارڈ نہ بچے۔
- Save Sale اور Save & PDF actions ہوں۔ PDF ایپ کے اندر locally تیار ہو؛ کسی cloud service کی ضرورت نہ ہو۔
- Save کے بعد duplicate sale نہ بنے؛ کامیابی کا پیغام اور record detail دکھائی جائے۔

## 8. Customers Module

Customers module میں کم از کم یہ سہولتیں ہوں:
- Customer list، search، details، add، edit اور delete۔
- Customer name اور رابطے کی بنیادی معلومات محفوظ کرنا۔
- Customer کے ساتھ متعلقہ sales، balance/due اور expiry details دیکھنا۔
- Customer history اور transaction ledger کھولنا۔
- WhatsApp پر customer کو تیار شدہ message share کرنے کا اختیار، Android share intent کے ذریعے؛ WhatsApp API یا internet-based integration لازمی نہ ہو۔
- کسی ایسے customer کو delete کرنے سے پہلے جس کے ساتھ sales/payments موجود ہوں، confirmation اور data-integrity protection لازم ہو۔

Customer کے اندرونی فارم کی مکمل reference تصویر ابھی دستیاب نہیں؛ اس لیے غیر مصدقہ اضافی fields یا کاروباری قواعد مت گھڑیں۔ پہلے بنیادی fields بنائیں، پھر موصول ہونے والی واضح requirements کے مطابق بڑھائیں۔

## 9. Vendors Module

Vendors module میں:
- Vendor list، search، add، edit، details اور محفوظ deletion rules۔
- Vendor کی بنیادی شناخت اور رابطہ معلومات۔
- Vendor کے ساتھ منسلک stock purchases، cost اور outstanding balance۔
- Vendor transaction/payment history۔
- Vendor record سے متعلقہ purchases یا stock entries کھولنے کی سہولت۔

Vendor form کی مکمل reference screen ابھی فراہم نہیں ہوئی؛ اس لیے غیر ضروری fields فرض نہ کریں۔ پہلے سادہ اور قابل استعمال CRUD بنائیں۔

## 10. Stock Module

Stock module میں:
- Stock items/accounts/licenses کی list اور search۔
- Add، edit، details اور delete (ledger/data integrity کے تحفظ کے ساتھ)۔
- Item/App/Software name۔
- Quantity یا license availability جہاں قابل اطلاق ہو۔
- Vendor اور Purchase Ref سے تعلق۔
- Cost/purchase value اور متعلقہ sale price۔
- Username/User ID اور password جیسی license credentials، صرف جب متعلقہ stock entry کے لیے ضروری ہوں۔
- Activation/Expiry dates جہاں قابل اطلاق ہوں۔
- Available، sold، expired یا low-stock status۔
- Stock selection سے نئی sale بنانا۔
- Stock expiry alerts اور دستیاب stock کی درست گنتی۔

Stock screen کی مکمل اصل form image ابھی نہیں ملی؛ fields کو سادہ رکھیں اور غیر مصدقہ workflows ایجاد نہ کریں۔

## 11. Expenses & Purchases Module

ایک ہی menu module کے اندر واضح طور پر دو ریکارڈ اقسام رکھیں:

- **Expenses:** کاروباری اخراجات، date، category/type، amount، payment method اور notes۔
- **Purchases:** stock خریداری، vendor، purchase date، reference، item/quantity، cost اور paid/due معلومات۔

ضروری اعمال:
- Add، edit، details، search/filter اور محفوظ deletion۔
- Purchase سے stock quantity/value درست update ہو۔
- Vendor due اور expense totals ledger/database سے calculate ہوں۔
- Purchase اور expense کو ایک ہی چیز نہ سمجھیں؛ Reports میں دونوں الگ رہیں۔
- مکمل screen reference دستیاب نہ ہونے کی وجہ سے سادہ forms سے آغاز کریں اور بعد کی واضح requirements پر عمل کریں۔

## 12. History — Sales History

Reference screenshot کے مطابق:
- Sale records کی scrollable cards/list۔
- Record type/status badge (مثلاً SALE)۔
- Customer name اور متعلقہ app/software۔
- Sale amount۔
- Sale date اور unique Sale ID۔
- Rows selector، default 30۔
- Search اور date filters۔
- Export filtered records: Print، PDF اور Excel-compatible file۔
- ہر record پر یہ actions:
  - History — متعلقہ customer/sale history
  - WhatsApp — تیار شدہ sale summary share کرنا
  - Transaction — payment/ledger details
  - More — record کے مزید actions، مثلاً view/edit/delete (permission/confirmation کے ساتھ)

History list صرف حقیقی SQLite records دکھائے۔ Date/ID کی formatting درست ہو؛ null یا invalid dates کو غلط تاریخ بنا کر نہ دکھائیں۔

## 13. Transactions اور Payment Ledger

- Customer receipts اور Vendor payments کو الگ، واضح transaction types کے طور پر محفوظ کریں۔
- ہر transaction میں date، amount، method، reference/notes اور متعلقہ customer/vendor/sale/purchase کا ID ہو۔
- جزوی ادائیگی، مکمل ادائیگی اور باقی balance درست calculate ہوں۔
- Transaction detail میں پرانی اور نئی entries کی ترتیب اور balance واضح رہے۔
- کسی transaction کو edit/delete کرنے سے تمام متعلقہ balances دوبارہ calculate ہوں۔
- Duplicate transaction یا ایک ہی ادائیگی کو دو بار درج ہونے سے روکنے کے لیے validation ہو۔

## 14. Reports

Reports menu میں کم از کم یہ report categories ہوں:
- Sales Report
- Profit Report
- Customer Due Report
- Vendor Due Report
- Stock Report
- Expenses Report
- Purchases Report

Reports میں date range اور ضروری filters ہوں، totals SQLite سے calculate ہوں، empty state واضح ہو اور جہاں مناسب ہو PDF/CSV export ہو۔ Gross Profit اور Net Profit الگ اور واضح تعریف کے ساتھ دکھائے جائیں؛ net profit میں متعلقہ مدت کے expenses منہا کیے جائیں۔

## 15. Settings

Settings کو آسان، چھوٹے sections میں رکھیں:
- App information اور version
- Currency/display preferences (ابتدائی default Rs.)
- Expiry alert days
- Local device backup/restore
- Data export/share
- Google Drive backup (Future — ابھی disabled)
- App/database information

Google Drive اور Gmail کے متعلق:
- Settings میں future backup کا واضح مگر disabled option دکھایا جا سکتا ہے۔
- ابھی Google login، OAuth، Drive API، Gmail integration، cloud sync یا background upload نافذ نہ کریں۔
- Disabled option پر واضح عبارت ہو: “بعد میں دستیاب ہوگا”۔
- جب تک الگ سے منظوری نہ ہو، ایپ کسی Google account سے connect نہ ہو۔

## 16. Offline Backup, Restore اور Sharing

یہ سہولتیں انٹرنیٹ کے بغیر کام کریں:

- Local backup: Android Storage Access Framework کے ذریعے user کی منتخب location پر database backup file محفوظ کریں۔
- Restore: منتخب backup کو validate کریں؛ restore سے پہلے موجودہ data کا حفاظتی backup بنائیں؛ صارف سے واضح confirmation لیں۔
- Restore کے دوران database transaction/integrity checks استعمال کریں۔
- Export/share: صارف اپنی ضرورت کے مطابق records یا backup file Android Sharesheet کے ذریعے دوسری apps میں share کر سکے۔
- CSV کو Excel-compatible export کے طور پر پیش کیا جا سکتا ہے۔
- PDF اور printing local Android APIs سے ہو۔
- Backup میں app version، database schema version اور backup timestamp شامل ہوں۔
- Password/credentials کو plain text backup یا share میں نہ ڈالیں؛ sensitive fields کو مناسب encryption/protection دیں۔
- Google Drive/Gmail upload اس وقت بالکل inactive رہے۔

## 17. SQLite Database — بنیادی Data Model

Database schema منظم، indexed اور versioned ہو۔ کم از کم درج ذیل logical tables پر غور کریں:

1. `customers` — customer profile
2. `vendors` — vendor profile
3. `stock_items` — app/software/license/stock entries
4. `sales` — sale header and values
5. `expenses` — expense entries
6. `purchases` — vendor purchase entries
7. `transactions` — customer receipts/vendor payments and ledger entries
8. `settings` — local preferences and alert thresholds

Implementation rules:
- Primary keys، foreign keys، NOT NULL/UNIQUE constraints اور useful indexes استعمال کریں۔
- Foreign key enforcement فعال ہو۔
- ہر multi-table write SQLite transaction کے اندر ہو۔
- Database schema version رکھیں؛ upgrade migration سے پرانا data محفوظ رہے۔
- Record creation/update timestamps مناسب format میں رکھیں۔
- Sale ID خودکار، unique اور readable ہو، مثلاً `SAL-000001`۔
- Monetary values floating-point کے بجائے integer minor units یا درست decimal-safe strategy میں محفوظ ہوں۔
- UI سے SQL queries نہ چلائیں؛ database access کو الگ repository/helper layer میں رکھیں۔
- Empty database پر درست zero totals اور empty states دکھائیں۔
- کسی record کو hard-delete کرنے سے متعلقہ financial history خراب نہ ہو؛ جہاں ضروری ہو soft-delete یا deletion block استعمال کریں۔

### Credential Security
- Username/User ID اور Password جیسے حساس fields کو عام clear text میں log یا غیر محفوظ انداز میں محفوظ نہ کریں۔
- Password کے لیے Android Keystore-backed encryption (مثلاً AES-GCM) استعمال کریں۔
- Password کبھی logs، crash messages، dashboard cards، CSV/PDF exports یا WhatsApp message میں خودکار طور پر شامل نہ ہو۔
- Show/Hide password صرف متعلقہ form/details screen پر user action کے بعد ہو۔
- Encryption key یا signing keystore کو source code/GitHub میں commit نہ کریں۔

## 18. UX، Validation اور Error Handling

- ہر Save/Edit/Delete action پر واضح نتیجہ دکھائیں۔
- Delete/Restore جیسے destructive actions پر confirmation لازم ہے۔
- Empty lists میں مفید empty-state اور Add action دکھائیں۔
- Search، filters اور rows selector تمام متعلقہ screens پر consistent ہوں۔
- Date pickers میں صحیح date محفوظ ہو؛ date formatting locale-aware اور internally consistent ہو۔
- Number/currency fields کے لیے numeric keyboard اور validation استعمال ہو۔
- Screen rotation، process restart یا navigation پر غیر محفوظ فارم data ضائع نہ ہو جہاں ممکن ہو۔
- کوئی placeholder button ایسا نہ ہو جو کام کرنے کا دعویٰ کرے مگر action نہ کرے۔
- Error messages واضح، مختصر اور اردو (پاکستان) میں جہاں ممکن ہو ہوں۔

## 19. Privacy اور Permissions

- ایپ کو offline بنیادی استعمال کے لیے contacts، SMS، call logs، location یا دوسری غیر ضروری permissions نہ چاہئیں۔
- Contacts خودکار طور پر read نہ کریں؛ صارف دستی entry کرے۔
- Files تک رسائی کے لیے Android system picker/Storage Access Framework استعمال کریں۔
- Internet permission صرف مستقبل میں Google Drive feature کی باقاعدہ منظوری کے بعد شامل کرنے پر غور ہو۔
- کوئی analytics/ads/tracking ابھی شامل نہ کریں۔
- Sensitive credentials کو debug logs یا exported reports میں شامل نہ کریں۔

## 20. Testing اور Acceptance Criteria

ہر اہم feature مکمل ہونے پر یہ checks کریں:

1. ایپ install ہو اور `com.awasigogera.business` package کے ساتھ launch ہو۔
2. Airplane mode میں app open، navigation، customer/vendor/stock entry اور sale save کام کریں۔
3. App force close/restart کے بعد SQLite data برقرار رہے۔
4. Sale کی قیمت، paid amount، profit اور customer due درست ہوں۔
5. From Stock sale سے stock availability درست کم ہو؛ Manual sale میں stock پر غلط اثر نہ پڑے۔
6. Customer/vendor transactions کے بعد balances درست ہوں۔
7. Expiry alerts صحیح dates اور configured alert window کے مطابق ہوں۔
8. Search، date filters، History اور Reports درست records دکھائیں۔
9. Local backup اور restore test ہوں؛ خراب/غلط backup سے موجودہ data ضائع نہ ہو۔
10. PDF/CSV/share میں حساس password شامل نہ ہو۔
11. چھوٹی اسکرین، keyboard visibility، scrolling، buttons، text contrast اور touch targets چیک ہوں۔
12. کوئی sample/demo financial data final release میں شامل نہ ہو۔
13. APK کی final install test کریں اور duplicate/extra APK artifacts بطور deliverable نہ دیں۔

## 21. Coding Workflow اور GitHub Rules

- تمام coding اور commits اسی repository کی `main` branch میں کریں، جب تک صارف الگ branch کی ہدایت نہ دے۔
- ہر session کے آغاز میں اس فائل اور موجودہ project structure کو پڑھیں۔
- پہلے موجودہ code inspect کریں؛ پھر محدود، قابلِ جانچ changes کریں۔
- موجودہ کام یا فائلیں بلاوجہ delete/overwrite نہ کریں۔
- ہر کام کے بعد compile/test کریں؛ ناکام build کو کامیاب قرار نہ دیں۔
- Commit messages واضح ہوں، مثلاً `Add SQLite customer module`۔
- Secrets، keystore، passwords، local machine paths، generated private backups یا real customer data GitHub پر commit نہ کریں۔
- `MASTER_COMMAND.md` اس پروجیکٹ کا source-of-truth specification ہے؛ نئی user-approved requirement شامل کرتے وقت پرانی متعلقہ requirements محفوظ رکھیں۔
- Screenshots سے غیر واضح features کے بارے میں خود سے قطعی دعویٰ نہ کریں؛ پہلے واضح ہدایت یا اصل reference حاصل کریں۔

## 22. Reference Screenshots سے معلوم شدہ اور ابھی غیر مصدقہ حصے

### Screenshots میں براہ راست نظر آنے والے حصے
- Golden/cream card-based layout کی نئی مطلوبہ direction (رنگ صارف کی نئی ہدایت کے مطابق Golden ہوں گے)۔
- Menu: Customers، Vendors، Stock، Expenses & Purchases، Reports، Settings۔
- Bottom tabs: Dashboard، Sale، History، Menu۔
- Dashboard کے چھ summary metrics، search، calendar، urgency sort اور expiry alerts۔
- New Sale کا From Stock/Manual switch اور sale fields میں سے دکھائے گئے fields۔
- History cards، sale amount، date، Sale ID، History/WhatsApp/Transaction/More actions۔
- History export controls: Print/PDF/Excel۔

### ابھی مکمل اصل اندرونی screenshots موصول نہیں ہوئیں
Customers، Vendors، Stock، Expenses & Purchases، Reports اور Settings کے اندرونی مکمل forms/screens، اور More/Transaction کے تمام sub-actions ابھی پوری طرح inspect نہیں کیے گئے۔ ان modules کے لیے اس فائل میں دی گئی بنیادی requirements ایک ابتدائی implementation baseline ہیں؛ نئی واضح user directions ملنے پر انہیں اسی فائل میں update کریں۔

## 23. آخری ہدف

ایک خوبصورت، صاف، مکمل Golden-themed، offline-first، کم سائز والی native Kotlin Android business management app بنائیں جو SQLite میں محفوظ data کے ساتھ قابلِ اعتماد Sales، Customers، Vendors، Stock، Expenses، Purchases، History، Transactions، Reports اور local backup/share فراہم کرے۔

**Final packaging rule کو ہر وقت یاد رکھیں: صرف ایک APK؛ کوئی AAB نہیں۔**


## 24. UI Reference Screenshots اور Golden Mockup — 2026-12-14

- Repository میں visual design reference شامل ہے: [docs/ui-reference-golden.svg](docs/ui-reference-golden.svg)۔
- یہ SVG کوڈ سے تیار کردہ scalable screen mockup ہے، جس میں Dashboard، New Sale، Sales History، Main Menu، Customer/Vendor form، اور Stock/Reports کے چھ بنیادی mobile screen layouts دکھائے گئے ہیں۔
- اسے اصل reference screenshots کا متبادل یا مکمل functional app نہ سمجھا جائے؛ یہ coding کے لیے layout/design guide ہے۔ اصل 15 screenshots میں نظر آنے والی معلومات اور fields کو بھی implementation کے دوران مدنظر رکھا جائے۔
- Golden theme لازمی ہے: warm gold/cream backgrounds، gold primary buttons، readable dark text، soft gold borders اور consistent rounded cards۔
- تمام screens سادہ، صاف، ہلکی اور کم پیچیدہ ہوں؛ صارف کی ہدایت کے مطابق غیر ضروری features، animations، heavy graphics یا غیر ضروری libraries شامل نہ کریں۔
- جہاں اصل screenshots میں کسی field/action کی تفصیل واضح نہ ہو وہاں اندازے سے پیچیدہ workflow نہ بنائیں؛ پہلے سادہ قابلِ استعمال implementation بنائیں اور ضرورت پڑنے پر صارف سے تصدیق لیں۔
- Original JPG screenshots اس commit میں الگ binary files کے طور پر شامل نہیں کیے گئے؛ اس کے بجائے قابلِ تدوین vector SVG design reference شامل کیا گیا ہے۔ اگر اصل JPG assets بعد میں repository میں شامل کرنے ہوں تو انہیں عام Git binary files کے طور پر Termux/Git کے ذریعے add/commit/push کیا جا سکتا ہے۔
- اس mockup میں دکھائے گئے تمام records صرف layout examples ہیں؛ final app میں sample financial data hard-code نہ کریں۔ حقیقی database خالی ہونے پر zero/empty state دکھائیں۔

**Reminder:** یہ UI reference، اس فائل کی باقی تمام requirements کے تابع ہے، خصوصاً package ID `com.awasigogera.business` اور final deliverable صرف ایک APK (AAB نہیں)۔


## 25. مکمل کوڈنگ، GitHub Push اور آخری APK Build کی شرط — 2026-12-14

### Development completion gate
- ایپ کی تمام مطلوبہ screens، navigation، forms، validations، business logic، local data persistence، calculations، history، dashboard summaries، stock/customer/vendor workflows، exports اور error/empty states مکمل implement کیے جائیں۔
- UI اور تمام controls کو حقیقی طور پر functional بنایا جائے؛ placeholder buttons، ادھورے screens، TODOs، dummy success messages یا صرف دکھاوے کے لیے موجود features قابلِ قبول نہیں۔
- مکمل implementation Kotlin/Android native UI اور programmatic drawing/layout کے ذریعے ہو۔ کسی PNG، JPG، WebP یا دوسری raster image asset کو UI، icons، splash، onboarding یا decorative element کے طور پر شامل نہ کیا جائے۔ ضرورت کے مطابق Android vector drawables، XML shapes، Canvas یا native text/icons استعمال کیے جا سکتے ہیں۔
- Golden theme، package ID `com.awasigogera.business`، سادہ/ہلکی UI اور باقی تمام سابقہ master-command requirements برقرار رہیں۔
- ہر مرحلے کا مکمل source code GitHub کی `main` branch پر commit/push کیا جائے۔ نامکمل یا placeholder implementation کو مکمل قرار نہ دیا جائے۔
- ہر feature کے بعد دستیاب build/lint/tests چلائیں اور errors درست کریں۔ اگر کسی ٹیسٹ یا device verification کو انجام دینا ممکن نہ ہو تو اسے صاف طور پر رپورٹ کریں؛ کامیابی کا جھوٹا دعویٰ نہ کریں۔

### APK صرف آخری مرحلے میں
- **APK build اس وقت تک شروع نہ کریں جب تک 100% مطلوبہ coding اور تمام source files کی آخری commit GitHub کی `main` branch پر push نہ ہو جائے۔**
- 100% completion کا مطلب master command میں درج تمام لازمی features implemented، integrated اور دستیاب verification کے مطابق checked ہوں؛ صرف code push ہو جانا completion نہیں ہے۔
- آخری مرحلے میں تازہ ترین `main` branch کو sync/checkout کر کے final verification کریں، پھر صرف ایک installable APK بنائیں۔
- کوئی AAB، اضافی APK variant، bundle یا غیر ضروری build artifact تیار نہ کریں۔ واحد final deliverable APK ہو۔
- APK build ناکام ہو تو پہلے وجہ درست کریں، دوبارہ verification کریں، پھر APK بنائیں۔
- آخری رپورٹ میں final commit SHA، verification/build status، APK کا درست repository/artifact path اور اگر کوئی باقی limitation ہو تو واضح لکھیں۔
- صارف کو پیش رفت کے دوران بتایا جائے کہ کون سے حصے مکمل اور push ہوئے ہیں؛ 100% coding اور آخری APK تیار ہونے سے پہلے ایپ کو مکمل نہ کہا جائے۔
