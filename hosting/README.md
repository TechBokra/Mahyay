# استضافة نسخة الويب (Firebase Hosting)

مجلد منفصل عن `firebase/` (قواعد Firestore) عمداً: النشر من هنا لا يملك إلا `hosting`، فلا يمس القواعد ولا البيانات.

- المشروع: `mahyay-445fd`، الخطة المجانية (Spark). الموقع الافتراضي `mahyay-445fd.web.app`، والنطاق المخطط `mahyay.tech-bokra.com`.
- `public/` تملؤه CI من `webApp/build/dist/wasmJs/productionExecutable` وقت النشر، ولا يُحفظ في git.
- **معاينة:** كل PR يُنشر على قناة معاينة مؤقتة (7 أيام) ويُكتب رابطها في الـ PR.
- **النشر الحي:** بعد موافقة صاحب المنتج فقط، بدفع النسخة المعتمدة إلى الفرع `release/web` (سجلّه هو سجل النشر الحي)، أو بوسم `web-live-YYYYMMDD-N`، أو من Actions ← «Web hosting» ← Run workflow بكتابة `live` (بعد دمج الملف في main).
- المفتاح: سر المستودع `FIREBASE_SERVICE_ACCOUNT_MAHYAY`، لحساب خدمة بدورين فقط: Firebase Hosting Admin وAPI Keys Viewer.
