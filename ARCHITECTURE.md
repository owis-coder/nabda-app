# مخطط تفصيلي وشرح تطبيق «نبضة (Nabda)»

> **الحزمة:** `com.nabda.couples` • **المنصة:** Android (Kotlin + Jetpack Compose + Material 3) • **السحابة:** Firebase (`nabda-couples-202612`) • **الإصدار الموثّق:** `v2.3.0`

---

## 1. فكرة التطبيق وأهم الميزات
تطبيق أندرويد ثنائي شبيه بـ **Love8** يربط بين هاتفي الشريكين باستخدام **كود مكوّن من 6 أرقام** فقط (دون الحاجة إلى بريد إلكتروني أو رقم هاتف).

- **حالة الهاتف المباشرة (Real-Time):** نسبة البطارية، الشحن، وضع الصوت (عادي / اهتزاز / صامت)، نوع الشبكة (Wi-Fi / بيانات الجوال / غير متصل)، حالة الشاشة، ونقطة **متصل / غير متصل** مع الاحتفاظ بآخر تحديث عند انقطاع الإنترنت.
- **مشاركة الموقع الحي والخريطة:** خريطة تفاعلية عبر **OpenStreetMap (`osmdroid`)** دون مفتاح API مدفوع، حساب المسافة بين الشريكين، خدمة تتبع خلفية (`Foreground Service`)، وسجل تنقلات.
- **التذكيرات المتكررة المرنة:**
  - كل مدة محددة (كل ساعة، كل X دقائق أو ساعات) مع وقت بداية مخصص.
  - مرة واحدة / يومياً في وقت محدد / أيام مخصصة من الأسبوع.
  - تحديد المستلم (لي أنا / لشريكي / لنا الاثنين).
  - جدولة على مستوى النظام عبر `AlarmManager` تستمر حتى بعد إغلاق التطبيق أو إعادة تشغيل الجهاز، مع أزرار **غفوة 10 د** و **تم ✓**.
- **التنبيهات السريعة (Pings):** مقفلة قبل الربط وتُمنع عند انقطاع الإنترنت؛ تُرسل عبر Firestore فتظهر **على هاتف الشريك المستلم فقط**.
- **اللحظات والملاحظات وعداد العلاقة:** عداد أيام العلاقة (يبدأ فارغاً حتى يحدده المستخدم من الإعدادات بحد أقصى تاريخ اليوم)، وملاحظات مشتركة مع تصنيف وتثبيت وحذف.
- **نظام لغات ولهجات ديناميكي (RTL / LTR):**
  - عربي • خليجي / عربي • مصري / عربي • شامي / عربي • فصحى
  - English (Casual) / Indonesia • Santai (غير رسمي)
- **تحديث تلقائي من داخل التطبيق:** يفحص **GitHub Releases** (`owis-coder/nabda-app`)، يحمّل ملف APK داخل التطبيق مع شريط تقدم، ويشغّل مثبّت أندرويد مباشرة عبر `FileProvider`.

---

## 2. المخطط المعماري العام (Architecture)

```mermaid
flowchart TD
    UI["واجهة Jetpack Compose\n(Onboarding + 5 شاشات)"] --> VM["NabdaViewModel\n(StateFlow)"]
    VM --> REPO["NabdaRepository\n(المصدر الموحّد للحالة)"]

    REPO --> LOCAL["LocalStore\n(SharedPreferences + Gson)"]
    REPO --> FB["FirebaseSyncManager\n(Auth + Firestore Listeners)"]
    REPO --> OBS["DeviceStatusObserver\n(بطارية / شبكة / صوت / شاشة)"]
    REPO --> ALM["ReminderScheduler\n(AlarmManager)"]
    REPO --> NOTIF["NotificationHelper\n(4 قنوات إشعارات)"]

    FB <--> CLOUD[("Cloud Firestore\nnabda-couples-202612")]
    ALM --> REC["ReminderReceiver & BootReceiver"]
    REC --> NOTIF

    LOCSVC["LocationTrackingService\n(Foreground GPS)"] --> REPO
    WORK["StatusSyncWorker\n(WorkManager كل 15 د)"] --> REPO
    FCM["NabdaMessagingService\n(FCM Push)"] --> NOTIF
    UPD["InAppUpdater\n(GitHub Releases + FileProvider)"] --> UI
```

---

## 3. خريطة الشاشات والتنقل

