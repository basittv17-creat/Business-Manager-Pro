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


## 26. Multi-User Login، Admin Panel، Employee Roles اور Cloud Sync — 2026-12-14

**یہ نئی user-approved requirement ہے اور سابقہ sections 3، 15، 16 اور 19 میں موجود “login/cloud sync ابھی شامل نہ کریں” والی پابندی کو اس feature کے لیے supersede کرتی ہے۔** باقی offline-first، Golden UI، package ID، security اور صرف ایک APK والی تمام شرائط برقرار رہیں گی۔

### 26.1 مطلوبہ استعمال اور App Distribution
- ایپ فی الحال صرف مالک اور اس کے مجاز ملازمین کے private/internal business use کے لیے ہے؛ Play Store یا کسی public app store پر upload کرنا مطلوب نہیں۔
- Android package ID لازماً `com.awasigogera.business` رہے۔
- App کے اندر multi-user authentication اور role-based access control (RBAC) نافذ کریں۔
- App کو public registration system نہ بنائیں؛ صرف Admin کے بنائے/منظور کیے ہوئے employee accounts داخل ہو سکیں۔
- Private distribution کا مطلب یہ نہیں کہ customer data یا login security کو کمزور کیا جا سکتا ہے؛ authentication، authorization، encryption اور backup لازمی رہیں گے۔

### 26.2 Menu اور Login Navigation
Menu/three-dots (⋮) میں کم از کم یہ options ہوں:
1. Language
2. Privacy Policy
3. About App
4. Admin Panel (صرف Admin role کو دکھائیں/کھولنے دیں)
5. Employee Login / Account (حالت کے مطابق Sign in، Account details یا Logout)

Menu item چھپانا اکیلا security نہیں ہے؛ ہر admin operation کو backend/database security rules میں بھی Admin role سے protect کریں۔

### 26.3 Authentication
- Employee پہلی مرتبہ اپنے منظور شدہ email/Gmail account سے sign in کرے۔
- Google account authentication ترجیحی طریقہ ہے؛ Google Identity/Credential Manager یا supported OAuth sign-in flow استعمال کریں۔ Google کا اصل Gmail password ایپ میں کبھی collect، transmit، log یا locally store نہ کریں۔
- اگر الگ email/password login منتخب کیا جائے تو Firebase Authentication جیسے معتبر provider کے ذریعے ہو؛ password خود implement یا plain text میں store نہ کریں۔
- Admin اور Employee دونوں کی identity ایک معتبر authentication provider سے verify ہو۔
- Successful first login کے بعد secure authentication session/token کو Android Keystore-backed storage میں محفوظ/managed رکھیں تاکہ عام app restart پر بار بار login نہ مانگا جائے۔
- Explicit Logout پر local auth session/token revoke/clear کریں؛ اگلی بار دوبارہ authentication ضروری ہو۔
- App reinstall، token expiry، account disabled یا security revocation کی صورت میں دوبارہ sign-in/reauthentication لازم ہو۔
- Offline mode میں پہلے سے authenticated user کو صرف اسی device پر محفوظ شدہ اور اس کے مجاز local data تک رسائی دیں؛ پہلی مرتبہ sign-in، نئے device sign-in، role changes اور server-side admin actions کے لیے internet ضروری ہو۔
- Offline login کو نئی identity verification یا revoked/disabled account کو bypass کرنے کا ذریعہ نہ بنائیں۔

### 26.4 Roles اور Access Control
کم از کم دو roles:
- **ADMIN:** مالک/منتظم؛ تمام مجاز ملازمین، customers، vendors، stock، sales، transactions، reports اور audit records دیکھ/منظم کر سکتا ہے۔
- **EMPLOYEE:** صرف اپنے account/assigned scope کے مطابق کام کرے؛ default طور پر اپنے بنائے یا اپنے assigned customers/sales/records دیکھ سکے۔ دوسرے ملازمین کے records، employee list، admin controls یا admin settings تک رسائی نہ ہو۔

تمام records میں مناسب `ownerUserId`، `createdByUserId`، `updatedByUserId` اور جہاں ضرورت ہو `assignedEmployeeId` محفوظ کریں۔ Queries اور security rules میں user scope نافذ ہو۔ Client-side UI filtering کافی نہیں؛ backend/cloud database security rules لازمی ہیں۔

### 26.5 Admin Panel
Admin panel میں:
- Total Employees، Active/Disabled Employees اور Total Customers summary۔
- Employees list: display name، verified email، role، account status، creation/last activity metadata۔
- Employee create/invite، activate، deactivate، role/assignment manage اور access revoke۔
- All Customers list؛ customer name، contact details، address اور متعلقہ business records۔
- Customer search/filter اور customer detail/history۔
- Admin کی طرف سے customer record edit؛ deletion صرف confirmation، audit log اور financial/data integrity rules کے ساتھ۔
- Employee-wise customer counts اور متعلقہ sales/transactions overview۔
- Sales، stock، vendor، payment/dues اور reports کے لیے role-authorized overview۔
- Admin changes کی audit history: actor، action، record type/ID، timestamp اور مناسب before/after summary۔
- Passwords، OAuth tokens یا دوسرے secrets کبھی Admin panel میں دکھائے نہ جائیں۔
- Admin کسی employee کا password دیکھ یا retrieve نہ کر سکے؛ صرف account reset/re-invite flow شروع کر سکے۔

### 26.6 Admin Bootstrap اور Account Provisioning
- پہلے Admin account کی شناخت محفوظ configuration سے verify ہو؛ کوئی default password، hard-coded secret یا hidden backdoor نہ ہو۔
- ابتدائی Admin email/identity کو project setup کے وقت explicit configuration کے ذریعے allowlist/role assignment دیا جائے۔ اصل Admin Gmail صارف سے حاصل کیے بغیر فرض یا hard-code نہ کریں۔
- عام Employee خود کو Admin نہیں بنا سکے۔
- Employee accounts صرف Admin invitation/approval کے بعد فعال ہوں۔
- Admin role assignment اور role changes صرف trusted backend/admin process سے ہوں؛ عام Android client کو اپنے لیے role claim لکھنے کی اجازت نہ ہو۔
- Setup documentation میں initial Admin bootstrap کے واضح، محفوظ steps شامل کریں۔

### 26.7 Cloud Sync اور Google Drive / Google Sheets
- Cloud sync نافذ کریں تاکہ مجاز devices کے درمیان approved business data sync ہو سکے۔
- تجویز کردہ بنیادی architecture: Firebase Authentication + Cloud Firestore (یا equivalent secure managed backend) بطور authenticated sync/data layer؛ Android SQLite مقامی offline cache رہے۔
- Google Sheets کو reporting/export/sync destination اور Google Drive کو backup/export destination کے طور پر integrate کریں، جہاں API/OAuth permissions اور free quotas اجازت دیں۔
- Sheets/Drive کو براہ راست public writable endpoint نہ بنائیں؛ ہر sync request کی user identity، role اور record ownership verify کریں۔
- Google APIs کے لیے minimum OAuth scopes استعمال کریں۔ Admin-owned central spreadsheet/Drive folder یا واضح طور پر authorized owner account استعمال کریں؛ ملازم کے ذاتی Drive میں کاروباری data خاموشی سے upload نہ کریں۔
- Admin کو central approved data اور employee-wise records دیکھنے کی سہولت ہو۔
- Sync status واضح دکھائیں: Synced، Pending، Offline، Failed؛ retry queue اور conflict resolution نافذ کریں۔
- ہر record کے لیے stable ID، updatedAt، updatedBy، version/sync metadata رکھیں تاکہ duplicate records یا overwrites سے بچا جا سکے۔
- Delete operations کے لیے tombstone/soft-delete یا equivalent sync-safe strategy استعمال کریں۔
- Passwords، license secrets اور OAuth tokens کو Google Sheets، plain text exports یا logs میں sync نہ کریں۔ انتہائی حساس credential fields کو یا تو cloud سے خارج رکھیں یا مناسب encryption کے ساتھ الگ secure handling کریں۔
- Cloud Firestore/backend کو primary shared multi-user data source بنائیں؛ Google Sheets کو بنیادی relational database یا security boundary نہ سمجھیں۔
- Google Drive/Sheets API quotas، account limits اور ممکنہ billing changes کی جانچ کریں۔ کسی service کو “ہمیشہ لامحدود مفت” قرار نہ دیں۔

### 26.8 Free Tier اور Cost Controls
- جہاں ممکن ہو Firebase/Google کے free quotas اور free APIs استعمال کریں۔
- استعمال شروع کرنے سے پہلے موجودہ pricing، quotas، authentication limits، Firestore reads/writes/storage اور Drive/Sheets API limits verify کریں۔
- Cloud Functions یا کسی ایسی integration کو لازمی نہ بنائیں جس کے لیے billing account/paid plan درکار ہو، جب تک صارف واضح منظوری نہ دے۔
- Free quota ختم ہونے یا billing درکار ہونے پر sync کو محفوظ طریقے سے روکیں/محدود کریں، واضح warning دکھائیں اور local offline data برقرار رکھیں؛ خفیہ charges یا خودکار paid upgrade نہ ہو۔
- App کو اس طرح design کریں کہ کم ملازمین اور محدود کاروباری records کے لیے کم cloud usage ہو؛ unnecessary polling اور repeated full-database sync سے گریز کریں۔

### 26.9 Data Privacy، Employee Monitoring اور Audit Policy
- ملازمین کو واضح بتایا جائے کہ business records اور متعلقہ account activity (مثلاً record create/edit/delete، sync اور login events) کاروباری انتظام اور security کے لیے record ہو سکتی ہے۔
- صرف کام سے متعلق ضروری audit metadata جمع کریں؛ خفیہ surveillance، ذاتی Gmail/Drive کی غیر متعلقہ نگرانی، contacts/SMS/location collection یا غیر ضروری device tracking نہ کریں۔
- Customer names، phone numbers، addresses اور financial records کو confidential business data سمجھیں۔
- Data in transit کے لیے HTTPS/TLS اور local sensitive data کے لیے Android Keystore-backed encryption استعمال کریں۔
- Admin access بھی authenticated، auditable اور least-privilege ہو۔
- Privacy Policy میں cloud sync، Google sign-in، data categories، purpose، retention، employee/admin access اور account removal/deactivation کے طریقے واضح لکھیں۔
- Logout پر session ختم ہو، مگر مقامی کاروباری database کو خاموشی سے delete نہ کریں؛ shared device کے لیے app lock/secure local profile اور account-scoped data protection نافذ کریں۔
- Account disable/revoke ہونے پر اگلی online verification پر access ختم ہو؛ offline cached data کے لیے مناسب expiry/lock policy نافذ کریں۔

### 26.10 Local SQLite اور Sync Integration
- Existing SQLite offline-first data model برقرار رکھیں، مگر authenticated user/employee IDs اور sync metadata کے لیے versioned migrations شامل کریں۔
- Local records کو user/tenant scope کے ساتھ محفوظ کریں؛ ایک device پر دوسرے employee کا account استعمال ہونے پر data leakage نہ ہو۔
- Background sync صرف مناسب Android WorkManager constraints کے ساتھ؛ network unavailable ہو تو local operations چلتے رہیں اور pending queue محفوظ رہے۔
- Conflict resolution واضح ہو؛ مالی transactions کو blind last-write-wins سے overwrite نہ کریں۔
- Admin edits، employee edits، deletion اور role changes تمام devices تک محفوظ انداز میں propagate ہوں۔
- Sync failure سے local data ضائع نہ ہو؛ retry، duplicate prevention اور integrity checks لازمی ہوں۔

### 26.11 Testing اور Acceptance Criteria
1. پہلی مرتبہ approved Google/email identity سے login کامیاب ہو۔
2. App restart پر valid session برقرار رہے اور بار بار password نہ مانگے۔
3. Explicit Logout کے بعد دوبارہ login لازم ہو۔
4. Employee خود کو Admin role نہ دے سکے۔
5. Employee Admin Panel، employee list یا دوسرے employees کے private records تک رسائی نہ کر سکے، چاہے وہ براہ راست screen/deep link یا API request کرے۔
6. Admin تمام authorized employees اور customers دیکھ اور مجاز edits کر سکے۔
7. Admin کی تبدیلی دوسرے authorized devices تک sync ہو۔
8. Offline customer/sale entry محفوظ ہو اور internet واپس آنے پر duplicate کے بغیر sync ہو۔
9. Disabled employee اگلی online authorization check پر block ہو۔
10. Sync conflict، duplicate request، network failure اور API quota error safely handle ہوں۔
11. Local database، cloud records، exports اور audit log میں passwords/tokens نہ آئیں۔
12. Google Sheets/Drive scopes اور permissions کم سے کم ہوں اور صرف منظور شدہ business data sync ہو۔
13. Free-tier limit/billing threshold کے حالات میں کوئی غیر منظور شدہ charge نہ ہو اور local data محفوظ رہے۔
14. Admin/Employee privacy notices اور account logout/deactivation flows test ہوں۔

### 26.12 Implementation Order
1. پہلے موجودہ project اور database کا audit کریں۔
2. Authentication provider اور secure Admin bootstrap design کریں۔
3. SQLite schema میں user ownership/sync migrations شامل کریں۔
4. Role-based backend security rules نافذ کریں؛ پھر UI screens بنائیں۔
5. Employee login/session/logout flow مکمل کریں۔
6. Admin panel، employee management اور customer overview بنائیں۔
7. Cloud sync اور offline conflict/retry logic نافذ کریں۔
8. Google Drive/Sheets integration کو minimum scopes اور quota checks کے ساتھ شامل کریں۔
9. Security، privacy، multi-account، offline/online اور role-isolation tests چلائیں۔
10. تمام source code اور documentation `main` branch پر push کریں۔

**Completion rule:** Login screen یا Admin UI دکھا دینا کافی نہیں۔ یہ feature اسی وقت مکمل سمجھا جائے گا جب authentication، server-side role enforcement، employee data isolation، admin CRUD، secure sync، logout/revocation اور مذکورہ tests عملی طور پر کام کریں۔

**APK restriction unchanged:** تمام مطلوبہ coding اور verification مکمل ہونے اور آخری source code `main` branch پر push ہونے کے بعد ہی صرف ایک final APK تیار کریں؛ کوئی AAB نہ بنائیں۔


## 27. Cloudflare Backend Migration — Business Manager Pro (2026-12-14)

**یہ سیکشن سابقہ Firebase backend کی منصوبہ بندی کو Business Manager Pro کے لیے supersede کرتا ہے۔** Firebase connector دستیاب نہ ہونے کی وجہ سے اس پروجیکٹ کا نیا cloud backend Cloudflare ہوگا۔ اس فیصلے کا اطلاق صرف اسی repository اور Business Manager Pro کے نئے الگ وسائل پر ہے۔ کسی دوسرے Cloudflare project، Worker، D1 database، KV namespace، R2 bucket یا موجودہ app کو پڑھنے کے علاوہ تبدیل، delete، rename یا overwrite نہ کریں۔

### 27.1 Isolated Cloudflare resources
- Dedicated D1 database: `business-manager-pro-prod` (created 2026-12-14, APAC primary).
- D1 database ID: `85194cf9-1be3-41ae-9f9e-da3a6c61924b`.
- Account: user's already connected Cloudflare account. Do not expose account credentials or tokens in source.
- Create a new dedicated Worker named `business-manager-pro-api`; bind only this dedicated D1 database using a binding such as `DB`.
- Never reuse or modify the existing `voting-poster-referrals` Worker or D1 database.
- Never create paid resources, enable billing, or upgrade plans without explicit approval. Respect current Cloudflare plan quotas and retain all local data if limits are reached.

