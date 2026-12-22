# استمرارية بيانات 1.3.1 في إصدار رمضان (2026-12-22)

قرار صاحب المنتج: كل مستخدم مسجّل في 1.3.1 يحتفظ ببياناته دون فقد، وميزات التتبع تنتقل إلى 2.0، والدخول بـ Google والبريد (الخيار ب).

## الفكرة: نكمل على المستند نفسه، لا ننقل
2.0 يستخدم مشروع Firebase نفسه (`mahyay-445fd`)، فالمستخدم الذي يدخل بحسابه يقرأ ويكتب `users/{uid}` نفسه الذي تكتبه 1.3.1.
- لا نسخ ولا ترحيل ولا دوال سحابية؛ البيانات القديمة تظهر فوراً، ويعمل الإصداران معاً أثناء النشر التدريجي.
- قواعد r2 المنشورة تسمح بذلك الآن: المالك يقرأ ويحدّث مستنده (عدا `role`) ومجموعته `goals`. **لا حاجة لنشر قواعد جديدة لإصدار رمضان.** قواعد v2 (`plans`/`progress`/`worshipLog`) تبقى لـ 2.1.

## نموذج 1.3.1 (من الكود المنشور)
مستند `users/{uid}`، والتواريخ مفاتيح `yyyy-MM-dd` بتوقيت الجهاز:

| الحقل | الشكل | الاستخدام في 2.0 |
|---|---|---|
| `dailyPrayers.{date}.{fajr..isha}` | `{status: early\|on_time\|late\|missed, hasSunnah, timestamp}` | تتبع الصلوات: قراءة وكتابة بالشكل نفسه |
| `weeklyPrayers.{date}` | `{completed, total: 5}` | يُحدَّث مع كل تسجيل كما تفعل 1.3.1 |
| `dailySunnah.{date}.{prayer}.{pre\|post}` | `{checked, type, rakats, rewardPoints, description, timestamp}` | السنن الرواتب |
| `dailyQuran.{date}` | مصفوفة أرقام صفحات | تتبع القراءة وختمتي |
| `dailyAzkar.{date}` | مصفوفة معرّفات أذكار | إتمام الأذكار (معرّفات Firestore نفسها في فهرس 2.0) |
| `dailyRewards.{date}` / `dailyRewardPoints.{date}.{id}` | معرّفات ونقاط | منع تكرار النقاط |
| `stats` | `points, streak, maxStreak, quranPagesRead, lastQuranPage, nextReadingStartPage, lastMemorizedPage, nextMemorizationStartPage, dailyWirdTarget, weeklyMemorizationTarget, level, lastActivityDate, lastKnownHijriMonthKey, isMemorizationGoalEnabled` | الإحصائيات |
| `monthlyHijriPoints.{key}` | عدد | نقاط الشهر الهجري |
| `users/{uid}/goals/{id}` | `title, icon, type(daily\|target), targetAmount, unit, currentProgress, completedDays, endDate, status, createdAt, completedAt, isDoneToday, isHidden, hiddenAt` | الأهداف |

قاعدة 1.3.1: لا تسجيل لصلاة قبل دخول وقتها. نقاط التسجيل الأول: مبكراً 15، في الوقت 10 (والباقي حسب كودها) — تُنقل القيم كما هي.

## الضيف (بلا حساب)
يُكتب بالشكل نفسه محلياً. عند الدخول تُدمج الأيام المحلية في المستند دون الكتابة فوق يوم موجود في السحابة.

## الدخول
- Google والبريد فقط (ق6). **سؤال مفتوح:** مستخدمو 1.3.1 المسجّلون بالهاتف أو Apple لا يستطيعون الدخول في 2.0. يلزم عددهم من Firebase Console ← Authentication، والقرار: ربط بريد بحسابهم من 1.3.1 قبل التحديث، أو تأجيل.
- أندرويد أولاً (Credential Manager لـ Google، وFirebase Auth للبريد). الويب في 2.1 ما لم يتسع الوقت.

## الحذف
`delete-account` يبقى كما هو منشوراً؛ حذف الحساب من داخل 2.0 يحذف `goals` ثم المستند ثم حساب Auth.