```mermaid
flowchart LR
    START["تشغيل التطبيق"] --> PERM["طلب الصلاحيات\n(موقع + إشعارات عند ON_RESUME)"]
    START --> CHECK{"هل تم التسجيل؟\n(isOnboarded)"}
    CHECK -- لا --> ONB["OnboardingScreen\n(اللغة + الاسم + الكنية فقط)"]
    ONB --> MAIN["التطبيق الرئيسي\n(Bottom Navigation)"]
    CHECK -- نعم --> MAIN

    MAIN --> T1["الرئيسية (Home)\nعداد الأيام + حالة الجهازين\nالمزاج + تنبيهات سريعة"]
    MAIN --> T2["الخريطة (Map)\nOpenStreetMap + المسافة\nمشاركة GPS + سجل المواقع"]
    MAIN --> T3["التذكيرات (Reminders)\nكل ساعة / مدة / يومي / أيام\nقوالب سريعة + تجربة إشعار"]
    MAIN --> T4["اللحظات (Moments)\nإحصائيات العلاقة\nملاحظات + تثبيت + حذف"]
    MAIN --> T5["الإعدادات (Settings)\nاللغة + كود الربط 6 أرقام\nالاسم والكنية + تاريخ العلاقة\nتردد الموقع والبطارية + Reset"]
```

---

## 4. آلية المزامنة الفورية والتنبيهات (Real-Time)

```mermaid
sequenceDiagram
    participant A as هاتف الأول (المرسل)
    participant FS as Cloud Firestore
    participant B as هاتف الثاني (الشريك)

    Note over A: تغيير بالشبكة / البطارية / الصوت / الشاشة<br/>أو Heartbeat كل 25 ثانية
    A->>FS: pushMyStatus() -> couples/{id}/members/{uidA}
    FS-->>B: Snapshot Listener يحدّث كارت الحالة فوراً
    Note over B: إذا انقطع النت أو مر > 2 دقيقة:<br/>تظهر نقطة حمراء (غير متصل) مع آخر تحديث

    A->>A: ضغط تنبيه سريع (يتحقق من الإنترنت والربط)
    A->>FS: pushPing() -> couples/{id}/pings/{pingId}
    FS-->>B: Snapshot Listener يلتقط التنبيه الجديد
    B->>B: عرض إشعار (لا يظهر على هاتف المرسل)
```

---

## 5. بنية قاعدة بيانات Cloud Firestore وقواعد الأمان

| المسار | أهم الحقول | الصلاحية (`firestore.rules`) |
|---|---|---|
| `users/{uid}` | `uid`, `displayName`, `coupleId`, `fcmToken`, `updatedAt` | المالك فقط |
| `couples/{coupleId}` | `coupleId`, `pairCode`, `members` (1–2 UIDs), `relationshipStartDate` | `get` للمالك أو غرفة غير موجودة أو فيها عضو واحد؛ منع `list` لغير الأعضاء |
| `couples/{id}/members/{uid}` | حالة الهاتف الحية، `nickname`, `moodId`, `moodEmoji`, `hasLocation`, `locationLabel`, `lastSeenAt` | قراءة للزوجين، تعديل للمالك فقط |
| `couples/{id}/locationHistory/{entryId}` | `id`, `userId`, `latitude`, `longitude`, `timestamp`, `label` | قراءة للزوجين، إنشاء/تعديل/حذف للمالك |
| `couples/{id}/reminders/{reminderId}` | `id`, `title`, `message`, `target`, `repeatType`, `intervalMinutes`, `hour`, `minute`, `daysOfWeek`, `isEnabled`, `nextTriggerAt`, `createdAt` | CRUD للزوجين |
| `couples/{id}/pings/{pingId}` | `id`, `fromUserId`, `fromName`, `toUserId`, `type`, `title`, `body`, `emoji`, `timestamp` | قراءة للزوجين، إنشاء باسم المرسل فقط، غير قابلة للتعديل |
| `couples/{id}/notes/{noteId}` | `id`, `authorId`, `authorName`, `content`, `categoryKey`, `isPinned`, `timestamp` | CRUD للزوجين |

> [!NOTE]
> في [FirebaseSyncManager.kt](app/src/main/java/com/nabda/couples/data/remote/FirebaseSyncManager.kt) تتم كتابة وقراءة حقول الملاحظات والتذكيرات يدوياً عبر `Map` صريحة بدلاً من `doc.toObject(...)` للحفاظ على أسماء الحقول المنطقية مثل `isPinned` و `isEnabled` ومنع رفضها من `firestore.rules`.