### 27.2 First launch and authentication experience
- On first app launch with no valid local session, show a dedicated welcome/auth screen with **Sign Up**, **Log In**, and the three-dot overflow menu.
- Employee self-registration may create a PENDING account only; it must not grant access to business data until an Admin approves it or issues a valid invitation.
- Support email + app-specific password authentication. The user enters their Gmail address as an email identifier, but the password is a password created for this app—not their Google/Gmail account password. Never collect, transmit, or store a Google account password.
- Passwords must be salted and hashed using a modern password KDF (prefer Argon2id where supported; otherwise PBKDF2-HMAC-SHA-256 with a strong per-user random salt and calibrated work factor). Never store plaintext or reversible passwords.
- Google Sign-In may be offered as an optional identity provider only after Google OAuth client configuration and server-side ID-token verification are correctly configured. Do not treat an unverified client email as identity.
- Use short-lived access tokens, rotating/revocable refresh sessions, secure Android Keystore-backed local token storage, TLS only, rate limits, login throttling, and generic authentication errors.
- Explicit logout revokes the server session when online and clears local credentials. App restart should retain a valid session securely; no repeated login unless expired/revoked or user logs out.
- Email verification/password reset must not be claimed functional until a verified email delivery method is configured. Never reveal whether an email is registered in public auth responses.

### 27.3 Three-dot menu and Admin Panel
- Top app bar must include a three-dot overflow menu with Language, Privacy Policy, About, and Admin.
- Admin menu item opens a separate **Admin Login** flow. Admin access is never granted merely because a user knows or types an email address.
- First Admin identity must be explicitly supplied and confirmed by the owner, then bootstrapped securely through a one-time protected server-side setup process. Do not invent, hardcode, seed, or publish an Admin Gmail, password, token, or backdoor.
- Admin signs in using the app-specific password or a verified Google identity linked to the approved Admin account.
- Admin Panel: list employees, approve/invite, activate/deactivate, inspect their customer/record counts, open authorized employee workspaces, manage customers and business records, and inspect immutable/append-only audit events.
- Employee accounts must not see the Admin Panel or other employees' private data. Enforce this in Worker API authorization and SQL scoping, not merely by hiding UI buttons.
- All writes must validate organization membership, role, ownership, record version, and permitted action server-side.

### 27.4 Offline-first local storage and cloud synchronization
- SQLite remains the source for immediate local entry and offline work. Do not block customer, sales, expense, stock, or other permitted data entry because internet is unavailable.
- Every local record must have stable UUID, organization/user ownership, created/updated timestamps, sync state, and version metadata.
- Use a durable outbox/change queue with idempotency keys. Retry safely after connectivity returns; never duplicate financial transactions.
- Worker validates each operation and writes to D1 with transactional consistency. Keep audit log entries for create/update/delete, actor, target, action, timestamp, and relevant metadata (never secrets).
- Employee reads/writes are restricted to records assigned to that employee unless Admin explicitly grants broader scope. Admin can access all records in the organization.
- Conflicts must be detected by record version; never silently overwrite unsynced financial changes with last-write-wins. Keep a local recovery copy and offer a clear resolution flow.
- Deactivation/revocation blocks new online requests immediately after the next successful authorization check. Offline access has a short bounded grace period and must lock when it expires.
- Local data must remain intact on quota, network, server, or authentication errors. Do not auto-delete local records.

### 27.5 D1 schema and Worker API
- Dedicated D1 currently has initial tables: organizations, users, sessions, invitations, customers, audit_logs, and sync_changes, plus indexes and foreign-key relationships. Continue schema changes as numbered migrations committed in this repository.
- Add remaining business entities (vendors, stock, sales, expenses, purchases, payments/receipts, settings and sync cursors) with tenant and owner scoping, indexes, constraints, and migrations.
- Worker routes must include health/version, sign-up, login, refresh, logout, invitation/approval, employee management, customer CRUD, authorized record sync, audit retrieval, and admin overview.
- Validate all request bodies, sizes, IDs, dates, monetary values, pagination, and ownership. Use prepared/bound SQL parameters; no SQL string concatenation from user input.
- Store only password hashes and token hashes; do not log passwords, bearer tokens, refresh tokens, or sensitive customer/license credentials.
- Configure CORS narrowly for the app's actual clients; CORS is not authorization. Add abuse/rate limits to public auth endpoints.
- Use environment secrets for signing keys and OAuth client secrets; never commit secrets to GitHub or put them in Android BuildConfig. Rotate compromised secrets.

### 27.6 Privacy, quotas, and acceptance tests
- Provide clear privacy notice explaining account data, business contact information, employee/admin visibility, audit logging, sync, and account deactivation.
- Check Cloudflare current plan limits before deployment and monitor D1/Workers quotas. No automatic paid upgrade or charge. On quota errors, preserve local queue and explain sync is paused.
- Test: first-launch auth, sign-up pending state, approved employee login, Admin login, restart session, explicit logout, password hashing, rate limiting, disabled user, employee isolation, Admin overview/CRUD, audit log, offline entry, reconnect sync, idempotency, conflict handling, database migration, and no secret leakage.
- Test Worker and D1 in a development/test environment before production deployment. Do not populate real employee or customer data until security tests pass.
- Do not build APK until all required coding, Cloudflare Worker implementation, Android integration, security tests, build tests, and push to `main` are complete. Final deliverable remains exactly one APK; never build AAB.

### 27.7 Migration from existing Firebase-oriented code
- Audit and replace the existing Firebase/Firestore/Google sign-in implementation in the Android app and backend documentation with the Cloudflare Worker + D1 architecture described above.
- Remove Firebase-specific dependencies/configuration only after equivalent Cloudflare flows and tests are implemented and verified.
- Do not leave misleading Firebase setup instructions or UI messages after migration.
- Preserve all existing local SQLite business records and app functionality. Use versioned migrations and do not reset the database.


### 27.8 Implementation status — 2026-12-14
- Created dedicated production D1 database business-manager-pro-prod in APAC; ID 85194cf9-1be3-41ae-9f9e-da3a6c61924b.
- Provisioned initial D1 schema and organization row bmp-main.
- Added Worker source at backend/cloudflare-worker/src/index.js, Wrangler config, and baseline migration under backend/cloudflare-worker/migrations/0001_initial.sql.
- Deployed initial Worker business-manager-pro-api and enabled its workers.dev endpoint: https://business-manager-pro-api.votingpostermaker.workers.dev.
- No Admin account has been created. Bootstrap secret is not configured. Do not create or activate an Admin until the owner confirms the exact Admin email and the secure one-time setup procedure is ready.
- This is an initial backend foundation, not a completed or production-approved system. Android still contains Firebase-oriented code and must be migrated; complete all remaining endpoints, security hardening, automated tests, device integration, and end-to-end sync before real business data or final APK.

### 27.9 Owner-confirmed initial Admin identity — 2026-12-14
- Owner has explicitly supplied and confirmed this initial Admin email address: `basittv01@gmail.com`.
- This email is the intended initial Admin identity for Business Manager Pro. It is not proof of mailbox ownership by itself; verify ownership through the app's approved onboarding/verification process before granting Admin role.
- Do not ask for or store the Gmail account password. The Admin must create a separate Business Manager Pro app password during secure sign-up/onboarding.
- The Admin account has NOT yet been created or activated. The owner-confirmed email must be used only by the one-time protected bootstrap after the user has completed signup and the bootstrap secret is securely configured. No Admin credentials or bootstrap secret may be committed to GitHub.


### 27.10 Owner-selected temporary Admin app password — 2026-12-14

- The owner has explicitly selected a temporary initial password for the Business Manager Pro Admin login and supplied it in the ChatGPT conversation. This is an **app-specific Admin password**, not the Gmail account password.
- Admin email remains: `basittv01@gmail.com`.
- Security rule: do NOT copy the plaintext password into this repository, this master command, README, source code, Worker variables, D1 rows, logs, screenshots, CI configuration, or any GitHub commit. Do not echo it in tool output or final reports.
- During the secure one-time Admin bootstrap, accept the owner-selected temporary password only through a private, approved runtime secret/input mechanism that does not expose it in repository content, command history, logs, or public tool output. If the available environment has no safe private input mechanism, stop at this step and ask the owner to set the password directly through the secure Admin setup screen; do not invent a substitute or claim it was configured.
- The backend must immediately derive and store only a salted password hash using the approved password KDF. The plaintext must not be persisted or retrievable after the bootstrap request.
- Require the Admin to change this temporary password on first successful login. Implement an authenticated change-password screen/API with current-password verification, strong password validation, session rotation/revocation, and confirmation. Do not permit continued Admin access until the initial password change succeeds.
- Do not create or activate the Admin account until mailbox ownership verification and the protected one-time bootstrap are complete. The supplied email address alone is not proof of mailbox ownership.
- The owner must receive the safe steps to sign in and change the temporary password, but never receive or expose stored password hashes, tokens, or bootstrap secrets.
- This requirement supersedes any earlier assumption that the Admin must invent a new password during onboarding; the owner-selected temporary password is preferred if and only if it can be handled through the secure runtime flow above.

### 27.11 عملی پیش رفت — 2026-12-14

- Android سورس اب لاگ اِن اور سنک کے لیے مخصوص Cloudflare Worker اور D1 استعمال کرتا ہے۔ Firebase Auth اور Firestore کا سابقہ کوڈ اور انحصارات ہٹا دیے گئے ہیں۔ Google Drive اور Sheets کی مجاز برآمد الگ ہے۔
- مخصوص D1 پر `0002_security.sql` کی جدولیں موجود ہیں۔ جانچ کے وقت ڈیٹابیس میں کوئی Admin اکاؤنٹ موجود نہیں تھا۔ Worker کے پاس ڈیٹابیس اور ابتدائی Admin کی محفوظ ترتیب موجود ہے۔ حقیقی ای میل کے لیے منظور شدہ ارسال کنندہ اور `EMAIL` کی بائنڈنگ درکار ہیں۔
- Admin کی پہلی لاگ اِن کی پابندی ایپ دوبارہ کھولنے پر برقرار رہتی ہے۔ عارضی پاس ورڈ کی تبدیلی تک متعلقہ سرور سیشن سے کاروباری ریکارڈ اور Admin Panel بند رہتے ہیں۔ فراہم کنندہ جس تصدیقی کوڈ کو پہنچانے میں ناکام ہو، اسے دوبارہ استعمال نہیں کیا جا سکتا۔
- عارضی نیٹ ورک، سروس اور کوٹے کی رکاوٹ پر WorkManager زیرِ التوا تبدیلیوں کو SQLite میں رکھ کر مقررہ وقفے سے دوبارہ کوشش کرتا ہے۔ مالک کے حقیقی میل باکس، پروڈکشن لاگ اِن اور نجی سائننگ کی تصدیق آخری APK کی شرط ہے۔
- مالک کے پاس ارسال کنندہ ڈومین دستیاب نہیں۔ مالک نے تصدیقی کوڈ اور دعوت نامے بھیجنے کے لیے اپنے منظور شدہ Gmail اکاؤنٹ پر صرف `gmail.send` کی اجازت منظور کی ہے۔ Worker میں Gmail API کا راستہ موجود ہے۔ اسے فعال کرنے کے لیے متعلقہ Gmail اکاؤنٹ کی Google OAuth رضامندی اور مخصوص Worker میں نجی ترتیب درکار ہے۔


## 27.12 Owner-approved revised product, account, storage and testing requirements — 2026-12-14

**یہ سیکشن مالک کی تازہ ترین ہدایات ہے اور جہاں اس کا سابقہ Sections 2، 15، 16، 26 اور 27 سے اختلاف ہو وہاں یہی نئی ہدایات مقدم ہوں گی۔** پرانی ہدایات کو حذف نہ کریں؛ ان کی تاریخی موجودگی برقرار رہے، مگر implementation میں اس سیکشن کے مطابق کام ہو۔

### 27.12.1 پہلے مرحلے کا مقصد اور ادائیگی کی پابندی
- اس مرحلے کا مقصد ایک مکمل قابلِ استعمال Android ایپ بنانا ہے جسے مالک اپنے موبائل پر انسٹال کرکے حقیقی عملی ٹیسٹ کر سکے۔
- تمام مطلوبہ Kotlin coding، backend integration، database migrations، security، tests اور documentation مکمل کرکے GitHub کی `main` branch میں push کریں۔ اس کے بعد ہی ایک **testing APK** تیار کریں۔
- فی الحال Google Play Console، Play Store release، AAB، Play App Signing، production/release keystore یا مستقل release signing استعمال نہیں کرنی۔
- Testing APK کے لیے Android/Gradle کی عام **debug signing** یا GitHub Actions کی standard debug build استعمال کریں۔ Debug keystore یا اس کا password repository میں شامل نہ کریں۔ Play signing configuration یا production signing secrets نہ بنائیں۔
- صرف ایک APK بنائیں: `app/build/outputs/apk/debug/app-debug.apk` (یا workflow artifact میں اسی ایک APK کی واضح copy)۔ ایک سے زیادہ ABI/flavor/test APKs یا AAB نہ بنائیں۔
- APK build صرف اس وقت trigger ہو جب تمام required code changes `main` پر push ہو چکی ہوں اور automated checks کامیاب ہوں۔ اگر checks ناکام ہوں تو APK کو successful/ready ظاہر نہ کریں۔
- GitHub Actions workflow استعمال ہو سکتا ہے، بشرطیکہ وہ free-tier دستیاب منٹ/limits کے اندر رہے، کوئی paid runner یا paid service فعال نہ کرے، اور صرف ایک debug APK artifact upload کرے۔ Artifact download link اور expiry واضح بتائیں۔
- مالک APK کو اپنے Android فون پر install کرکے manual testing کرے گا۔ اس لیے پہلے مرحلے میں debug APK کو عام Android installation کے قابل رکھیں؛ Play Store installation یا Play certificate کی ضرورت نہیں۔
- Manual phone testing کے لیے واضح test checklist دیں اور مالک کی رپورٹ کے مطابق bugs درست کرکے دوبارہ `main` پر push کریں۔ ہر bug-fix کے بعد دوبارہ ایک واحد testing APK بن سکتی ہے۔ اسے ایک وقت میں ایک ہی موجودہ test artifact رکھیں۔
- بعد میں، مالک کی واضح منظوری کے بعد ہی release signing، Play App Signing یا Play Store distribution کی طرف جائیں۔

### 27.12.2 کوئی paid service یا غیر منظور شدہ خرچ نہیں
- پورا موجودہ implementation مفت دستیاب tools، مفت plan quotas اور Android کی built-in سہولتوں پر مبنی ہو۔
- کوئی paid email/SMS OTP provider، paid password-reset provider، paid database، paid hosting، paid CI runner، paid Google API quota، subscription یا billing فعال نہ کریں۔
- Cloudflare کے dedicated Worker اور D1 کے موجودہ مفت/موجودہ plan limits کے اندر کام کریں۔ Google APIs کے free quotas کی پابندی کریں۔
- Quota یا free-tier limit پوری ہو تو background sync روک کر pending changes مقامی SQLite میں محفوظ رکھیں؛ صارف کو صاف پیغام دیں۔ خودکار paid upgrade، billing enable یا کوئی charge ہرگز نہ کریں۔
- کسی لازمی step کے لیے payment یا billing درکار ہو تو اس step پر رکیں؛ مفت متبادل تلاش کریں اور مالک کی پیشگی اجازت کے بغیر کوئی خرچ نہ کریں۔
- موجودہ dedicated Cloudflare resources ہی استعمال ہوں؛ دوسرے Cloudflare projects یا resources کو تبدیل نہ کریں۔

### 27.12.3 پہلی اسکرین اور صارف کا اکاؤنٹ
- پہلی بار ایپ کھلنے پر، جب کوئی valid session نہ ہو، ایک صاف welcome/auth screen دکھائیں جس پر واضح **Log In** اور **Sign Up** بٹن ہوں۔
- اسی screen کے اوپر دائیں جانب تین ڈاٹس کا overflow menu لازماً ہو۔
- تین ڈاٹس میں کم از کم:
  1. Privacy Policy
  2. App Language
  3. Admin
  4. About (اختیاری مگر پہلے سے موجود ہو تو برقرار رکھیں)
