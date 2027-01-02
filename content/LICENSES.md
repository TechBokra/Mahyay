# سجل تراخيص المحتوى

كل ملف أو نص مضمَّن في التطبيق له صف هنا: المصدر، والترخيص، والمؤلف، وما عدّلناه.
الحالة «مرشح» = لم يُضمَّن بعد.

## سجل المصادر

| الملف | المصدر | الترخيص والمعالجة |
| --- | --- | --- |
| `shared/ui/src/commonMain/composeResources/files/tafsir/mukhtasar-ar.jsonl` | [المختصر في التفسير — مركز تفسير للدراسات القرآنية](https://huggingface.co/datasets/tafsircenter/tafsir-mcp-data/tree/dbbfa77518a724a10e72d8d7fd48d2d36a50fa9e) (quran.db، جدول QuranTafseer، عمود Mukhtasarar) | [CC BY 4.0](https://creativecommons.org/licenses/by/4.0/)، والنسبة المطلوبة «Tafsir Center for Quranic Studies (https://tafsir.net)» ([بطاقة الحزمة](../docs/licenses/tafsircenter-README.md)). جُلب بسير `Tafsir fetch` (تشغيل 50506068646) من قاعدة بصمتها `10e61f61…cc27`، واستُخرج 6236 سجلاً إلى JSON Lines دون تعديل في النص. SHA-256 `1728a9c1…5527`. |
| `shared/ui/src/commonMain/composeResources/files/quran/surah-info.jsonl` | [بيانات السور — مركز تفسير للدراسات القرآنية](https://huggingface.co/datasets/tafsircenter/tafsir-mcp-data/tree/dbbfa77518a724a10e72d8d7fd48d2d36a50fa9e) (quran.db، جدول surah_stats، وعمود surahGoals من surah_content) | [CC BY 4.0](https://creativecommons.org/licenses/by/4.0/)، والنسبة «Tafsir Center for Quranic Studies (https://tafsir.net)». جُلب بسير `Tafsir fetch` (تشغيل 50527263565)، 114 سطراً دون تعديل في النص. SHA-256 `de0bf9e6…a49a`. |
| `shared/ui/src/commonMain/composeResources/files/quran/quran-uthmani.txt` | [Tanzil Quran Text (Uthmani 1.1)](https://tanzil.net/) — Copyright (C) 2007-2026 Tanzil Project | [CC BY 3.0](https://creativecommons.org/licenses/by/3.0/) مع [شروط Tanzil](https://tanzil.net/docs/Text_License): نسخ حرفي دون تعديل، وذكر المصدر ورابط tanzil.net، وإبقاء إشعار الحقوق. جُلب بسير `Content fetch` (تشغيل 50500550505) وبصمته SHA-256 `bf4f57b9…12c8` مثبتة في الاختبار. لم يُعدَّل. |
| `shared/ui/src/commonMain/composeResources/files/quran/quran-simple-clean.txt` | [Tanzil Quran Text (Simple Clean 1.1)](https://tanzil.net/) — Copyright (C) 2007-2026 Tanzil Project — `tanzil-simple-clean` | [CC BY 3.0](https://creativecommons.org/licenses/by/3.0/) مع [شروط Tanzil](https://tanzil.net/docs/Text_License): نسخ حرفي دون تعديل، وذكر المصدر ورابط tanzil.net، وإبقاء إشعار الحقوق. يُستعمل للبحث فقط (النتائج تُعرض بالنص العثماني). جُلب من tanzil.net (2026-12-26)، وبصمته SHA-256 `054b3d9f…6b49` مثبتة في الاختبار. لم يُعدَّل. |
| `shared/ui/src/commonMain/composeResources/files/quran/madani-lines.tsv` | [Digital Khatt (KFGQPC V2 1421H print) layout — QUL / Tarteel](https://qul.tarteel.ai/resources/mushaf-layout/digital-khatt-kfgqpc-v2-1421h-print-layout) (جدول pages، النسخة 1703837716) و[Digital Khatt V2 script — Word by word](https://qul.tarteel.ai/resources/quran-script/digital-khatt-v2-script-word-by-word) لربط أرقام الكلمات بمواضعها — `qul-madani-layout` | [CC BY 4.0](https://creativecommons.org/licenses/by/4.0/)، والنسبة «Quranic Universal Library (qul.tarteel.ai)». حُوّلت بداية كل سطر ونهايته إلى سورة:آية:كلمة بترقيم كلمات Tanzil بـ `tools/quran/build_madani_layout.py`، مع تحقق أن عدد كلمات كل آية مطابق (استثناء واحد موثّق: «إِلْ يَاسِينَ» 37:130 كلمة واحدة في QUL وكلمتان في Tanzil). لا نص من QUL في الملف. بصمة المصدرين SHA-256 `bca39e61…9728` و`c7f72b9b…775b`، والناتج `2e990f9a…b993` مثبت في الاختبار. |
| `shared/ui/src/commonMain/composeResources/files/quran/quran-marks.tsv` | [Tanzil Quran Text (Uthmani 1.1)](https://tanzil.net/) منزَّلاً بعلامات الوقف والسجدة والأرباع — `tanzil` | [CC BY 3.0](https://creativecommons.org/licenses/by/3.0/). استُخرجت العلامات ومواضعها بـ `tools/quran/build_marks.py` بعد التحقق أن النص بلا علاماته هو `quran-uthmani.txt` حرفاً بحرف. المصدر SHA-256 `f304ac6f…94bf`، والملف `73571649…a07e`. |
| `shared/ui/src/commonMain/composeResources/files/quran/shamarly-lines.tsv` | [shamarly-layout 0.1.0](https://github.com/HamzaFouad/shamarly-layout) (a59bd8d) — Tasmee — `shamarly-layout` | [CC BY 4.0](https://creativecommons.org/licenses/by/4.0/)، والنسبة «Shamarly page layout by Tasmee (tasmee.net), CC BY 4.0» مع الرابط. أرقام كلمات فقط، حُوّلت صيغتها بـ `tools/quran/build_shamarly_layout.py`. لا نص ولا صور ولا خط من المطبوع، والترخيص لا يعطي حقاً فيها ولا في الاسم. **تجريبية لم يراجعها بشر على المطبوع: لا تُرفع إلى Play قبل المراجعة.** SHA-256 `4323cf56…1c4e`. |
| `shared/ui/src/commonMain/composeResources/files/quran/mutashabihat.json` | [Mutashabihat ul Quran — QUL](https://qul.tarteel.ai/resources/mutashabihat/mutashabihat-ul-quran) — `qul-mutashabihat` | [CC BY 4.0](https://creativecommons.org/licenses/by/4.0/). مواضع الكلمات محوّلة إلى ترقيم Tanzil بـ `tools/quran/import_qul.py`؛ حُذفت 6 مواضع تتجاوز عدد كلمات آياتها في المصدر (48:10، 48:24، 10:31، 10:23، 4:33، 29:25) دون تخمين. لا نص من QUL. SHA-256 `1ea1c32b…ff56`. |
| `shared/ui/src/commonMain/composeResources/files/quran/similar-ayah.json` | [Similar Ayah — QUL](https://qul.tarteel.ai/resources/similar-ayah/similar-ayah) — `qul-similar-ayah` | [CC BY 4.0](https://creativecommons.org/licenses/by/4.0/). مواضع الكلمات ودرجات التشابه محوّلة إلى ترقيم Tanzil. لا نص من QUL. SHA-256 `ca9764c0…8cd2`. |
| `shared/ui/src/commonMain/composeResources/files/quran/topics-ar.json` | [Topics — QUL](https://qul.tarteel.ai/resources/ayah-topics/topics) — `qul-topics` | [CC BY 4.0](https://creativecommons.org/licenses/by/4.0/). الاسم العربي والآيات والأصل فقط؛ حُذفت الأوصاف الإنجليزية وروابط ويكيبيديا. للبحث بالموضوع في 2.1. SHA-256 `4eed478f…110b`. |
| `shared/ui/src/commonMain/composeResources/files/quran/qul-metadata.json` | [Quran metadata: Ruku، Manzil — QUL](https://qul.tarteel.ai/resources/quran-metadata) — `qul-metadata` | [CC BY 4.0](https://creativecommons.org/licenses/by/4.0/). بداية كل ركوع ومنزل ونهايته. SHA-256 `c24c78cb…e446`. |
| `shared/ui/src/commonMain/composeResources/files/tafsir/wajiz-ar.jsonl` | [الوجيز للواحدي — QUL](https://qul.tarteel.ai/resources/tafsir/al-wajiz-wahidi) — `qul-wajiz-wahidi` | ملكية عامة (حسب صفحة المورد في QUL). نُزعت وسوم HTML فقط، وأحيطت الألفاظ المقتبسة بشرطتين سفليتين كعلامة تنسيق كما في المختصر. 1510 آية معلَّق عليها؛ الباقي بلا تعليق في الوجيز. SHA-256 `9462b04c…4041`. |
| `shared/ui/src/commonMain/composeResources/drawable/mahyay_logo.png` | شعار مَحيّاي من مشروع 1.3.1 (`assets/images/mahyay-logo.png`) | ملك Tech Bokra. مصغّر إلى 256×256 دون تعديل آخر. |
| `shared/ui/src/commonMain/composeResources/drawable/ic_*.xml` | أيقونات خطية رُسمت لـ 2.0 | ملك Tech Bokra (رُسمت من الصفر، لا مأخوذة من أي مكتبة أو تطبيق). |
| `shared/ui/src/commonMain/kotlin/com/mahyay/shared/ui/common/Ornaments.kt` | زخرفة النجمة الثمانية وتدرّجات أوقات الصلاة، مرسومة بالكود لـ 2.0 | ملك Tech Bokra. شكل هندسي تقليدي رُسم من الصفر، ولا صور فيه. |
| `shared/ui/src/commonMain/composeResources/files/nawafil/nawafil.json` | قائمة النوافل من جمع Tech Bokra، وأدلتها من كتب السنة — `sunnah-books` | المتون في الملك العام. كل دليل بكتاب ورقم طوبق على متنه (2026-12-29). المعرّفات محفوظة لأن المكافأة `nawafil_<id>` مبنية عليها. ما يأتي من مجموعة `nawafil_items` لا يغيّر الدليل، ولا يدخل منه جديد بلا رقم. |
| `shared/ui/src/commonMain/composeResources/files/prayers/sunan.json` | السنن الرواتب وفضل الصلاة، من كتب السنة — `sunnah-books` | المتون في الملك العام. كل نص بكتاب ورقم طوبق على متنه (2026-12-29). راتبتا المغرب والعشاء صار دليلهما حديث ابن عمر (البخاري 937) لأن الدليلين القديمين لم يُعثر عليهما بلفظهما. بعدية الظهر من HadeethEnc رقم 3062. |
| `shared/ui/src/commonMain/composeResources/files/occasions/occasions-approved.json` | القائمة المعتمدة للمناسبات بعد مراجعة صاحب المنتج (2026-12-23، وثيقة المشروع `13-occasions-enrichment.md`) — `mahyay-occasions-approved` | 26 مناسبة لا تُعرض مباشرة، بل يضيفها المدير بنفسه من لوحة التحكم إلى مجموعة `occasions`. الآيات منقولة آلياً من `quran-uthmani.txt` (Tanzil، دون تعديل، بلا البسملة الملحقة بأول السورة). الأحاديث منقولة حرفياً من الموسوعة الحديثية (الدرر السنية) ومن HadeethEnc برقمها في البخاري ومسلم. للملاحم وصف تاريخي فقط بلا دليل، وتاريخها من «البداية والنهاية» والموسوعة التاريخية (الدرر)، وما اختُلف في يومه أُدخل بالشهر وحده. SHA-256 `74444e82…de4f`. |
| `shared/ui/src/commonMain/composeResources/font/amiri_quran.ttf` | [Amiri Quran 1.003](https://github.com/google/fonts/tree/ba5b6e57f9ba58c967fbe54dafb5eaa12fcc77c9/ofl/amiriquran) — The Amiri Quran Project Authors | [SIL OFL 1.1](../content/fonts/OFL-AmiriQuran.txt). أُعيدت تسمية الملف فقط لقيود أسماء موارد Compose، دون تعديل. SHA-256 `e2a47644…455c`. |
| `core/content/src/commonMain/resources/metadata/quran-index.json` | [Quran Metadata (ver 1.0)](https://tanzil.net/res/text/metadata/quran-data.js) — Copyright (C) 2008-2009 Tanzil.info — `tanzil-metadata` | ترويسة الملف «License: Creative Commons Attribution 3.0». [CC BY 3.0](https://creativecommons.org/licenses/by/3.0/) تسمح بالاستخدام التجاري مع النسبة. حُوّلت أعداد الآيات وبدايات الصفحات والأجزاء وأرباع الأحزاب ومواضع السجود إلى JSON دون أسماء أو نصوص أو تصنيفات. حُذفت حدود النهاية الاصطناعية. **حدود الصفحات (2026-12-23) من طبعة مجمع الملك فهد 1421هـ** بقرار صاحب المنتج: مستخرجة من `madani-lines.tsv` (QUL، CC BY 4.0، `qul-madani-layout`)، 36 صفحة تغيّرت حدودها عن فهرس Tanzil، وكل صفحة تبدأ بأول آية وتنتهي بآخرها. **الربع 106 (2027-01-02)** يبدأ بالحجر 49 لا 50: نجمته على 49 في نص Tanzil نفسه وفي quran.com وفي توزيع الشمرلي، والفهرس وحده يخالف. |
| `core/content/src/commonMain/resources/content/sources.json` | بيانات وصفية أعدّها فريق المشروع وفق [بحث M03](../docs/research/m03-content-sources.md) | سجل داخلي بلا نصوص من المصادر. [تنزيل](https://tanzil.net/docs/Text_License) للنقل الحرفي مع النسبة والإشعار، ودار الإفتاء بانتظار الإذن. لم يُحسم ق5. |

## الصوت

| الملف في التطبيق | المصدر | المؤلف | الترخيص | التعديل | الحالة |
| --- | --- | --- | --- | --- | --- |
| `res/raw/adhan_full_mahyay.ogg` (116.7 ث) و`res/raw/takbir.ogg` (0.0–8.1 ث منه) | تسجيل أصلي لـ مَحيّاي بصوت تامر الشافعي (صاحب المنتج)، 2026-12-28، واعتمد نسخته النهائية بنفسه | تامر الشافعي | ملك Tech Bokra، مُسجَّل باسم صاحب الصوت بطلبه | تخفيف ضوضاء، تقصير السكتات، نعومة أطراف الجمل، ضغط خفيف، صدى خفيف مولَّد بالكود، تطبيع −15.5 LUFS، أحادي، OGG Vorbis | مُضمَّن |
| `res/raw/adhan_full.ogg` (146.9 ث) | [Freesound #262229](https://freesound.org/s/262229) — Mosque Call for Prayer، مخيم صبرا، بيروت | The_Sound_Side | CC BY 4.0 | مرشّح ترددات منخفضة 110Hz، تخفيف ضوضاء (afftdn)، تطبيع −16 LUFS، أحادي، OGG Vorbis | مُضمَّن |
| `res/raw/adhan_full_cairo.ogg` (222.2 ث، من 89.8 إلى 312 ث في الأصل: المؤذن القريب فقط) | [Freesound #511003](https://freesound.org/people/3bagbrew/sounds/511003/) — أذان المساء من سطح مقهى في خان الخليلي، القاهرة | 3bagbrew | CC0 | قص البداية والنهاية، مرشّح 120Hz–9kHz، تخفيف ضوضاء (afftdn)، بوابة لخفض الأصوات البعيدة 12 dB بين الجمل، تطبيع −16 LUFS بمرورين، أحادي، OGG Vorbis | مُضمَّن، أذان كامل بديل |

## المكتبات

| المكتبة | الترخيص | الاستخدام |
| --- | --- | --- |
| [adhan-kotlin](https://github.com/batoulapps/adhan-kotlin) (adhan2 0.0.6) | MIT | حساب المواقيت والقبلة |
| [Compose Multiplatform](https://github.com/JetBrains/compose-multiplatform) 1.9.3 | Apache 2.0 | الواجهة المشتركة لأندرويد والويب |
| [@js-joda/timezone](https://github.com/js-joda/js-joda) | BSD-3-Clause | المناطق الزمنية في نسخة الويب |

## الخطوط

| الملف | المصدر | الترخيص | ملاحظات |
| --- | --- | --- | --- |
| `shared/ui/src/commonMain/composeResources/font/noto_sans_arabic_{regular,medium,bold}.ttf` | Noto Sans Arabic — The Noto Project Authors (github.com/notofonts/arabic)، نُسخ TTF الساكنة من حزمة npm ‏@expo-google-fonts/noto-sans-arabic | SIL Open Font License 1.1 | نص الترخيص كاملاً في `content/fonts/OFL-NotoSansArabic.txt`. يُستخدم في نسخة الويب فقط (أندرويد يستخدم خط النظام). بلا تعديل. |
| `shared/ui/src/commonMain/composeResources/font/digital_khatt_v1.otf` | [Digital Khatt V1 Font — QUL](https://qul.tarteel.ai/resources/font/digital-khatt-v1-font) (DigitalKhatt Old Madina 0.1)، Copyright (c) 2023-2024 Amine Anane، Copyright © 2024 Tarteel Inc. | SIL Open Font License 1.1 | نص الترخيص في `content/fonts/OFL-DigitalKhatt.txt`. أُعيدت تسمية الملف فقط لقيود أسماء موارد Compose، دون تعديل. SHA-256 `b7514173…7e75`. لا يحمل العلامتين U+06EA وU+06EB، فكلمتاهما (11:41 و12:11) تُرسمان بخط Amiri Quran. |

## المرجعية الشرعية

دار الإفتاء المصرية ([dar-alifta.org](https://www.dar-alifta.org)) — قرار 2026-12-13 (ق3).
النص يُنقل حرفياً مع رقم الفتوى ورابطها. قبل تضمين نصوص كاملة تُراجَع شروط الموقع، وإلا يُكتفى بالرابط.

### نص ذكر المؤلف (يُعرض في صفحة «التوثيق والمصادر»)
- أذان «مَحيّاي» والتكبير القصير — بصوت تامر الشافعي، تسجيل خاص بـ Tech Bokra.
- «Mosque Call for Prayer» — The_Sound_Side، ‏freesound.org/s/262229، ‏CC BY 4.0، مع تعديل.
- «Call to prayer (Khan El Khalili rooftop)» — 3bagbrew، ‏freesound.org/s/511003، ‏CC0 (يُذكر تقديراً لا إلزاماً).

### مرفوض
- Freesound #28775 (أذان فجر، تركيا): رفضه صاحب المنتج 2026-12-13، صيغته خاصة بالفجر في بعض المناطق ولا يُعتدّ بها.
- Freesound #639494: مستخرج من YouTube، فرافعه لا يملك حقوقه.
- aladhan.com: للاستخدام الشخصي فقط.

### ناقص
- أذان فجر بـ«الصلاة خير من النوم» بترخيص مفتوح. حتى يتوفر، الفجر في وضع «أذان كامل» يُشغِّل الأذان العادي (قرار 2026-12-13).