---

## 6. قنوات الإشعارات

| القناة | الاستخدام | الأولوية |
|---|---|---|
| `reminders_channel` | التذكيرات المتكررة والمحددة بالوقت (مع أزرار غفوة / تم) | عالية (High) |
| `love_pings_channel` | التنبيهات السريعة بين الشريكين | عالية (High) |
| `location_channel` | الإشعار الدائم لخدمة مشاركة الموقع في الخلفية | منخفضة (Low) |
| `status_channel` | تنبيهات تغيّر حالة الهاتف / البطارية | افتراضية (Default) |

---

## 7. خريطة ملفات المشروع

- **نقطة البداية والواجهة الرئيسية:**
  - [NabdaApplication.kt](app/src/main/java/com/nabda/couples/NabdaApplication.kt)
  - [MainActivity.kt](app/src/main/java/com/nabda/couples/MainActivity.kt)
  - [Theme.kt](app/src/main/java/com/nabda/couples/ui/theme/Theme.kt)
  - [CommonComponents.kt](app/src/main/java/com/nabda/couples/ui/components/CommonComponents.kt)
  - [NabdaViewModel.kt](app/src/main/java/com/nabda/couples/ui/NabdaViewModel.kt)
- **الشاشات:**
  - [OnboardingScreen.kt](app/src/main/java/com/nabda/couples/ui/screens/OnboardingScreen.kt)
  - [HomeScreen.kt](app/src/main/java/com/nabda/couples/ui/screens/HomeScreen.kt)
  - [MapScreen.kt](app/src/main/java/com/nabda/couples/ui/screens/MapScreen.kt)
  - [RemindersScreen.kt](app/src/main/java/com/nabda/couples/ui/screens/RemindersScreen.kt)
  - [MomentsScreen.kt](app/src/main/java/com/nabda/couples/ui/screens/MomentsScreen.kt)
  - [SettingsScreen.kt](app/src/main/java/com/nabda/couples/ui/screens/SettingsScreen.kt)
- **البيانات والمزامنة واللغات:**
  - [Models.kt](app/src/main/java/com/nabda/couples/data/model/Models.kt)
  - [AppStrings.kt](app/src/main/java/com/nabda/couples/data/i18n/AppStrings.kt)
  - [LocalStore.kt](app/src/main/java/com/nabda/couples/data/local/LocalStore.kt)
  - [NabdaRepository.kt](app/src/main/java/com/nabda/couples/data/NabdaRepository.kt)
  - [FirebaseSyncManager.kt](app/src/main/java/com/nabda/couples/data/remote/FirebaseSyncManager.kt)
- **الخدمات والمستقبلات والأدوات:**
  - [DeviceStatusMonitor.kt](app/src/main/java/com/nabda/couples/util/DeviceStatusMonitor.kt)
  - [ReminderScheduler.kt](app/src/main/java/com/nabda/couples/util/ReminderScheduler.kt)
  - [NotificationHelper.kt](app/src/main/java/com/nabda/couples/util/NotificationHelper.kt)
  - [InAppUpdater.kt](app/src/main/java/com/nabda/couples/util/InAppUpdater.kt)
  - [TimeUtils.kt](app/src/main/java/com/nabda/couples/util/TimeUtils.kt)
  - [LocationTrackingService.kt](app/src/main/java/com/nabda/couples/service/LocationTrackingService.kt)
  - [NabdaMessagingService.kt](app/src/main/java/com/nabda/couples/service/NabdaMessagingService.kt)
  - [ReminderReceiver.kt](app/src/main/java/com/nabda/couples/receiver/ReminderReceiver.kt)
  - [BootReceiver.kt](app/src/main/java/com/nabda/couples/receiver/BootReceiver.kt)
  - [StatusSyncWorker.kt](app/src/main/java/com/nabda/couples/worker/StatusSyncWorker.kt)
- **إعدادات البناء والأمان:**
  - [build.gradle.kts](app/build.gradle.kts) (مع R8/ProGuard وتوقيع Release)
  - [AndroidManifest.xml](app/src/main/AndroidManifest.xml)
  - [firestore.rules](firestore.rules)
  - [file_paths.xml](app/src/main/res/xml/file_paths.xml)