- عام صارف کے لیے Sign Up میں Gmail address/email identifier اور **Business Manager Pro کا اپنا نیا app password** درج ہو۔ Log In میں وہی email اور app-specific password استعمال ہو۔
- **Gmail/Google account کا اصل password کبھی نہ مانگیں، نہ وصول کریں، نہ محفوظ کریں، نہ API کو بھیجیں۔** UI پر واضح لکھیں: “یہ آپ کا Business Manager Pro app password ہے، Gmail password نہیں۔”
- ایک Gmail address کو account identifier کے طور پر استعمال کرنا، Gmail password مانگنے کی اجازت نہیں دیتا۔
- Google account کی ملکیت ثابت کرنے اور Drive/Sheets اجازت لینے کے لیے Google Sign-In / OAuth consent استعمال کریں۔ OAuth Google کی اپنی محفوظ consent screen کے ذریعے ہو؛ app کبھی Google password field نہ دکھائے۔
- Google OAuth صرف اسی وقت فعال سمجھا جائے جب درست Android OAuth client configuration، package name، signing certificate fingerprints (debug کے لیے debug certificate)، ID-token verification اور required API scopes مکمل طور پر test ہوں۔ Placeholder client IDs یا غیر تصدیق شدہ email پر اعتماد نہ کریں۔
- Sign Up پر account بننے کے بعد user کو اپنے workspace میں لے جائیں؛ Admin approval اگر business access کے لیے لازم ہو تو pending state واضح دکھائیں۔ عام صارف کو Admin role کبھی نہ ملے۔
- Session کو Android Keystore-backed محفوظ storage میں رکھیں؛ app restart پر valid session بحال ہو۔ Logout پر session revoke/clear ہو، مگر مقامی business data خاموشی سے delete نہ ہو۔
- اگر Google account link نہیں ہوا تو واضح طور پر بتائیں کہ local/offline استعمال دستیاب ہے مگر اس account کے Drive/Sheets cloud backup/sync کے لیے Google account connect کرنا ضروری ہے۔

### 27.12.4 Password، recovery اور email delivery
- App password الگ credential ہے؛ اسے secure KDF کے ذریعے salted hash کی صورت میں محفوظ کریں۔
- فی الحال paid یا الگ email-delivery password-reset service مت بنائیں۔ Email OTP، SMS OTP، paid mail provider یا paid recovery workflow استعمال نہ کریں۔
- Forgot Password کا ایسا بٹن نہ دکھائیں جو حقیقت میں کام نہ کرتا ہو۔ اگر recovery screen رکھی جائے تو صرف Google Sign-In کے ذریعے اسی verified Google identity کی دوبارہ تصدیق کے بعد app password reset کی اجازت ہو؛ Gmail password ہرگز نہ مانگیں۔
- اگر Google identity دوبارہ verify نہ ہو سکے تو صاف بتائیں کہ account recovery اس وقت دستیاب نہیں؛ کوئی جعلی reset success نہ دکھائیں۔
- Signed-in user اپنا app password Settings/Account میں current app password اور نئے app password کے ذریعے تبدیل کر سکے۔
- Admin کے لیے بھی الگ app-specific password اور محفوظ recovery/owner-controlled bootstrap استعمال ہو؛ Gmail password یا plaintext password کسی جگہ نہ آئے۔
- Section 27.10 کا owner-selected temporary Admin password صرف اسی صورت استعمال کیا جا سکتا ہے جب اسے محفوظ private setup screen/runtime input سے داخل کیا جائے۔ اسے repository، source، Worker config، D1، logs یا CI میں نہ لکھیں۔ محفوظ input دستیاب نہ ہو تو owner خود protected Admin setup screen میں password مقرر کرے۔

### 27.12.5 ہر صارف کا اپنا Google Drive اور Google Sheets
- مالک کی تازہ ہدایت کے مطابق ہر صارف کا business data اس کے اپنے Google account کے تحت بننے والی Google Drive/Google Sheets files میں sync/backup ہو؛ تمام صارفین کا business data ایک مشترکہ owner Drive یا ایک مشترکہ spreadsheet میں نہ ملائیں۔
- ہر user Google OAuth کے ذریعے اپنے Google account کو الگ authorize کرے۔ Google account کا اصل password ایپ میں کبھی داخل نہ ہو۔
- کم سے کم OAuth scopes استعمال کریں؛ ترجیحاً صرف ایپ کی بنائی ہوئی فائلوں تک رسائی کے لیے `drive.file` اور متعلقہ Google Sheets scope۔ پورے Google Drive، Gmail inbox، contacts یا غیر متعلقہ فائلوں تک غیر ضروری رسائی نہ لیں۔
- ہر user کے Drive میں ایپ کا مخصوص folder اور اس user کی spreadsheet بنائیں۔ Spreadsheet میں متعلقہ business records کو واضح sheets/tabs میں منظم کریں، مثلاً Customers، Vendors، Stock، Sales، Expenses، Purchases، Transactions اور Settings، جہاں schema کے مطابق ضرورت ہو۔
- Drive/Sheets files کی ownership اسی Google account کے پاس رہے جس نے OAuth consent دیا ہے۔ کسی دوسرے user کی Drive یا spreadsheet میں write/read نہ ہو۔
- ہر user کی cloud file IDs کو اس کے authenticated account کے ساتھ محفوظ طور پر map کریں؛ file IDs کو صرف client-side values سمجھ کر authorization نہ کریں۔ API ہر operation میں user ownership verify کرے۔
- پہلی بار Google connect ہونے پر user کو واضح consent/permission اور data-sync explanation دکھائیں۔ Disconnect/revoke کا اختیار دیں؛ disconnect پر local data محفوظ رہے۔
- Google Sheets/Drive کو cloud backup/sync target سمجھیں؛ Android SQLite فوری local source رہے۔ Internet نہ ہو تو تمام supported business data entry، edit اور reports local طور پر کام کریں؛ pending changes محفوظ outbox میں رہیں اور internet واپس آنے پر اسی user کے Drive/Sheets میں sync ہوں۔
- Sync idempotent ہو، duplicate rows/transactions نہ بنیں، version/revision اور conflict detection ہو۔ مالی records پر blind last-write-wins نہ ہو۔ Conflict میں دونوں versions محفوظ رکھ کر user/admin کو واضح resolution دیں۔
- پہلی بار یا نئی device پر login کے بعد اسی user کے Drive/Sheets سے data restore/import کا محفوظ طریقہ ہو؛ local اور remote datasets کو merge کرنے سے پہلے ownership اور conflict checks ہوں۔
- Google API quota، access revoked، account removed یا network failure پر local SQLite data ضائع نہ ہو۔ Sync pending دکھائیں اور retry کریں۔
- Cloudflare Worker/D1 کو authentication، user/role status، invitations، sync coordination metadata اور audit events کے لیے استعمال کیا جا سکتا ہے؛ ہر user کے business records کی اصل cloud copy اس کے اپنے Drive/Sheets میں ہو۔ اگر Cloudflare پر کوئی business payload عارضی طور پر sync کے لیے رکھنا ناگزیر ہو تو صرف کم سے کم ضروری data، واضح retention اور per-user isolation کے ساتھ؛ اسے مشترکہ غیر محدود store نہ بنائیں۔
- Google Drive/Sheets integration کے بغیر بھی local/offline modules مکمل اور usable رہیں۔ OAuth setup مکمل نہ ہو تو fake “Synced” status نہ دکھائیں۔

### 27.12.6 Admin menu، Admin Login اور activity panel
- Welcome/Login/Sign Up screen کے تین ڈاٹس میں **Admin** ایک الگ menu item ہو۔
- Admin پر tap کرنے سے پہلے ایک چھوٹا submenu/action کھلے جس میں **Login** واضح طور پر دکھائی دے۔ Login پر tap کرنے کے بعد الگ Admin Login screen کھلے۔
- Admin Login عام employee login سے الگ UI/flow ہو؛ approved Admin email اور app-specific Admin password یا verified Google identity استعمال ہو۔
- Admin identity صرف owner-approved bootstrap سے بنے۔ موجودہ owner-confirmed Admin email `basittv01@gmail.com` ہے، مگر Google OAuth کے ذریعے mailbox ownership verify کیے بغیر Admin role نہ دیں۔
- Admin Panel میں کم از کم:
  - آج کی app activity اور recent activity timeline
  - Sign up/login/logout events
  - نئے، pending، approved، active اور disabled users
  - ہر employee کے sync status، last sync time اور pending changes count
  - employee-wise customer/record counts اور available operational summaries
  - invitations، approval، activation/deactivation
  - audit history: actor، action، target type/ID اور timestamp
  - authorized user/workspace details
- Admin کو activity دکھانے کے لیے audit events Cloudflare D1 میں کم سے کم metadata کے ساتھ محفوظ کیے جا سکتے ہیں؛ password، OAuth token، refresh token یا حساس credentials کبھی log نہ ہوں۔
- چونکہ business records ہر employee کے اپنے Google Drive میں ہیں، Admin کو ان کی Drive/Sheets کا content خودبخود نظر نہیں آئے گا۔ Admin صرف activity، account status، sync metadata اور وہ کاروباری records دیکھ سکتا ہے جنہیں user نے واضح طور پر Admin کے ساتھ share کیا ہو یا جن کے لیے الگ owner-approved access policy ہو۔ کسی user کے Google Drive میں خفیہ/غیر مجاز رسائی نہ بنائیں۔
- اگر مالک چاہے کہ Admin مکمل business records بھی دیکھ سکے تو اس کے لیے explicit consent اور Google Drive file-sharing design درکار ہوگا؛ اسے خاموشی سے نافذ نہ کریں۔
- Admin authorization صرف UI hide کرنے سے نہیں؛ Worker/API اور ہر data query پر server-side role checks لازمی ہیں۔
- Admin کی اپنی activity بھی audit log میں شامل ہو۔

### 27.12.7 Privacy، data separation اور account deletion
- Privacy Policy میں واضح لکھیں کہ user email identifier، app password hash، Google OAuth permissions، Drive/Sheets files، local business data، sync metadata اور Admin audit events کس مقصد کے لیے استعمال ہوتے ہیں۔
- کسی user کا Gmail inbox، personal Drive files، contacts، photos یا location scan نہ کریں۔
- ہر user کے local SQLite data، Google Drive folder اور spreadsheet کی ownership/isolation الگ ہو۔
- Account logout، disconnect، deactivation اور data deletion الگ الگ actions ہوں؛ کوئی action خاموشی سے دوسرے data کو delete نہ کرے۔
- User account delete کرنے سے پہلے واضح confirmation اور Drive files کے بارے میں انتخاب دیں؛ user کی واضح منظوری کے بغیر اس کے Drive data کو delete نہ کریں۔
- Admin audit log میں صرف ضرورت کے مطابق metadata رکھیں؛ sensitive data، passwords یا OAuth tokens کبھی شامل نہ ہوں۔

### 27.12.8 Implementation، test اور GitHub workflow
1. موجودہ `MASTER_COMMAND.md` مکمل پڑھیں اور اس سیکشن کو تمام متعلقہ سابقہ requirements کے ساتھ reconcile کریں۔
2. موجودہ Android source، Worker، D1 migrations اور Google OAuth/Drive/Sheets code کا audit کریں؛ repository کی موجودہ حقیقت کے مطابق کام کریں، فرضی completion نہ لکھیں۔
3. پرانے متضاد flows (مثلاً paid/email OTP password reset، Gmail password entry، shared business-data storage یا Play release signing) کو اس نئے requirement کے مطابق درست کریں۔ غیر متعلقہ features حذف نہ کریں۔
4. Login/Sign Up، Google OAuth linking، user-owned Drive/Sheets, local SQLite, offline queue, sync, Admin menu/login/panel اور audit trail مکمل کریں۔
5. Unit، integration، API، authorization، account-isolation، offline/online، duplicate prevention، conflict، Google API quota/revocation اور database migration tests چلائیں۔
6. Google OAuth کی حقیقی credentials/configuration نہ ہوں تو code کو درست طریقے سے configuration-ready رکھیں، مگر Google Drive/Sheets integration کو tested/complete قرار نہ دیں۔ Required owner setup واضح بتائیں؛ کسی placeholder سے fake success نہ دکھائیں۔
7. GitHub Actions میں صرف مفت standard runner پر test اور debug APK build workflow بنائیں/درست کریں۔ Workflow صرف `main` پر تمام required coding push اور checks پاس ہونے کے بعد ایک debug APK artifact بنائے۔ کوئی AAB task، release signing، paid runner یا secret upload نہیں۔
8. تمام مکمل اور tested source changes، migrations، workflow اور documentation کو `main` branch میں commit/push کریں۔ Temporary branch میں کام ہو تو مکمل تبدیلی merge کرکے verify کریں کہ `main` میں موجود ہے۔
9. آخری APK کا package ID `com.awasigogera.business`، version، file size، SHA-256 اور successful install/launch check درج کریں۔ APK واقعی بنے بغیر download link یا success claim نہ کریں۔
10. مالک کے فون پر manual test کے لیے مختصر test checklist دیں: install، sign up، login، app restart، offline customer/sale entry، online reconnect/sync، Drive/Sheets file ownership، Admin menu/login/activity، logout، data isolation اور backup/restore۔
11. مالک کے فون سے موصول ہونے والے test results کے مطابق fixes کریں، tests دوبارہ چلائیں اور ہر fix کو `main` پر push کریں۔
12. آخر میں واضح بتائیں کہ کون سے features حقیقی طور پر مکمل/tested ہیں، کون سے owner OAuth setup یا دستی mobile testing کے منتظر ہیں، اور APK debug-signed ہے نہ کہ Play Store release-signed۔

**Final acceptance:** ایپ کی پہلی screen پر Login/Sign Up اور تین ڈاٹس ہوں؛ Admin submenu سے الگ Login اور Admin Panel کھلے؛ ہر user کا local data offline کام کرے اور اسی user کے Google Drive/Sheets میں اس کی OAuth اجازت کے بعد sync ہو؛ Admin activity دیکھ سکے مگر دوسرے user کی private Drive کو بلا اجازت نہ کھول سکے؛ تمام تبدیلیاں `main` پر ہوں؛ اور اس کے بعد صرف ایک installable debug/testing APK تیار ہو۔ Play signing بعد کے مرحلے کے لیے مؤخر رہے۔


### 27.12.9 کام کے دوران غیر ضروری سوالات نہ کرنا
- Work/implementation agent پہلے سے موجود Master Command، repository، code، commits، Cloudflare configuration اور اس conversation میں دی گئی owner requirements کو خود پڑھ کر استعمال کرے؛ مالک سے وہی معلومات دوبارہ نہ پوچھے۔
- معمولی design، coding، architecture، test یا implementation فیصلوں کے لیے بار بار سوالات نہ کرے۔ محفوظ، مفت اور موجودہ requirements سے مطابقت رکھنے والا فیصلہ خود کرے اور اسے documentation میں درج کرے۔
- “کیا میں شروع کروں؟”، “کیا یہ feature بناؤں؟” یا پہلے سے منظور شدہ requirements کی دوبارہ تصدیق نہ مانگے۔ کام شروع کرکے آزادانہ طور پر مکمل کرے۔
- صرف اسی وقت مالک سے رابطہ کرے جب واقعی ایسی لازمی معلومات/اجازت درکار ہو جو repository یا دستیاب configuration سے حاصل نہ ہو، مثلاً Google OAuth کی owner-only client configuration/consent، کسی اکاؤنٹ کی حقیقی authorization، یا موبائل پر physical install/manual test کا نتیجہ۔
- ایسی رکاوٹ آنے پر باقی تمام آزاد اور محفوظ کام جاری رکھے؛ مکمل ہونے والے code کو `main` پر push کرے، blocker کی واضح فہرست دے، اور غیر مکمل feature کو مکمل ظاہر نہ کرے۔
- کوئی paid option، billing، Play release signing، نیا external service یا غیر متعلقہ Cloudflare resource استعمال کرنے سے پہلے مالک کی واضح منظوری لازمی ہے؛ منظوری نہ ہو تو مفت متبادل یا محفوظ طور پر disabled حالت اختیار کرے۔


## 27.13 مالک کی تازہ ہدایت — سادہ Read-only Admin Panel اور آخری Testing APK (2026-12-14)

یہ سیکشن Admin کے اختیارات اور ملازمین کے کاروباری ریکارڈ کی مجاز نگرانی کے بارے میں سابقہ Sections 26 اور 27.12 پر مقدم ہے۔ باقی کاروباری modules، Golden UI، native Kotlin، package ID، offline-first SQLite، security، Google account isolation اور مفت وسائل کی تمام غیر متصادم شرائط برقرار رہیں۔

### 27.13.1 Welcome screen اور صارف کے اکاؤنٹس
- پہلی screen پر Log In، Sign Up اور اوپر دائیں تین ڈاٹس ہوں؛ تین ڈاٹس کا menu Privacy Policy، App Language، About اور Admin دکھائے۔
- عام صارف اپنی Gmail address اور الگ Business Manager Pro app password سے محفوظ sign up/login کرے۔ Gmail یا Cloudflare dashboard کا حقیقی password ایپ میں کبھی نہ مانگیں۔
- valid session محفوظ طریقے سے بحال ہو؛ مجاز کاروباری data entry، SQLite اور offline queue کام کرتے رہیں۔ جہاں account verification/approval ضروری ہے اس کی درست حالت دکھائیں؛ جعلی login یا sync success نہ دکھائیں۔

### 27.13.2 Admin Login اور محدود Panel
- تین ڈاٹس > Admin > Login سے الگ Admin Login screen کھلے۔ ابتدائی Admin email وہی رہے جو Section 27.9 میں مالک نے مقرر کی ہے۔
- Admin کے لیے dedicated Cloudflare Worker/D1 پر app-specific credential ہو؛ Cloudflare dashboard یا Gmail کا password استعمال نہ ہو۔ Section 27.10 کا پہلے منتخب کردہ عارضی app password صرف protected private bootstrap میں مالک خود داخل کر سکتا ہے اگر محفوظ runtime input دستیاب نہ ہو۔ اسے کہیں commit، log، echo یا plaintext میں persist نہ کریں۔ صرف salted password hash محفوظ ہو؛ mailbox ownership verification کے بغیر Admin activation نہ ہو۔
- پہلے کامیاب Admin login پر محفوظ password change screen لازمی ہو؛ مالک خود password تبدیل کرے، email برقرار رہے، پرانے sessions revoke ہوں۔
- Admin Panel کا مقصد صرف تمام متعلقہ employee accounts کی فہرست اور ان کے مجاز کاروباری records دیکھ کر کام کی تصدیق کرنا ہے۔ Employee منتخب کریں، اس کے Customers، نام، فون، پتے، sales، vendors، stock، expenses، purchases، transactions/ledger اور دیگر app business records کی read-only list/detail، counts، search، date filters اور تازہ sync status دکھائیں۔
- Admin کو employee کے records edit/delete کرنے، password/token/license secrets دیکھنے، private Gmail/Drive content پڑھنے یا غیر ضروری administrative settings کی سہولت نہ دیں۔ سابقہ approve/invite/activate/deactivate controls اگر account provisioning کے لیے لازم ہوں تو محفوظ owner-only operational setup میں رکھیں، سادہ read-only Admin Panel میں نہیں؛ account lifecycle کو غیر محفوظ یا ناممکن نہ بنائیں۔
- Read-only پابندی محض UI نہیں: Worker پر Admin کے دوسرے employee کے workspace میں write/delete/export یا دیگر غیر منظور شدہ mutation requests مسترد کریں۔ معمول کے employee کو دوسرے employee کے records تک رسائی نہ ہو؛ Admin کا اپنا password change/logout محفوظ رہے۔ مجاز reads audit ہوں، audit میں حساس data نہ آئے۔

### 27.13.3 کاروباری ریکارڈ کی مجاز cloud visibility
- مالک نے واضح کیا ہے کہ ملازمین کے اسی app میں محفوظ business records کے مجاز read-only جائزے کے لیے Admin کو دستیابی چاہیے۔ پہلی registration/privacy policy پر ملازم کو واضح اطلاع دیں کہ app میں درج کاروباری names/addresses اور دیگر متعلقہ records authorized Admin دیکھ سکے گا؛ ذاتی Google content یا دوسری apps کا data شامل نہیں۔
- Dedicated Cloudflare Worker/D1 کے tenant/employee-scoped sync کو اس مجاز read-only کاروباری جائزے کے لیے استعمال کریں؛ صرف ضروری business fields sync ہوں، password اور license credentials وغیرہ local encrypted رہیں۔ اس نئے مقصد کے لیے محدود business-record cloud copy کی اجازت ہے، غیر متعلقہ data نہیں۔
- ہر صارف کی ذاتی Google Drive/Sheets کی الگ ownership اور authorized backup requirements Section 27.12 کے مطابق برقرار رہیں؛ Admin کو ان private files کا خودکار access نہ دیں۔ Google OAuth مکمل اور tested نہ ہو تو صاف unavailable دکھائیں؛ کوئی fake sync نہیں۔
- Offline unsynced records Admin کو تبھی نظر آئیں گے جب مجاز sync کامیاب ہو؛ Panel میں last sync/pending/stale حالت واضح ہو۔ موجودہ records یا queue ضائع نہ کریں۔

### 27.13.4 Completion اور APK
- MASTER_COMMAND.md شروع سے آخر تک پڑھیں، تمام متصادم پرانے تقاضوں کو تازہ منظور شدہ Sections کے مطابق reconcile کریں، حقیقی Android/Worker code، D1 migrations، UI اور tests مکمل کریں، صرف documentation update کو completion نہ کہیں۔
- Dedicated resources business-manager-pro-api اور business-manager-pro-prod (85194cf9-1be3-41ae-9f9e-da3a6c61924b) کے علاوہ کوئی Cloudflare resource تبدیل نہ کریں۔ کوئی paid plan، paid API، paid runner یا billing فعال نہ کریں؛ quotas پر local data محفوظ رکھیں۔
- Read-only Admin access، employee isolation، mailbox verification، password change/revocation، offline CRUD، reconnect، conflicts، duplicate prevention، migrations، Kotlin compilation/lint، backend tests اور install/launch کی حقیقی جانچ کریں۔
- مکمل اور verified code GitHub main پر push کریں۔ Section 27.12.1 کے مطابق صرف ایک installable debug/testing APK بنائیں، وہ بھی تمام مطلوبہ coding اور automated checks کامیاب ہونے کے بعد؛ کوئی AAB، Play publishing یا production signing نہیں۔ Package ID com.awasigogera.business برقرار رہے۔ APK کا حقیقی download link، version، size، SHA-256، commit SHA اور test status دیں۔
- اگر Google OAuth، private Admin bootstrap، email verification، device testing یا کوئی لازمی access دستیاب نہ ہو تو باقی آزاد code مکمل کریں؛ رکاوٹ صاف رپورٹ کریں، ادھورے feature یا build کو کامیاب نہ کہیں اور حتمی APK gate bypass نہ کریں۔

### 27.13.5 Sync اور سیشن کی مزید اصلاح — 2026-12-14
- Android میں renewed session کی مقامی expiry دوبارہ مقرر کی گئی ہے؛ password-change gate foreground اور manual sync پر بھی لاگو ہے۔ Admin کے لیے offline resume نہیں کھلتا، مجاز employee کی محدود offline مہلت برقرار ہے۔
- عارضی network/service/quota رکاوٹ پر WorkManager مستقل SQLite queue کو abandon نہیں کرتا؛ exponential backoff، الگ session work name اور resume پر pending retry استعمال ہوتا ہے۔ Global search میں address بھی شامل ہے۔
- نئے session regression checks سورس میں شامل ہیں؛ CI کا حقیقی نتیجہ الگ دیکھیں۔ حقیقی Google OAuth، محفوظ Admin activation، automatic Drive/Sheets backup/restore اور آخری APK ابھی مکمل ہونے کا دعویٰ نہیں۔

## 27.14 — مالک کی تازہ نجی ایپ ہدایات (2026-12-14)

- یہ ایپ صرف چند نجی ملازمین کے کاروباری data entry اور مالک کے read-only review کے لیے ہے، Play Store کے لیے نہیں۔ Google OAuth/Sign-In، Google Cloud Console اور Google Drive/Sheets integration اب مطلوب نہیں؛ SQLite، dedicated Cloudflare Worker/D1، encrypted local backups اور business exports برقرار ہیں۔ سابقہ Google OAuth/Drive سے متصادم شرائط اس سیکشن سے supersede ہیں۔
- محفوظ app-specific email/password authentication لازمی رہے تاکہ ملازم اپنے records تک محدود رہے اور Admin کے سوا کسی کو دوسرے employees کا data نہ ملے۔ Gmail اصل password نہ لیں۔
- نئے ملازمین خودکار ACTIVE ہوں؛ کوئی انفرادی Admin approval، invitation یا pending workflow لازم نہیں۔ نجی تقسیم کو محفوظ رکھنے کے لیے مالک ایک بار مشترکہ company registration code بنائے، صرف مجاز ملازمین کو دے؛ code rotation سے سابقہ accounts متاثر نہ ہوں۔ غیر مجاز registration بند ہو۔ Email ملازم کا identifier ہے، اس کے mailbox کی تصدیق کا جھوٹا دعویٰ نہ کریں۔
- Admin کے پہلے سے مقرر Gmail اور محفوظ one-time mailbox bootstrap کی شرط برقرار ہے۔ Google OAuth کے بجائے owner mailbox میں نجی طور پر بھیجا گیا ایک بار قابل استعمال verification code استعمال ہو۔ عارضی app password نجی screen میں خود مالک داخل کرے، پہلی login پر password change ضروری ہے۔
- Admin Panel ملازمین کے synchronized customer names، phones، addresses، sales، amounts اور دیگر business records read-only دکھائے۔ کسٹمر کے recorded sales count اور Sale سے متعلقہ کسٹمر کی تفصیل دکھائیں؛ یہ ریکارڈ حقیقی فروخت کی قطعی تصدیق نہیں، مالک خود جائزہ لے گا۔ مالک کی الگ access setup میں کمپنی کوڈ rotation اور ضرورت پر disable/enable ہو، کوئی routine approval نہیں۔
- Google dependency، غیر ضروری recovery UI اور Google-specific CI gate ہٹا دیں۔ پہلے automated checks اور حقیقی private auth backend configuration، پھر صرف ایک debug-signed testing APK؛ کوئی Play signing، AAB، paid service یا unrelated Cloudflare changes نہیں۔
- حقیقی Admin mailbox setup، production authentication، CI اور APK کی کامیابی صرف عملی ثبوت کے بعد رپورٹ کریں۔ پرانی migrations اور کاروباری data محفوظ رکھیں۔

### 27.14.1 عملی پیش رفت — 2026-12-14
- Private authentication، automatic ACTIVE employee enrollment، Google OAuth/Drive/Sheets removal اور Admin sale/customer linking کا سورس commit ecee8293abb985f52a3d6a42f3ef97207ba9dbf7 پر main میں موجود ہے۔ Worker کے SQLite اور Miniflare D1 checks GitHub Actions run 49324082998 میں کامیاب ہیں۔ اسی tested Worker source کی dedicated Cloudflare deployment ID 9c70ae9dd64f4012924e853c7092ef49 ہے؛ D1 اور سابقہ محفوظ bindings برقرار ہیں۔
- پہلے موبائل پر جانچ کے لیے ایک debug-signed APK بنانے کی مجاز CI درخواست اس commit کے [testing-apk] marker سے شروع ہوگی؛ build job تمام Android/backend checks اور deployed private-auth configuration پاس ہونے کے بعد ہی چلتا ہے۔ اصل APK، install، size اور SHA-256 کی کامیابی صرف Actions کے حقیقی نتیجے سے معلوم ہوگی۔
- Admin account ابھی نہیں بنا؛ مالک کے مقررہ mailbox میں one-time private verification code پہنچانا اور مالک کی نجی password entry باقی ہے۔ کوئی فرضی mailbox verification، production login یا APK success claim نہیں۔ کوئی paid service یا Play signing نہیں۔

## 27.15 — مالک کی تازہ ترین ہدایات: بغیر verification خودکار signup اور Cloudflare restore

- عام ملازمین email/name/app-specific password سے فوراً account بنائیں، کوئی company code، invitation، OTP، Google OAuth یا Admin approval نہیں۔ مالک نے open registration کا risk قبول کیا ہے؛ API پر rate limiting، reserved Admin email، individual isolation اور separate Admin Login برقرار رہیں۔
- Admin mailbox verification اور public bootstrap screen ختم۔ پہلے سے مقرر Admin email صرف owner-controlled Cloudflare D1 provisioning سے فعال ہو؛ کوئی شخص public signup یا صرف مالک کا email جان کر Admin نہیں بن سکتا۔ محفوظ private password entry، salted hash اور پہلی login پر password change برقرار رہیں۔ حقیقی password دستیاب نہ ہو تو Admin کی provisioning کو مکمل ظاہر نہ کریں۔ Testing APK کو Admin کے فعال ہونے کی وجہ سے نہ روکیں؛ source/automated checks اور deployed private auth ضروری ہیں۔
- SQLite offline-first اور dedicated D1 automatic sync/restore استعمال کریں۔ نئی device پر اسی email/password سے login پر پہلے سے synchronized کاروباری records، links اور settings خود واپس آئیں۔ Google Drive/Sheets ضروری نہیں کیونکہ D1 restore موجود ہے؛ مقامی backup برقرار۔ انٹرنیٹ پر کبھی نہ پہنچنے والا data اور local-only license secrets نئی device پر cloud سے واپس نہیں آ سکتے۔
- fresh-device restore، automatic signup، reserved owner email، wrong-role login، Admin read-only اور employee isolation کے regression tests شامل کریں۔ صرف ایک debug testing APK، Play signing یا paid services نہیں۔ حقیقی test/build/deployment evidence کے بغیر کامیابی نہ کہیں۔

### 27.15.1 عملی پیش رفت — 2026-12-14
- Open signup، automatic activation، public Admin bootstrap removal اور fresh-device restore regression tests commit be3ec05fb1df5b7847ca5e15fcb811424cce581c پر main میں موجود ہیں۔ Backend کے SQLite اور Miniflare D1 checks run 49325554049 میں کامیاب ہوئے۔ مخصوص Worker پر اسی سورس کی deployment ID 5b592772853a45438a6be62f8696cada ہے۔
- تازہ debug testing APK کی gated درخواست اس commit کے [testing-apk] marker سے شروع ہو گی۔ Android/backend checks اور live open-registration configuration پاس ہونا ضروری ہے؛ اصل APK، install، size اور SHA-256 صرف کامیاب Actions result سے رپورٹ کریں۔ کوئی release signing، AAB یا paid service نہیں۔
- Admin کے لیے کوئی OTP یا mailbox verification نہیں۔ مالک کا مقررہ account public signup کے لیے reserved ہے؛ پہلے سے منتخب app password کی محفوظ server-side provisioning باقی ہے۔ مالک کے نجی password کو حاصل یا ظاہر کیے بغیر اس کا account فعال ہونے کا دعویٰ نہ کریں۔

### 27.15.2 اصل کاروباری فیچرز اور Golden UI کا سورس آڈٹ — 2026-12-14
- موجودہ منظور شدہ ترتیب: فوری open employee signup (نام/email/app password)، کوئی OTP، mailbox verification، company code، approval یا Google OAuth نہیں؛ reserved Admin email، separate Admin Login، owner-only password provisioning، پہلی Admin login پر password change، read-only Admin review، dedicated D1 sync/restore، SQLite اور صرف ایک debug testing APK۔ سابقہ متصادم تقاضوں پر 27.15 مقدم ہے۔
- Sections 4–16 اور 22–24 کے مطابق Forms.kt، Views.kt، Model.kt، Store.kt، Exports.kt، MainActivity.kt، Account.kt، AdminPanel.kt، Cloud.kt اور Retry.kt کا source comparison کیا گیا۔ Dashboard کے چھ metrics، expiry alerts/calendar/sort/rows، چار bottom tabs، چھ کاروباری menu modules، manual/from-stock sale، customer/stock shortcuts، app/software، user ID، show/hide password، vendor/ref، cost/price/paid، activation/expiry، payment method، notes، profit/due اور Save & PDF موجود ہیں۔
- Customer name، phone، address، notes، CRUD، search، linked sales/history، due/payment ledger اور WhatsApp share موجود ہیں۔ Vendors، stock quantity/availability، expenses/purchases، transactions، reports/date filters، Print/PDF/CSV/share، currency، expiry days، encrypted local backup/restore بھی source میں موجود ہیں۔ Vendor form میں name/phone/notes موجود ہیں، الگ address field صرف customer کے لیے ہے۔ SQLite v3 میں consolidated typed entries، relations، indexes، integer currency، transaction/queue اور encrypted local license credentials ہیں۔
- Admin Panel employee list، customer/sales counts، customer name/phone/address، sale linkage، per-customer recorded sale count، filters اور last sync دکھاتا ہے۔ یہ self-reported entries ہیں، حقیقی فروخت کا آزاد ثبوت نہیں۔ D1/SQLite کے نئے device restore regression test اور existing session/retry tests موجود ہیں۔ Unsynced data اور local-only license credentials نئے device پر D1 سے recover نہیں ہوتے۔
- Golden palette اور native programmatic Views، cards، forms اور navigation موجود ہیں۔ docs/ui-reference-golden.svg میں چھ reference layouts ہیں۔ اصل 15 raster screenshots repository میں نہیں؛ screenshot-by-screenshot visual equivalence، physical mobile keyboard/rotation/layout اور end-to-end live account checks کو مکمل قرار نہ دیں۔ Language option صرف date locale بدلتا ہے، مکمل Urdu UI translation نہیں۔ موجودہ offline session کی مقامی مہلت محدود (30 minutes) ہے؛ نئی device/first login کے لیے internet ضروری ہے۔ محفوظ local backup اسی installation کی key سے وابستہ ہے۔
- Audited source commit abf5c3fb0bf1a1315f8401d830dd324b90030f88؛ CI run 49325883797 میں Android unit tests + lintDebug، release Kotlin compilation + lintRelease اور backend SQLite/Miniflare D1 checks کامیاب؛ emulator اور نئے APK کی حتمی حالت الگ run سے verify کریں۔ Owner password provisioning اور حقیقی production Admin login باقی ہیں۔ پرانی APK artifact نئی open-signup source سے مختلف ہو سکتی ہے؛ latest matching run کے installable artifact کے بغیر download/complete claim نہ کریں۔
- یہ documentation-only audit ہے؛ اس commit سے app source نہیں بدلتا۔ جاری APK CI کو دوبارہ شروع یا cancel کرنے سے بچانے کے لیے documentation commit پر skip-ci marker استعمال کیا جائے۔ باقی verification میں اصل mobile پر customer create/edit/delete, sale, offline entry, reconnect, new device restore, admin review, permissions اور UI visual checks کی حقیقی جانچ ضروری ہے۔

### 27.15.3 Admin credential setup کی محفوظ عملی ہدایت — 2026-12-14
- Admin email `basittv01@gmail.com` reserved ہے؛ Firebase نہیں، صرف مخصوص Cloudflare Worker `business-manager-pro-api` اور D1 `business-manager-pro-prod` استعمال ہوں۔ Worker کا `ADMIN_EMAIL` secret اور D1 کا واحد Admin record ایک ہی email سے match کریں۔
- مالک نے ایک عارضی app password گفتگو میں فراہم کیا ہے؛ اسے Master Command، GitHub، source، D1، Worker secret، environment variable، CI یا logs میں plaintext نہ لکھیں۔ محفوظ استعمال صرف مالک کے trusted PC پر `provision_admin.py` کے hidden `getpass` prompt سے ہو۔ کوئی password tool/chat کے ذریعے دوبارہ echo یا محفوظ نہ کیا جائے۔
- `provision_admin.py` میں Wrangler v4 global installation، authenticated `wrangler login`، reserved Worker email secret setup، exact Android/Worker two-stage PBKDF2 (600000 + 12000) hash اور dedicated D1 insert شامل ہیں۔ عارضی password کی کم از کم حد 8 حروف ہے کیونکہ یہ صرف first login کے لیے ہے؛ پہلی login پر ایپ 15–128 حروف اور کم از کم 7 distinct characters والا نیا password لازمی کرواتی ہے۔
- اسکرپٹ چلانے کے بعد Admin Login میں reserved email اور وہی عارضی app password استعمال کریں؛ کامیاب first login کے بعد فوراً نیا مضبوط password مقرر کریں۔ Gmail mailbox password استعمال نہ کریں۔ حقیقی successful login، password rotation اور Admin Panel access صرف مالک کے عملی ٹیسٹ کے بعد confirmed کہیں۔
### 27.15.4 فون سے one-time Admin setup
- مالک کے پاس PC نہ ہونے کی صورت میں reserved Admin email کے لیے app screen ⋮ > Admin > First-time Admin Setup مہیا کریں۔ Worker route POST /admin/bootstrap صرف مقررہ ADMIN_EMAIL، D1 میں پہلے سے موجود one-time challenge hash، challenge expiry، rate limit اور Admin uniqueness guard کے بعد account بنائے۔ Challenge کو کامیاب استعمال پر atomically حذف کریں۔
- Admin email basittv01@gmail.com ہے۔ App-specific temporary password صرف فون کی protected input field میں درج ہو؛ اسے GitHub، chat logs، Worker vars یا plaintext D1 میں نہ لکھیں۔ Password proof Android کے موجودہ PBKDF2 طریقے سے بنے، Worker دوسرا salted hash رکھے، Admin session must_change=1 ہو اور فوری force-change لازم ہو۔
- Setup code random 64-character lowercase hex ہو اور صرف dedicated Worker کے BOOTSTRAP_SECRET binding میں محفوظ ہو۔ Code مالک کو نجی طور پر دکھائیں؛ اسے final reply میں صرف ایک مرتبہ فراہم کریں۔ غلط code ناکام ہو؛ Admin کے بننے کے بعد unique Admin guard تمام دوبارہ bootstrap requests روکے۔ کوئی public Admin bootstrap یا Gmail verification نہیں۔
- Backend unit + Miniflare D1 tests میں غلط code، درست one-time code، دوبارہ استعمال، reserved email اور Admin uniqueness کے checks شامل ہوں۔ Dedicated Worker ہی update کریں؛ D1 کے موجودہ ریکارڈ نہ چھیڑیں۔ تمام checks کے بعد صرف ایک debug testing APK [testing-apk] marker سے بنائیں.
- موجودہ عملی رکاوٹ: ChatGPT کے ذریعے BOOTSTRAP_SECRET کو live Worker میں داخل کرنا ممکن نہیں ہوا؛ secret binding ابھی مالک کو Cloudflare Dashboard کے موبائل UI سے ایک مرتبہ بنانی ہوگی۔ اس کے بعد تازہ APK میں First-time Admin Setup، one-time code اور عارضی app password سے اکاؤنٹ بنے گا۔ اسے فعال ہونے سے پہلے کامیاب ظاہر نہ کریں۔

### 27.15.5 فون سے Admin Setup — build gate
- Dedicated Worker `ADMIN_EMAIL` reserved binding configured. `BOOTSTRAP_SECRET` must be set by owner in Cloudflare Dashboard as a Secret with the exact one-time 64-character code issued in the current private setup instructions. Never store the code or app password in GitHub or D1.
- Owner opens the new app build, selects Admin > First-time Admin Setup, enters reserved email, the one-time code and the temporary app-specific password. Worker creates the only Admin row in dedicated D1; first login immediately requires password rotation.
- Latest source commit cc4290949b89c1b4cd17b8c78735f87ed3699fa3 passed Android unit tests, debug lint, release Kotlin compile/lint, device checks and backend SQLite/Miniflare D1 tests. The APK job did not run because the push commit message lacked the required `[testing-apk]` marker. This documentation commit requests the single debug testing APK; do not claim delivery until the artifact is available.


### 27.15.6 Admin entry privacy and employee login clarity — 2026-12-15
- Admin access stays inside the top-right three-dot overflow. Do not show Admin Panel or Employee Access Setup as direct buttons in the normal employee/business Menu.
- Logged-out users may open the overflow's Admin submenu and see only the separate Admin Login. The one-time First-time Admin Setup option must not remain visible after the single reserved Admin account has been provisioned.
- Signed-in employees must not see an Admin menu item. Only a signed-in Admin may open the overflow's Admin submenu, which contains Admin Panel and Employee Access Setup. Server-side role checks remain mandatory; hiding controls is not authorization.
- Employee accounts use the main Sign Up / Log In flow and their Business Manager Pro app password, never the Admin Login flow or Gmail password. Preserve existing employee accounts and D1 records while diagnosing login failures.
- Do not claim employee login is fixed from account counts alone. Verify the actual login attempt and report its sanitized error; never request or expose passwords.

### 27.15.7 اسکرین شاٹ کی اجازت — 2026-12-15
- مالک کی واضح ہدایت کے مطابق پوری ایپ میں Android screenshot restriction ختم کریں۔ MainActivity سے FLAG_SECURE ہٹائیں؛ Login، کاروباری screens اور Admin screens پر معمول کی Android screen capture دستیاب ہو۔
- موجودہ password masking، session protection، server-side role authorization اور database isolation برقرار رہیں۔ حساس معلومات والے screenshots شیئر نہ کریں۔
- Welcome screen اور business dashboard کے regression tests میں FLAG_SECURE غیر فعال ہونے کی جانچ شامل کریں۔ تبدیلی main پر push کرکے موجودہ CI gates کے تحت واحد testing APK کی درخواست کریں؛ کامیابی صرف حقیقی CI نتیجے پر رپورٹ کریں۔

### 27.15.8 App password length — 2026-12-15
- مالک کی تازہ ہدایت: Admin اور employee کے نئے app password کی کم از کم حد 6 حروف، زیادہ سے زیادہ موجودہ 128 حروف؛ سابقہ 15 حروف اور 7 مختلف حروف کی شرط ختم۔ خالی یا control-character password قبول نہ کریں۔ طویل اور منفرد Admin password کی سفارش برقرار رکھیں۔
- Sign Up، Change Password اور temporary setup کی مقامی validation اور متعلقہ ہدایات ہم آہنگ ہوں۔ Password hashing، موجودہ accounts، server-side roles، rate limits، session revocation اور database isolation میں کوئی تبدیلی نہ کریں۔ پہلے سے موجود password کی تبدیلی یا recovery خودکار طور پر نہ ہو۔
- نئی validation کا regression test شامل کریں اور main پر gated testing APK کی درخواست دیں۔ بھولا ہوا Admin password صرف الگ محفوظ owner-authorized recovery سے تبدیل ہو؛ موجودہ records محفوظ رہیں۔

### 27.15.9 Android Google Password Manager / Autofill — 2026-12-15
- Implement Android Autofill Framework integration for app credentials without requesting Gmail/Google account passwords and without adding a Google sign-in dependency. Google Password Manager works when selected by the user as the device Autofill provider.
- Authentication email fields advertise username/email hints; existing login password fields advertise password hints; new signup/change-password fields advertise new-password hints; confirmation and one-time bootstrap-code fields remain excluded.
- Do not globally enable autofill for business data or stock/license password fields. Keep non-auth sensitive fields excluded from Autofill.
- On successful ordinary login, signup, and app-password change only, call AutofillManager.commit() while the credential form is still populated so the selected password manager may offer to save/update credentials. Never commit temporary bootstrap credentials or failed authentication attempts. Clear password EditTexts after the successful commit; keep password arrays zeroed after network use.
- Add Robolectric regression coverage for login/signup/change-password hints and excluded confirmation fields. Verify the save flow on a real Android device with Google Password Manager enabled; do not claim the system prompt appears in every environment because the selected Autofill provider controls that UI.

### 27.15.10 Admin Session برقرار رکھنا اور transient network outage — 2026-12-15
- Owner کی رپورٹ: Admin کا Login کامیاب ہونے کے بعد app resume/refresh پر کبھی Login screen واپس آ جاتی ہے۔ Cloudflare D1 میں Admin ACTIVE، must_change=0 اور ایک غیر منسوخ، expiry کے اندر refresh session کی تصدیق کی گئی؛ حالیہ audit میں login اور Admin overview دونوں موجود ہیں۔ یہ password/account creation failure نہیں۔
- اصل client defect: Cloud.resume() transient IOException، Cloudflare 429 یا 503 پر Admin کے لیے null دیتا تھا، جبکہ Activity null کو حقیقی logout سمجھ کر local session صاف کر دیتی تھی۔
- ابھی valid local session کی 30-minute grace window کے اندر transient network/availability/quota failure پر موجودہ email، admin role اور change state برقرار رکھیں۔ Session کو صرف حقیقی 401/403، revoked/expired session، password-change requirement یا local grace expiry پر ختم کریں۔
- Offline حالت میں Admin Panel/employee records/دیگر server-side Admin actions دستیاب نہ ہوں؛ overflow میں cloud.online gate برقرار رہے اور Worker ہر Admin request پر role/session دوبارہ validate کرے۔ Offline fallback کو server authorization نہ سمجھا جائے۔
- Integration test لازماً ثابت کرے: Admin session network outage میں برقرار رہے، cloud.online=false رہے، server Admin request network failure دے، اور network بحال ہونے پر session دوبارہ Worker سے verify/refresh ہو۔ موجودہ employee isolation، token rotation، logout اور revocation tests برقرار رہیں۔
- سابقہ Google Password Manager build failure بھی درست کریں: Android new-password hint کے لیے platform پر دستیاب literal "newPassword" استعمال کریں؛ کوئی غیر ضروری dependency شامل نہ کریں۔ Unit، lint، release compile، device/emulator checks اور صرف ایک testing APK کے تمام gates کامیاب ہونے سے پہلے APK کامیاب نہ کہیں۔

### 27.15.11 ملازمین کے لیے تین بنیادی بٹن والا آسان Workspace — 2026-12-15
- کامیاب Employee Login کے فوراً بعد landing screen پر صرف تین واضح بنیادی actions اسی ترتیب سے دکھائیں: **Create New Account**, **All Accounts**, **Dashboard**۔ Landing screen پر employee bottom navigation چھپی رہے تاکہ اضافی بٹن نظر نہ آئیں۔
- Create New Account سے موجودہ Customer form کھلے؛ یہ نیا business/customer account ہے، نیا employee authentication user نہیں۔ Name، phone، address، notes، Save، local SQLite، sync اور customer detail/history کے موجودہ رویے برقرار رکھیں۔
- All Accounts سے موجودہ Customer listing کھلے جس میں search، تمام customer records، detail، edit/delete اور linked sales/receipts/history محفوظ رہیں۔
- Dashboard سے موجودہ dashboard() ہی کھلے؛ موجودہ daily sales/profit، customer/vendor outstanding balances، expiry alerts، calendar، sort اور rows کے حسابات تبدیل نہ کریں۔ Reports، موجودہ date filters اور دوسرے موجودہ tools برقرار رہیں؛ کسی غیر موجود monthly metric کو فرضی طور پر ظاہر نہ کریں۔
- Landing screen سے action منتخب کرنے کے بعد Employee bottom navigation میں صرف یہی تین quick actions رہیں۔ Hardware Back سے employee landing screen پر واپس آئیں۔
- Existing Vendors، Stock، Expenses/Purchases، Reports، Settings اور Sync جیسے اضافی tools کو toolbar overflow کے **More Tools** میں قابلِ رسائی رکھیں؛ **My Account** کے ذریعے password change، sync اور logout دستیاب رہیں۔ Employee کو Admin Panel یا Admin login کا اختیار نہ دیں۔ Server-side role checks اور employee data isolation برقرار رکھیں۔
- Admin کا موجودہ Dashboard، چار-button navigation اور Admin Panel workflow تبدیل نہ کریں۔
- Robolectric regression test لازماً employee landing کے تین actions/order، hidden landing navigation، تین-button navigation، Dashboard کے موجودہ metrics، Customer form save، All Accounts میں محفوظ customer کی موجودگی اور Admin/employee separation کو verify کرے۔ تمام backend، unit، lint، release compile اور emulator gates کے بعد صرف ایک testing APK تیار کریں؛ حقیقی CI نتیجے کے بغیر کامیابی نہ بتائیں۔

### 27.15.12 خودکار محفوظ Sync، سرور Pending Alert، Pending Payments اور Existing Customer کی نئی خریداری — 2026-12-15
- Top toolbar کا Update بٹن صرف local screen refresh نہیں بلکہ authenticated bidirectional Cloudflare sync چلائے: پہلے durable SQLite outbox کے queued create/update/delete/settings operations idempotently push ہوں، پھر تازہ server revision pull ہو۔ کامیابی کے بعد ہی indicator نارمل ہو۔ Conflict میں موجودہ explicit recovery confirmation اور encrypted local recovery backup برقرار رہیں؛ remote snapshot خاموشی سے local pending data پر overwrite نہ کرے۔
- Pending outbox یا failed sync کی صورت میں Update بٹن واضح سرخ رہے؛ کامیاب sync اور صفر pending operations پر نارمل Gold حالت میں واپس آئے۔ Offline ہونے پر ہر نئی business entry، settings اور tombstone SQLite/outbox میں durable رہے۔ WorkManager connected-network retry جاری رکھے۔
- App foreground میں authenticated session کے ساتھ ہر 60 سیکنڈ بعد sync کی کوشش کرے؛ pause/background میں Handler timer روکیں اور Android WorkManager کے network-constrained durable retries استعمال کریں۔ Android OS background execution کو ایک منٹ کی guaranteed cadence نہ سمجھیں۔ App resume پر session verification اور pending retry برقرار رہے۔
- Worker میں authenticated /sync/status endpoint اور D1 migration 0004_sync_status.sql شامل ہو۔ ہر app installation اپنی pending queue count، local synced revision اور PENDING/SYNCED state رپورٹ کرے؛ server صرف authenticated account کے اپنے records قبول کرے۔ Admin overview میں reported pending counts/state اور آخری report دکھائیں۔ Offline device جب تک reconnect نہ کرے server کو اطلاع نہیں دے سکتا؛ local red warning اور SQLite queue برقرار رہیں گے۔
- Dashboard پر Pending Payments کھولنے سے صرف ایسے Customer accounts کی فہرست آئے جن کی تمام Sales کا مجموعی outstanding balance صفر سے زیادہ ہو؛ ہر نام کے ساتھ درست aggregated بقایا رقم، کل بقایا اور account detail link دکھائیں۔ Receipt کی ہر ادائیگی کے بعد بقایا دوبارہ حساب ہو۔
- Employee Create New Account پہلے searchable existing-customer selection دکھائے؛ موجودہ کسٹمر منتخب کرنے پر اسی کسٹمر کے لیے نیا Sale کھلے، جبکہ Create New Customer نیا profile بنائے۔ Employee More Tools > New Sale اور Customer detail کے Add Product / Sale سے بھی موجودہ کسٹمر کے لیے نیا Sale record بنایا جا سکے۔ Sale form میں searchable existing-customer selector ہو؛ انتخاب پر customer ID/party relation استعمال ہو، customer کا نام، فون اور ایڈریس دوبارہ درج نہ ہوں۔ اگر کسٹمر موجود نہ ہو تو Create New Customer سے profile بنا کر اسی Sale form میں واپس آئیں۔
- Sale form میں Purchase Date، Purchase Price اور Pending Payment واضح ہوں۔ Pending Payment صفر سمیت قبول ہو؛ خالی pending کو موجودہ کاروباری رویے کے مطابق مکمل رقم بقایا سمجھیں۔ Existing sale edit کرتے وقت پہلے سے درج Receipts کو دوبارہ شمار کرکے opening paid رقم درست calculate کریں؛ pending رقم purchase price minus existing receipts سے زیادہ نہ ہو۔ ہر نئی product sale الگ Sale entry ہو اور Customer profile/history کے تحت منسلک رہے۔
- Robolectric tests میں search selection، phone/address دوبارہ نہ مانگنا، Purchase Date/Price/Pending Payment، pending-payment aggregation، top indicator اور durable outbox count verify کریں۔ Worker SQLite/Miniflare tests میں /sync/status authorization، validation، pending-to-synced transition اور Admin overview warning verify کریں۔ Android unit/lint، release compile/lint، emulator checks، backend tests اور تازہ source کے gated single debug testing APK کے حقیقی نتائج کے بغیر کامیابی نہ بتائیں۔
- Worker migration اور endpoint کا GitHub main میں commit ہونا production D1/Worker deployment کے برابر نہیں۔ Owner کی واضح deployment منظوری اور migration application کے بغیر live Cloudflare production schema تبدیل نہ کریں۔

### 27.15.13 مستقل Customer Purchase History اور premium UI — 2026-12-15
- ایک customer profile کے ساتھ ہر نئی Sale الگ ID، تاریخ، قیمت، opening paid، notes اور متعلقہ receipts کے ساتھ محفوظ رہے۔ سابقہ sales overwrite نہ ہوں۔ ہر receipt صرف منتخب Sale کے bill ID پر لاگو ہو؛ partial/full payment کے بعد باقی sales کی رقم نہ بدلے۔ صفر بقایا پر Paid in full دکھائیں، history برقرار رکھیں۔ Customer total pending تمام linked sales کے حقیقی balances کا مجموعہ ہے۔
- Customer detail میں مجموعی خریداری، وصولی اور بقایا کے ساتھ تمام خریداریوں کے الگ cards، product/date/price/received/pending، ہر sale کا receive-payment اور transaction shortcut، اور receipt history دکھائیں۔ Pending Payments میں صرف مثبت balances اور unpaid purchases count دکھائیں۔
- Golden UI کو soft ivory، muted gold، rounded cards، readable spacing اور واضح button hierarchy سے بہتر کریں۔ Home کے تین بنیادی actions اور تمام سابقہ tools/security برقرار رکھیں۔
- Regression tests: دو sales ایک customer، الگ balances، partial/full receipts، overpayment rejection، SQLite reopen، UI payment shortcuts، اور Worker sync سے نئی device پر دونوں sales اور متعلقہ receipts restore۔ حقیقی CI کے بغیر APK یا live production testing کامیاب نہ بتائیں۔

### 27.15.14 Premium authentication UI — 2026-12-15
- Welcome, employee/admin login, signup and password-change UI کو existing gold/ivory theme میں واضح card layout اور readable text کے ساتھ بہتر کریں۔ Password visibility toggle default masked ہو؛ Google Password Manager hints اور successful-only save برقرار رہیں۔
- Valid submit پر circular indeterminate progress اور Signing in… دکھائیں، fields اور submit disable کریں، duplicate attempts روکیں، completion پر controls restore کریں۔ Workspace render ہونے کے بعد Login successful دکھائیں۔
- Invalid email format، missing password، network/timeout، server unavailable، quota اور credentials/account access failure کے واضح الگ پیغامات دکھائیں؛ 401/403 پر غلط email یا غلط password الگ سے فرض نہ کریں، account enumeration protection برقرار رکھیں۔ Failed login form قابل retry رہے۔
- Robolectric میں loading، disabled duplicate submit، invalid email، denied، timeout، server failure اور success navigation test کریں۔ Existing Build کو نئی push پر خودکار cancel نہ کریں (workflow cancel-in-progress=false)؛ testing APK gates برقرار رہیں۔ کوئی cloud production deployment یا paid service نہیں۔

### 27.15.15 مستقل نجی APK Signing — 2026-12-15
- مالک کی نئی ہدایت سابقہ debug-only شرط کو صرف نجی APK signing کے لیے تبدیل کرتی ہے۔ Package ID com.awasigogera.business برقرار رہے؛ Google Play Console، AAB، Play App Signing اور publishing بدستور ممنوع ہیں۔
- مستقل owner-controlled signing key کو repository، APK assets، logs یا chat میں ظاہر نہ کریں۔ مالک کے پاس encrypted keystore کا محفوظ backup ہونا ضروری ہے۔ GitHub Actions repository secrets BMP_KEYSTORE_B64, BMP_STORE_PASSWORD, BMP_KEY_ALIAS, BMP_KEY_PASSWORD اور repository variables BMP_CERT_SHA256, BMP_PRIVATE_SIGNING_ENABLED استعمال ہوں۔ Certificate fingerprint public metadata ہے، private key نہیں۔
- جب تک مالک secrets محفوظ طریقے سے configure نہ کرے اور BMP_PRIVATE_SIGNING_ENABLED=true نہ کرے، سابقہ debug testing mode برقرار ہے۔ Private mode enable ہونے کے بعد secrets missing یا fingerprint mismatch پر build fail ہو، debug fallback نہیں۔ Key صرف runner کے temporary file میں decode ہو، build کے بعد حذف ہو؛ APK artifact میں key شامل نہ ہو۔
- Private signing کے لیے ایک installable release-variant APK ہی بنے، Play release یا AAB نہیں۔ CI run number پر versionCode بڑھائیں، existing backend/unit/lint/emulator/install gates برقرار رکھیں۔ ہر private APK کا certificate fingerprint pin کریں۔
- پرانی ephemeral debug APK اور نئی private key کا certificate مختلف ہو تو Android in-place update قبول نہیں کرے گا۔ پہلی migration سے پہلے ہر account کا sync، مقامی backup/restore اور offline pending records محفوظ کرنا لازمی ہے؛ owner کے فون پر data safety verify ہونے سے پہلے uninstall/clear data نہ کریں۔ Existing build کو cancel نہ کریں۔ حقیقی key provisioning اور signed APK validation کے بغیر completion claim نہ کریں۔

### 27.15.16 مالک کی موجودہ PKCS12 Key سے نجی Signing — 2026-12-15
- مالک نے تمام چھ configuration names کو GitHub Actions Repository Secrets میں محفوظ کیا ہے؛ BMP_CERT_SHA256 اور BMP_PRIVATE_SIGNING_ENABLED بھی secrets context سے پڑھیں۔ Variables دوبارہ بنانے کی ضرورت نہیں۔ APK job میں private signing لازمی ہے؛ missing/disabled configuration پر fail closed، debug fallback نہیں۔
- اصل Awasigogera.keystore کو تبدیل، regenerate، rename، rotate یا دوبارہ export نہ کریں۔ Existing certificate کا public SHA-256 pin owner کے keytool output کے مطابق f8151d6305f29467b2ebd4f76fdf7fb22e2292d3dba67c1f8adeb5dd7dc76629 ہے۔ APK signature، secret fingerprint اور یہ public pin match ہونا لازم ہے۔ PKCS12 store type واضح رکھا جائے۔
- Gradle versionCode assignment کی سابقہ Value is null configuration error درست کریں۔ Private signing job میں Gradle cache disable، temporary keystore cleanup اور no configuration cache رکھیں۔ صرف final signed APK artifact، کوئی key artifact/log، AAB یا Play publishing نہیں۔ Existing cloud deployment اور data میں اس signing change کے تحت کوئی تبدیلی نہیں۔

### 27.15.17 خودکار App Version اور وسیع Android Compatibility — 2026-12-15
- ہر نئی private signed APK build کے لیے versionCode = GitHub workflow run number × 1000 + run attempt اور versionName = 1.0.run.attempt؛ نئی run پر ہمیشہ بڑا code، اسی run کی retry پر بھی attempt بڑھتا ہے۔ صرف تازہ ترین main کی successful APK تقسیم کریں؛ پرانی run دوبارہ چلانے سے نئی run کے مقابلے میں versionCode کم ہوسکتا ہے۔ Package ID، existing PKCS12 owner signing key، certificate pin اور database schema برقرار رکھیں۔ About میں installed version دکھائیں۔
- Minimum Android SDK 26 سے 23 (Android 6) تک وسیع کریں؛ compile/target SDK 35 فی الحال برقرار رکھیں تاکہ ہر build پر Android platform contract غیر ضروری نہ بدلے۔ Android 6/7 کے لیے Java time core library desugaring اور missing PBKDF2WithHmacSHA256 factory کا standard Bouncy Castle lightweight fallback؛ same UTF-8 salt، 600000 iterations، SHA-256 اور 256-bit proof، کوئی کمزور SHA1 fallback نہیں۔ Android Autofill API 26+ پر guard؛ Android 6/7 پر manual login برقرار۔ Android 5 یا کم کو support نہ بتائیں کیونکہ موجودہ encrypted AndroidKeyStore AES architecture API23+ ہے۔
- Regression test میں legacy/native password proof ASCII اور Unicode کے لیے byte-for-byte compare کریں۔ Gated signed APK کو API34 کے علاوہ API23 اور API37 emulator پر install اور welcome UI launch verify کریں؛ کامیابی سے پہلے artifact publish نہ کریں۔ تمام intermediate OS/OEM devices یا live login/sync کو خودکار smoke test کے برابر مکمل tested نہ بتائیں۔ Legacy OS security updates ختم ہونے کا risk برقرار ہے۔
- No AAB, Play Console, publishing, paid runner, signing key rotation or production Cloudflare mutation. Prior 0004 D1 migration and Worker deployment separately owner-authorized رہیں۔

### 27.15.18 Android 17 emulator SDK installation correction — 2026-12-15
- Run 49471277635: unit/backend checks, private APK signing with the pinned owner certificate, API34 install/launch and API23 install/welcome UI passed. Artifact not published because SDK Manager failed to find platforms;android-37 before the API37 emulator could start.
- Keep compile platform at API35, independently select system-image-api-level 37 in the emulator action (officially supported input). Retain mandatory API37 runtime test; do not skip or mark it successful if the image is unavailable. API23 and API37 use unique AVD names and verify actual runtime SDK against the requested API. Verify the actual app process rather than accepting unfiltered PID output.
- No change to signing keys, version increment, business data, server configuration or security. Rebuild only through existing gated single APK workflow. Report any remaining SDK/image error truthfully.

### 27.15.19 مستحکم Android emulator availability correction — 2026-12-15
- Run 49475410509 میں compile، private signing، API23 اور API34 install/launch، backend اور unit checks کامیاب تھے۔ API37 کے platform کی گزشتہ رکاوٹ حل ہوئی، مگر مستحکم system-images;android-37;google_apis;x86_64 موجود نہ ہونے سے emulator شروع نہیں ہوسکا۔
- سابقہ API37 لازمی gate کی جگہ API36 (Android 16) install/launch/welcome UI کو لازمی gate بنائیں؛ API23 اور API34 اور باقی tests برقرار رہیں۔ API37 stable image SDK Manager میں دستیاب ہو تو test لازماً چلائیں اور ناکامی پر artifact روکیں۔ غیر دستیابی پر Android 17 کو NOT TESTED لکھیں، کامیاب یا tested نہ بتائیں۔ SDK list command خود ناکام ہو تو build fail ہو۔ یہ تبدیلی infrastructure کی عدم دستیابی کے لیے ہے، app test کی ناکامی چھپانے کے لیے نہیں۔
- APK minSdk23، target/compile35، بڑھتے versionCode، certificate pin، اصل PKCS12 signing key اور تمام data/security rules برقرار ہیں۔ No Cloudflare changes, Play publishing, paid services or AAB.

### 27.15.20 Admin Login email privacy — 2026-12-15
- Remove the hard-coded administrator Gmail from the Android login entry point and ensure unauthenticated Admin Login always opens with empty editable email and empty masked app password. Do not prefill from another screen, restore saved form state, or offer Android Autofill on Admin Login. Owner manually enters their existing email and app password. Request no personalized IME learning on API26+. Employee Login/Sign Up autofill and authenticated password-change flows remain intact.
- Preserve existing administrator identity, role checks, password and server-side authentication; no account or Cloudflare mutation. Generic denied messages remain. Add UI regression for overflow Admin navigation, blank fields, manual normalized email submission, blank email rejection and reopen reset. Keep existing private signing, version increment and compatibility gates; build one APK after tests succeed.

### 27.15.21 الگ Admin Panel، Employee Account اور روزانہ ملازم کی سرگرمی — 2026-12-15
- ایک ہی Android app اور package برقرار رکھیں، مگر کامیاب Admin Login کے بعد عام employee sales dashboard نہ کھلے۔ Admin سیدھا الگ، read-only ADMIN PANEL میں داخل ہو؛ Admin کے لیے Sale، History، New Sale، خریداری یا employee کاروباری write controls نہ دکھائیں۔ Admin bottom navigation/employee quick actions hidden ہوں۔ Employee کا موجودہ تین-action landing اور اس کے کاروباری modules جوں کے توں رہیں۔
- Android OS کا اصل status bar system-owned ہے؛ role title اس کے فوراً نیچے app کے top toolbar میں نمایاں دکھائیں: Admin کے لیے ADMIN PANEL اور Employee کے لیے EMPLOYEE ACCOUNT۔ یہ عنوان login/session role سے set ہو، کسی hard-coded account email سے نہیں۔
- Admin Panel کھلتے ہی ترتیب یہ ہو: (1) سب سے پہلے تمام Employees کی فہرست، ہر ملازم کا display name/email، account status، customer/record/sales counts، آج کی sales، last sync، pending sync اور View records؛ (2) اس کے بعد الگ Admin Dashboard جس میں total/active employees، آج login کرنے والے، آج synced business work کرنے والے، آج login نہ کرنے والے active employees اور reported pending sync کا خلاصہ ہو؛ (3) Employee Working Today جس میں ہر ملازم کے synced create/update/delete activity، آج کی sales count/amount، login time اور sync caveat دکھے؛ (4) Today Login Employees کی الگ فہرست، successful login count اور آخری login وقت کے ساتھ۔
- روزانہ تاریخ Asia/Karachi (UTC+05:00) کے مطابق ہو۔ کامیاب login audit event کو login evidence، D1 میں synced create/update/delete audit events کو business work evidence، اور Sale record کی business date کو آج کی sales کے لیے استعمال کریں۔ sessions اور موجودہ sync_status سے صرف valid session/pending sync metadata دکھائیں؛ اسے live presence یا حقیقی physical attendance نہ کہیں۔
- اگر employee نے login کیا مگر کوئی business change sync نہیں کیا تو واضح لکھیں Logged in today • no synced business changes recorded۔ اگر login/activity event نہیں تو No successful login or synced work recorded today لکھیں، قطعی طور پر یہ دعویٰ نہ کریں کہ اس نے offline کام نہیں کیا۔ Pending sync ہو تو آج کی سرگرمی incomplete ہونے کی warning دکھائیں۔ Offline unsynced records Admin کو server تک پہنچنے سے پہلے نظر نہیں آ سکتے۔ UI میں یہ limitation واضح رکھیں؛ کسی ملازم کو بلا ثبوت absent/idle قرار نہ دیں۔
- Daily activity API صرف existing D1 audit_logs, records, sessions اور sync_status سے کم سے کم metadata نکالے۔ Password hashes، session/refresh tokens، license credentials، private Google/Drive content یا غیر متعلقہ ذاتی معلومات Admin کو کبھی نہ دیں۔ Admin کی read-only record review، server-side role enforcement، employee isolation اور audit logging برقرار رکھیں۔ نئی migration درکار نہ ہو تو بلا ضرورت D1 schema نہ بدلیں۔
- Android Robolectric tests میں Admin login landing، toolbar role title، hidden employee Sale/History/navigation، employee list-first order، summary/activity/login sections اور employee title/three-button flow verify کریں۔ Worker Node/SQLite/Miniflare tests میں Pakistan-local login counts، active session metadata، synced create/update/delete counts، today's sales totals، Admin-only access اور employee isolation verify کریں۔
- مکمل source، tests اور یہ section main پر push کریں۔ Worker source کی GitHub push خودبخود production deployment نہیں؛ موجودہ owner-approved پابندی کے تحت Cloudflare production Worker deploy یا D1 mutation الگ واضح اجازت کے بغیر نہ کریں۔ تمام CI gates کامیاب ہوں تو موجودہ policy کے مطابق صرف ایک private-signed testing APK بنے؛ کوئی AAB، Play Store publishing، paid service یا signing-key change نہیں۔

### 27.15.22 Employee Vendors Catalog، Inventory Quantity اور آسان Customer Plus Form — 2026-12-15
- Employee landing screen پر Vendors کا چوتھا واضح بٹن شامل کریں؛ موجودہ تین quick-navigation actions، Admin Panel اور role separation برقرار رہیں۔ More Tools سے بھی Vendors Catalog کھلے۔
- Vendors Catalog میں ہر product کا نام نمایاں، supplier/vendor name اور mobile چھوٹے متن میں، vendor purchase price، optional suggested selling price اور دستیاب quantity دکھائیں۔ اوپر Plus button، product/vendor/mobile search، Edit Product اور Vendor Profiles کی رسائی ہو۔
- Plus سے ایک مختصر فارم کھلے: Product Name لازمی؛ Vendor Name، Vendor Mobile Number، Gmail Address، Gmail Password، Vendor Price اور Quantity اختیاری ہوں؛ Quantity خالی ہو تو 1۔ Suggested Selling Price بھی اختیاری ہو۔ Vendor کے موجودہ profile کو منتخب یا اسی نام/موبائل/email سے reuse کیا جا سکے۔ Product record موجودہ Stock entry اور supplier موجودہ Vendor entry سے منسلک ہو؛ الگ نئی D1 schema migration نہ بنائیں۔
- Gmail Password صرف Android Keystore AES-GCM کے ذریعے local SQLite میں encrypted محفوظ ہو۔ یہ secret Cloudflare sync payload، Admin APIs، logs یا export میں شامل نہ ہو۔ Gmail Address غیر خفیہ metadata کے طور پر sync ہو سکتا ہے۔ UI واضح بتائے کہ password اسی device پر محفوظ ہے اور دوسرے devices پر sync نہیں ہوگا۔ کوئی Gmail password خودکار login یا Gmail access کے لیے استعمال نہ ہو۔
- موجودہ Vendor ledger میں خریداری کی قیمت × quantity سے vendor payable balance برقرار رہے۔ Product کی sale منتخب stock ID سے link ہو، ایک sale پر دستیاب quantity ایک کم ہو، پرانی sales اور receipts محفوظ رہیں، zero stock دوبارہ فروخت کے لیے دستیاب نہ ہو۔ Vendor price اور customer selling price الگ محفوظ ہوں؛ customer pending payment صرف متعلقہ sale پر لاگو ہو۔
- Create New Account پہلے existing customers کی searchable list دکھائے؛ ہر customer کے نام اور mobile کے ساتھ account select action ہو۔ اوپر واضح search field اور نیچے round Plus button ہو۔ Plus سے ایک ہی آسان form میں Customer Name، Mobile، optional Address، Product Name/Manual Product، Choose from Vendors، Vendor Price/Cost، Selling Price اور Pending Payment درج ہوں۔ Vendor product منتخب کرنے پر product name، supplier، mobile، purchase price اور available quantity خود ظاہر ہوں؛ Selling Price editable رہے۔ Save پر customer اور پہلی sale ایک SQLite transaction میں محفوظ ہوں؛ صرف customer profile بنانا بھی ممکن ہو۔ Existing customer منتخب کرنے پر نئی الگ Sale اسی customer کے ساتھ محفوظ ہو۔
- Robolectric tests میں چار employee home actions، Vendors search/add/edit، supplier linking، quantity decrement، unavailable/expired stock rejection، existing customer search، customer Plus، combined customer+sale save اور pending balance verify کریں۔ Store tests میں atomic rollback، vendor balance، encrypted Gmail password اور sync payload سے secret exclusion verify کریں۔ کوئی Worker production deployment، D1 migration، paid service، AAB یا Play Store publishing نہ ہو۔
- مکمل source، tests اور اس section کو main پر push کریں۔ GitHub CI کے حقیقی نتائج کے بغیر tests کامیاب قرار نہ دیں۔

### 27.15.23 Employee Home کو تین بنیادی بٹنوں تک آسان بنانا، مکمل Dashboard، Vendor Product Purchase اور Customer Sale/Copy Flow — 2026-12-15

**اہم execution order**
- سب سے پہلے اسی repository کی تازہ ترین `main` branch سے `MASTER_COMMAND.md` شروع سے آخر تک مکمل پڑھیں؛ اس section سمیت تمام سابقہ approved requirements، خاص طور پر Admin Panel، local encrypted Gmail secret، sync، data preservation، free-service restrictions اور testing/APK policy نافذ رہیں گی۔ پھر تازہ ترین main source، Android model/store، Worker/D1 schema، tests اور GitHub Actions workflow پڑھیں۔ کسی پرانے checkout یا پچھلے commit کو بنیاد نہ بنائیں۔
- موجودہ main پر آخری دیکھی گئی CI run **49498365580** میں backend jobs کامیاب مگر Android `:app:testDebugUnitTest` ناکام ہوا تھا: `ScreenTest.vendorCatalogAndCustomerPlusFlowUseSavedVendorStock` کو Robolectric میں `AndroidKeyStore not found` ملا۔ نئی UI coding سے پہلے اس baseline failure کی اصل وجہ حل کریں۔ Test-only injected deterministic AES key/Vault یا مناسب Robolectric test implementation استعمال کریں؛ production میں AndroidKeyStore AES-GCM کو کبھی disable، replace یا weaken نہ کریں۔ پہلے پرانے tests green کریں، پھر نئی تبدیلیاں شامل کریں۔
- یہ ایک UI/workflow redesign ہے، data reset یا feature deletion نہیں۔ موجودہ Admin Panel، Admin Login، employee isolation، existing customer/vendor/sale/stock/payment/receipt/expense/report records، offline SQLite، sync queue، audit، retry، Cloudflare security اور تمام منظور شدہ business rules برقرار رکھیں۔ پرانا business data migrate کریں؛ database delete/recreate یا destructive migration ممنوع ہے۔

**A. Employee Account کھلتے ہی صرف تین بنیادی choices**
- کامیاب Employee Login کے بعد initial Employee Home پر صرف تین واضح، خوبصورت اور آسان بٹن/cards ہوں، اسی ترتیب سے:
  1. **Customers**
  2. **Vendors**
  3. **Dashboard**
- موجودہ `Create New Account`، `All Accounts` اور duplicate/چوتھا `Vendors` home actions الگ الگ نہ دکھائیں۔ ان کی صلاحیتیں ختم نہ ہوں؛ Customers کے اندر customer list/search اور Plus کے ذریعے نیا customer بنے، جبکہ تمام سابقہ tools Dashboard میں دستیاب ہوں۔
- Employee screens پر پرانی bottom navigation row (Dashboard/Sale/History/Menu) اور toolbar کے اضافی Search/Update/More quick buttons کو چھپا کر صرف صاف role title `EMPLOYEE ACCOUNT` دکھائیں۔ Sync، global search، More/Account menu، settings، logout اور تمام متعلقہ actions Dashboard کے اندر واضح cards/sections سے قابل رسائی ہوں۔ Loading indicator برقرار رہے۔ Admin کا toolbar، Admin Panel اور Admin navigation پہلے جیسے محفوظ رہیں؛ Admin UI میں یہ Employee redesign لاگو نہ کریں۔
- Home سے Customers دبانے پر customer directory، Vendors دبانے پر vendor-product catalog، Dashboard دبانے پر مکمل business dashboard کھلے۔ Back navigation ہمیشہ Home/پچھلے صفحے پر درست واپس آئے۔

**B. Dashboard میں تمام سابقہ اور نئے functions**
- موجودہ Dashboard metrics، calendar/date filter، expiry alerts، pending payments، profit/sales/vendor due calculations اور reports حذف یا کم نہ کریں۔
- Dashboard کو مرکزی navigation hub بنائیں اور sections/cards شامل کریں تاکہ تمام سابقہ features وہاں سے دستیاب ہوں:
  - Customers: customer directory، add customer، all customer accounts، customer history/details۔
  - Vendors: vendor product catalog، vendor profiles/ledger۔
  - Sales: New Sale، Sales History، Pending Payments، customer receipts/receive payment۔
  - Inventory & Purchases: Stock، purchase records، Expenses، Vendor Payments، stock details۔
  - Reports: موجودہ تمام Sales، Profit & Loss، Customer Due، Vendor Due، Stock، Expenses اور Purchases reports۔
  - Settings & Account: currency/alert settings، existing global search، manual sync/update، sync status/pending/error details، account/profile/logout اور موجودہ authorized admin-access action۔
- Dashboard میں موجودہ metrics اور alerts کے اوپر/نیچے ترتیب صاف رکھیں۔ Buttons ایک ہی مقصد کے لیے duplicate نہ ہوں، labels عام صارف کے لیے آسان ہوں۔ ہر action اپنے موجودہ function/page کو کھولے، placeholder یا inert button نہ ہو۔
- اگر کوئی پرانا function پہلے صرف bottom navigation یا overflow سے کھلتا تھا تو اسے Dashboard میں مناسب section میں منتقل کریں؛ اس کا اصل implementation، permissions اور data behavior برقرار رکھیں۔

**C. Vendors — اصل میں Products/Stock کی فہرست**
- Vendors screen کا بنیادی مطلب vendor سے خریدی گئی products کی فہرست ہے؛ ہر product الگ stock/purchase entry ہے۔ موجودہ `Stock` اور `Vendor` data model/ledger کو reuse کریں، غیر ضروری parallel catalog نہ بنائیں۔
- Screen پر اوپر واضح search field ہو: `Search by product name, vendor name or number`۔ Search product title، vendor short name اور vendor mobile number تینوں پر کام کرے، case-insensitive ہو اور خالی search پر تمام entries دکھائے۔
- ہر product card میں:
  - Product name سب سے بڑا اور نمایاں۔
  - Available quantity واضح۔
  - Vendor کا مختصر نام اور mobile چھوٹے متن میں۔
  - Purchase date اور vendor purchase price واضح مگر ثانوی انداز میں۔
  - موجودہ vendor payable/paid status جہاں مناسب ہو۔
- Plus کا گول اور واضح بٹن list کے نیچے/آسان رسائی میں ہو۔ Plus دبانے پر اسی Vendors workflow میں Add Product form کھلے۔
- Form fields اسی ترتیب سے ہوں:
  1. Product Name — لازمی۔
  2. Vendor Name — اختیاری۔
  3. Vendor Mobile Number — اختیاری، سابقہ functionality برقرار۔
  4. Date of Buying / Purchase Date — date picker، default device کی آج کی local date، user اسے تبدیل کر سکے۔
  5. Purchase Price / Vendor Price — اختیاری؛ موجودہ currency اور decimal validation استعمال ہو۔
  6. Quantity — مثبت integer، default 1، maximum existing model limit کے مطابق۔
  7. Gmail Address — اختیاری۔
  8. Gmail Password — اختیاری، masked field اور show/hide control۔
  9. Note — آخری field، اختیاری۔
- Product Name کے علاوہ supplier/contact/date/price/Gmail/password/note اختیاری رہیں؛ date default آج اور quantity default 1 ہو۔ اگر Vendor Name/mobile فراہم ہوں تو موجودہ Vendor profile کو محفوظ طریقے سے reuse کریں یا ایک ہی profile بنائیں؛ duplicate profiles سے بچیں۔ Product کو درست Vendor ID سے link کریں۔ Gmail/password نہ ہونے پر بھی product save ہو سکے۔
- Save کے لیے واضح compact button اوپر دستیاب ہو اور form کے آخر میں گول Save action بھی ہو سکتا ہے، مگر دونوں ایک ہی validated save callback استعمال کریں تاکہ duplicate records نہ بنیں۔ Save کے دوران double tap روکیں۔ کامیابی/ناکامی کا واضح feedback دیں۔
- Existing Stock ledger کے مطابق purchase total = unit purchase price × quantity، paid/vendor due اور payment history درست رہیں۔ Vendor نام نہ ہو تو موجودہ vendorless-stock business rule کے مطابق entry handle کریں؛ vendor due غلطی سے create نہ کریں۔ Product edit کرتے وقت پہلے فروخت شدہ quantity، linked sales، purchase date اور payments محفوظ رہیں۔ Sold stock کو ایسا edit/delete نہ ہونے دیں جس سے historical ledger خراب ہو۔

**D. Customers — directory اور Plus**
- Customers بٹن ایک dedicated searchable directory کھولے۔ سب سے اوپر بڑا، rounded search bar ہو جس کا واضح hint ہو: `Search by customer name or mobile number`۔ نام یا مکمل/جزوی موبائل نمبر دونوں سے live filtering ہو۔
- فہرست میں ہر customer کا نام نمایاں اور mobile number چھوٹا/ثانوی دکھائیں؛ card دبانے سے اسی customer کا مکمل account/detail/history کھلے۔
- فہرست کے نیچے/آسان رسائی میں گول Plus button ہو۔ Plus دبانے پر نیا Customer/Sale form کھلے۔ Existing customer select کرنے پر اسی customer کے لیے نئی purchase/sale form کھلے؛ نیا duplicate customer خودکار طور پر نہ بنے۔
- Empty search، no customers، no match اور offline data کی مناسب واضح حالتیں دکھائیں۔ Existing customer records، IDs، phone numbers اور historical purchases ضائع نہ ہوں۔

**E. New Customer / Purchase form**
- Fields کی ترتیب:
  1. Customer Name — لازمی۔
  2. Customer Phone Number — optional/موجودہ validation کے مطابق۔
  3. Purchasing Date & Time — default اسی وقت کے Android device کی current local date اور time سے preselect ہو؛ date اور time دونوں user کے لیے editable ہوں۔ Future/past date کی validation موجودہ business policy کے مطابق ہو۔ صرف date دکھا کر time discard نہ کریں۔
  4. Selling Price — customer کو دی جانے والی قیمت؛ موجودہ currency اور decimal validation۔
  5. Note — اختیاری۔
  6. Product mode — دو واضح options: **Manual Product / Add Product Information** اور **Select Product**۔
- Manual Product میں user اپنی مرضی سے product name اور متعلقہ معلومات درج کر سکے، بغیر stock selection کے۔ Manual product sale کسی غیر موجود stock کو decrement نہ کرے۔
- Select Product میں اسی Vendor Catalog کے available، non-expired stock products کی scrollable list دکھائیں۔ ہر option میں product name، vendor short name، available quantity، purchase date اور vendor purchase price دکھائیں۔ Search بھی دستیاب ہو۔
- Product منتخب ہونے پر form میں product name، supplier/vendor، vendor purchase cost، purchase date، available quantity اور vendor Gmail metadata خود populate ہوں۔ Selling Price editable رہے؛ vendor purchase price خود سے بدل کر selling price نہ بنے۔ Vendor credentials form میں عام طور پر ظاہر نہ ہوں۔
- Stock سے sale کے لیے sold quantity کا واضح selector/input رکھیں، default 1، اور available quantity سے زیادہ منتخب نہ ہونے دیں۔ Save پر stock availability دوبارہ transaction کے اندر validate ہو؛ expired/zero/insufficient stock پر sale reject ہو۔ Sale کے بعد remaining quantity فوراً درست دکھے۔ Existing historical sales کے لیے `Book.left` اور quantity calculations کو backward-compatible رکھیں؛ اگر پہلے quantity ہر Sale record کے حساب سے گھٹتی تھی تو اب `sumOf(sale.qty)` کے مطابق کریں، پرانے records کا default qty=1 محفوظ رہے۔
- موجودہ Pending Payment/received payment workflow ضائع نہ ہو۔ اگر form میں payment status capture ہوتا ہے تو Selling Price کے ساتھ موجودہ Paid/Pending یا Amount Received field کو واضح انداز میں رکھیں؛ default اور balance calculation موجودہ business logic سے ہم آہنگ ہوں۔ Customer due، vendor due، gross profit، receipt اور payment records کی existing semantics تبدیل نہ ہوں۔
- New Customer اور اس کی پہلی Sale ایک SQLite transaction میں save ہوں؛ اگر validation/stock write ناکام ہو تو customer آدھا save نہ ہو۔ Existing customer کے لیے صرف اسی customer ID سے sale link ہو۔ Customer صرف profile بنانا چاہے اور product نہ دے تو موجودہ approved customer-only save behavior برقرار رکھا جا سکتا ہے۔
- Purchase date/time کو حقیقی طور پر persist اور sync کریں۔ Existing `date` field LocalDate parsing/validation کے لیے ہے؛ اسے ISO datetime میں تبدیل کرکے پرانا date parser نہ توڑیں۔ اگر موجودہ model میں time field نہیں تو dedicated optional `purchaseTime`/timestamp field شامل کریں، SQLite میں additive backward-compatible migration کریں اور ضرورت کے مطابق Worker/D1 schema/API/sync payload بھی version-safe انداز میں update کریں۔ پرانے records کے لیے وقت خالی یا واضح default رکھیں؛ جعلی historical time نہ بنائیں۔ Device local timezone استعمال کریں، hard-coded UTC یا Pakistan offset نہ لگائیں۔
- Save دبانے کے بعد صرف کامیاب atomic commit پر success dialog/pop-up دکھائیں: **Customer Saved Successfully** یا **Purchase Saved Successfully**۔ ناکامی پر success popup نہ دکھائیں؛ واضح قابلِ عمل error دکھائیں۔

**F. Save Success Popup اور explicit Copy Details**
- کامیاب customer purchase کے بعد واضح، readable success dialog کھلے جس میں success heading، customer name، product name، selected vendor، quantity، purchase date/time، selling price اور current pending/paid summary دکھے۔
- Dialog میں واضح **Copy Details** button ہو۔ یہ button دبانے پر clipboard میں share-ready text copy کرے۔ مثال کی ساخت:
  - `If you want to log in to [Product Name], use this email:`
  - `Email: [Vendor Gmail]`
  - `Password: [Vendor Password]`
  - اس کے بعد customer/product/purchase کی وہ معلومات جو صارف کو آگے بھیجنے کے لیے مفید ہوں۔
- Product کے Vendor سے Gmail/password حاصل کریں؛ کسی دوسرے vendor یا customer کے credentials ہرگز نہ اٹھائیں۔ Gmail/password دونوں خالی ہوں تو credentials section omit کریں؛ صرف email ہو تو password line میں جھوٹا/placeholder password نہ لکھیں؛ password اس device پر موجود نہ ہو تو واضح لکھیں `Password is not saved on this device`۔
- Copy خودکار نہ ہو؛ صرف user کے explicit Copy tap پر ہو۔ Password کو UI میں default masked رکھیں، customer list/history/dashboard میں کبھی plaintext نہ دکھائیں۔ Clipboard content میں secret صرف اسی explicit user action پر شامل ہو۔ Android 13+ پر clipboard ClipDescription میں `EXTRA_IS_SENSITIVE` flag لگائیں جہاں supported ہو؛ copy سے پہلے واضح رکھیں کہ یہ حساس معلومات clipboard میں آئیں گی اور user اسے صرف trusted recipient کو بھیجے۔ Password کو logcat، crash reports، analytics، notifications، screenshots، exports، Admin APIs یا Cloudflare sync میں شامل نہ کریں۔
- Copy action کے بعد success toast دکھائیں؛ dialog بند ہونے پر credentials کسی دوسرے screen state، saved instance state یا analytics میں نہ رکھیں۔ Clipboard Android کا shared OS surface ہے؛ app یہ guarantee نہ دے کہ دوسری apps اسے نہیں پڑھ سکتیں۔

**G. Credential security، sync اور privacy**
- Vendor Gmail Password موجودہ Android Keystore AES-GCM Vault کے ذریعے local SQLite میں encrypted رہے۔ Production key AndroidKeyStore سے ہی آئے؛ test key صرف unit/Robolectric injection میں ہو۔
- Password `Store.shared`، outbox JSON، sync payload، Cloudflare Worker، D1، Admin Panel، reports، CSV/export، backups، logs اور error text میں کبھی نہ جائے۔ Gmail Address کی sync صرف existing approved metadata policy کے مطابق ہو سکتی ہے؛ secret کی sync ممنوع ہے۔ دوسرے device پر secret موجود نہ ہو تو UI یہی واضح کرے۔
- Existing employee account isolation، role authorization، Admin read-only restrictions، offline functionality، conflict handling، sync queue، audit records اور encrypted local DB برقرار رہیں۔ Secret decrypt صرف اسی employee/device کے authorized explicit UI flow میں ہو۔
- Clipboard میں password copy کرنا user کی واضح کارروائی ہے؛ اسے Gmail میں login کرنے یا کسی بیرونی account تک خودکار رسائی کے لیے استعمال نہ کریں۔

**H. Automated tests اور quality gates**
- پہلے موجودہ failing CI baseline درست کریں: run 49498365580 میں Robolectric کا `AndroidKeyStore not found` test setup کا مسئلہ ہے۔ Production Vault کی security کم کیے بغیر injectable test Vault/key کے ذریعے deterministic tests چلائیں۔
- Android Robolectric/UI tests:
  - Employee Home پر صرف تین primary buttons اور درست ترتیب؛ old bottom navigation/toolbar quick actions hidden۔
  - Customers directory name/phone live search، list selection، Plus اور empty state۔
  - Vendors catalog product/vendor/mobile search، product details، purchase date/price/quantity، Plus، optional fields، edit behavior۔
  - Vendor Gmail/password local encryption اور `Store.payload()`/outbox میں secret exclusion۔
  - Manual Product اور Select Product دونوں flows؛ selected vendor details correct populate ہوں۔
  - Customer purchase date/time device-local default، editability، persistence اور backward-compatible old records۔
  - Selected stock quantity validation/decrement، zero/expired/insufficient stock rejection، vendor ledger due، customer pending/receipts اور profit calculations۔
  - Atomic customer+sale rollback، duplicate vendor/customer prevention جہاں matching rules apply ہوں، successful-save dialog اور Copy Details content/credential scoping۔
  - Dashboard میں تمام legacy actions موجود اور فعال؛ Admin Panel unchanged/read-only۔
- Store/model/Worker tests: schema migration from every supported old DB version، sync round-trip of purchase date/time, secret excluded from all network payloads, stock quantity math, transaction rollback, D1 validation and employee isolation.
- Run `:app:testDebugUnitTest`, `:app:lintDebug`, release compile/lint, backend npm tests، D1/Miniflare tests اور workflow کے تمام موجودہ gates۔ ہر test failure درست کریں؛ صرف compilation کو کامیاب test نہ کہیں۔ CI result اسی تازہ commit SHA سے verify کریں۔
- Existing approved workflow اگر successful full gates کے بعد ایک private-signed testing APK بناتا ہے تو صرف ایک latest installable APK artifact بنائیں؛ APK install/launch smoke tests کامیاب ہوں۔ کوئی AAB، Play Store publishing، paid service، نئی signing key، production credential change یا unrelated refactor نہیں۔
- Cloudflare Worker/D1 source changes اگر datetime sync کے لیے ناگزیر ہوں تو صرف repository میں versioned source/migration push کریں؛ production Worker deploy یا live D1 mutation الگ explicit owner approval کے بغیر نہ کریں۔
- تمام implementation، migration، tests اور اس section کی تبدیلیاں صرف latest `main` پر محفوظ طریقے سے commit/push کریں۔ Force push، unrelated commit overwrite، existing data reset یا tests کو skip/disable کرنا ممنوع ہے۔ آخر میں exact commit SHA، changed files، test results، CI run link، APK artifact status اور ہر unresolved limitation واضح رپورٹ کریں۔


### 27.15.25 صارف کی نئی ہدایت: Green Office Theme، System Dark Mode اور Native Vector App Icon — 2026-12-15

- یہ dated requirement صرف UI رنگوں اور launcher icon کے معاملے میں سابقہ Golden theme requirements کو supersede کرتی ہے؛ باقی تمام master-command requirements بدستور نافذ رہیں گی۔
- App کا نام **Business Manager Pro**، applicationId/package ID `com.awasigogera.business`، repository، branch، signing identity، database schema، Admin/Employee accounts، navigation، Cloudflare sync اور موجودہ business workflows تبدیل نہ ہوں۔
- Default/light appearance نرم، کم چمک والے office-style green palette پر ہو: pale green page، white cards، readable deep-green text، soft-green primary buttons، subtle green borders اور محدود semantic success/error colors۔
- Android کا system Light/Dark appearance خودکار طور پر follow ہو۔ System Dark Mode میں deep green-charcoal surfaces، روشن readable text، مناسب button/field contrast اور درست status/navigation bar icon contrast استعمال ہوں۔ App کو زبردستی Light یا Dark پر lock نہ کریں؛ system `uiMode` بدلنے پر تمام screens خودکار طور پر اپ ڈیٹ ہوں۔
- تمام screens، dialogs، authentication progress/feedback، form controls، plus buttons، balance labels، sync status اور native theme accents ایک centralized palette استعمال کریں۔ Gold/cream hard-coded legacy colors ختم ہوں۔
- Launcher icon مکمل طور پر native Android VectorDrawable/adaptive-icon XML سے بنایا جائے؛ کوئی PNG، JPG، WebP، external image یا نئی icon library شامل نہ کریں۔ API 26+ adaptive launcher icon اور API 23–25 legacy vector fallback دونوں فراہم ہوں۔
- Existing font scaling، display scaling، TalkBack/content descriptions اور Android accessibility settings کا احترام کریں؛ text size یا system accessibility behavior کو force/disable نہ کریں۔ رنگوں کو comfortable/low-glare appearance کے لیے منتخب کریں، آنکھوں کے نقصان سے مکمل تحفظ کا طبی دعویٰ نہ کریں۔
- Automated tests light/dark palette selection cover کریں؛ CI میں vector/adaptive icon resources کی compilation، API 23 fallback اور موجودہ Android device smoke tests برقرار رہیں۔
- صرف اس theme/icon تبدیلی کے لیے کوئی unrelated refactor، package rename، data reset، credential/signing change، production deployment یا APK/AAB build نہ کریں۔ تازہ ترین `main` پر non-force commit/push کریں اور اسی commit کے CI نتائج رپورٹ کریں۔


### 27.15.26 مالک کی منظوری: تازہ ترین Green Theme کوڈ کے لیے Private Signed APK — 2026-12-15

- مالک نے واضح طور پر موجودہ GitHub build کی جانچ اور کامیاب verification کے بعد اسی تازہ ترین Green Office Theme/System Dark Mode/Vector Icon source سے APK فراہم کرنے کی درخواست کی ہے۔
- بنیادی CI run `49515935565`، commit `2f2bcdb8527f9b19c8101c4b3f3efafa1e98ecbe` پر Unit Tests، Debug Lint، Release Compilation/Lint، Android Emulator Test، Backend Tests اور D1 Tests کامیاب ہونے کے بعد ہی APK workflow شروع ہو۔
- صرف ایک `Business-Manager-Pro.apk` تیار ہو؛ repository میں پہلے سے محفوظ owner-selected private signing secrets اور certificate fingerprint کی موجودہ workflow checks لازم ہیں۔ کوئی signing key/password ظاہر یا commit نہ ہو۔
- APK کا package ID `com.awasigogera.business`، signing certificate، database اور existing business data برقرار رہیں۔ APK install/launch اور API 23/34/36 compatibility checks مکمل ہونے اور artifact upload کامیاب ہونے کے بعد ہی download link دیں۔
- یہ owner authorization سابقہ صرف-theme-change کے لیے APK نہ بنانے والی ہدایت کو اس موجودہ APK request کی حد تک supersede کرتی ہے؛ AAB یا اضافی APK variants پھر بھی ممنوع ہیں۔
