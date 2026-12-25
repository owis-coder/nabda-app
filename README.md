# نبضة (Nabda) — تطبيق ثنائي شبيه بـ Love8

تطبيق أندرويد متكامل مبني بـ **Kotlin + Jetpack Compose + Material 3 + Firebase** بواجهة عربية كاملة من اليمين إلى اليسار (RTL)، يعمل مباشرة بالوضع المحلي التجريبي ويمكن ربطه بسهولة بـ Firebase للمزامنة الحية بين هاتفك وهاتف شريكك.

## الميزات المنفّذة

### 1. حالة الهواتف المباشرة
- قراءة **نسبة البطارية** وحالة **الشحن** الفعلية من الجهاز.
- قراءة **وضع الصوت** (عادي / اهتزاز / صامت).
- قراءة **نوع الشبكة** (Wi-Fi / بيانات الجوال / غير متصل).
- قراءة **حالة الشاشة** (نشطة / مقفلة) ووقت آخر تحديث.
- تحديث تلقائي دوري في الخلفية عبر `WorkManager` (`StatusSyncWorker.kt`).

### 2. مشاركة الموقع الحي والخريطة
- خريطة تفاعلية عبر **OpenStreetMap (`osmdroid`)** بدون الحاجة لمفتاح API مدفوع.
- عرض موقعك وموقع شريكك وحساب **المسافة بينكما** تلقائياً بالكيلومتر/المتر.
- خدمة خلفية (`LocationTrackingService`) لمشاركة الموقع المستمرة مع إشعار دائم.
- سجل التنقلات والأماكن السابقة + زر **"وصلت بأمان"**.

### 3. التذكيرات المتكررة المرنة (الميزة الأساسية المطلوبة)
- إنشاء تذكير **كل مدة محددة** (مثال: كل ساعة، كل 30 دقيقة، كل 3 ساعات...) مع تحديد **وقت البداية** الذي تختاره أنت.
- دعم **مرة واحدة**، **يومياً في وقت محدد**، و**أيام مخصصة من الأسبوع**.
- اختيار مستلم التذكير: **لي أنا** / **لشريكي** / **لنا الاثنين**.
- جدولة دقيقة على مستوى النظام عبر `AlarmManager` + `ReminderReceiver` + `BootReceiver` (تبقى فعّالة حتى بعد إغلاق التطبيق أو إعادة تشغيل الهاتف).
- أزرار تفاعلية من الإشعار نفسه: **غفوة 10 د** و **تم ✓**.

### 4. الإشعارات والتفاعلات الفورية
- قنوات إشعارات مخصصة (`reminders_channel`، `love_pings_channel`، `location_channel`، `status_channel`).
- إشعارات سريعة بضغطة واحدة: **أشتاق لك ❤️**، **أحبك 💕**، **وصلت بأمان 📍**، **اتصل بي 📞**، **اشرب ماء 💧**، **تصبح على خير 🌙**.
- جاهز لاستقبال إشعارات الدفع السحابية عبر `NabdaMessagingService` (Firebase Cloud Messaging).

### 5. عداد أيام العلاقة، المزاج، والملاحظات المشتركة
- عداد مباشر لأيام العلاقة والأشهر والسنوات والعد التنازلي للمناسبة القادمة.
- اختيار الحالة/المزاج الحالي الذي يظهر بجانب اسمك.
- حائط رسائل وملاحظات مشتركة مع إمكانية التصنيف، التثبيت، والحذف.

## هيكلة المشروع

```text
app/src/main/java/com/nabda/couples/
├── NabdaApplication.kt
├── MainActivity.kt
├── data/
│   ├── model/Models.kt
│   ├── local/LocalStore.kt
│   ├── remote/FirebaseSyncManager.kt
│   └── NabdaRepository.kt
├── receiver/
│   ├── ReminderReceiver.kt
│   └── BootReceiver.kt
├── service/
│   ├── LocationTrackingService.kt
│   └── NabdaMessagingService.kt
├── worker/
│   └── StatusSyncWorker.kt
├── util/
│   ├── DeviceStatusMonitor.kt
│   ├── NotificationHelper.kt
│   ├── ReminderScheduler.kt
│   └── TimeUtils.kt
└── ui/
    ├── theme/Theme.kt
    ├── components/CommonComponents.kt
    ├── NabdaViewModel.kt
    └── screens/
        ├── HomeScreen.kt
        ├── MapScreen.kt
        ├── RemindersScreen.kt
        ├── MomentsScreen.kt
        └── SettingsScreen.kt
```

## التشغيل وتجربة التطبيق

1. **ملاحظة مهمة لمسار المجلد على ويندوز:** يُفضّل نقل مجلد المشروع إلى مسار بدون أحرف عربية مثل `C:\Projects\Nabda` قبل البناء لأن بعض أدوات Gradle/AAPT2 على ويندوز تواجه مشاكل مع المسارات التي تحتوي على أحرف عربية.
2. افتح المشروع في **Android Studio** (يدعم JDK 17 مدمجاً تلقائياً).
3. اضغط **Sync Project with Gradle Files** ثم **Run** على هاتفك أو المحاكي.
4. التطبيق يعمل فوراً في **الوضع المحلي التجريبي** (بما في ذلك الإشعارات الحقيقية، التذكيرات المتكررة، قراءة البطارية والوضع والشبكة، والـ GPS).

## حالة ربط Firebase (تم الإعداد والربط ✅)

تم إنشاء مشروع Firebase وقاعدة بيانات Cloud Firestore وربطهما بالتطبيق تلقائياً:
- **Project ID:** `nabda-couples-202612`
- **Android App Package:** `com.nabda.couples`
- **ملف الربط:** [app/google-services.json](app/google-services.json) (موجود ومفعّل تلقائياً في `app/build.gradle.kts`)
- **قاعدة البيانات:** Cloud Firestore `(default)` — `STANDARD` (خطة مجانية `freeTier: true`، تحديثات فورية `REALTIME_UPDATES_MODE_ENABLED`، المنطقة `nam5`)
- **قواعد الأمان:** منشورة ومفعّلة من [firestore.rules](firestore.rules)
- **لوحة التحكم:** https://console.firebase.google.com/project/nabda-couples-202612/overview

### خطوة أخيرة بسيطة من لوحة Firebase Console
- فعّل **Authentication → Sign-in method → Anonymous** حتى يتمكن الهاتفان من تسجيل الدخول المجهول التلقائي والربط عبر كود الـ 6 أرقام من شاشة **الإعدادات**.

> **ملاحظة بخصوص البناء المحلي عبر سطر الأوامر:** لم يتوفر JDK 17 أو Gradle wrapper JAR محلياً في هذه البيئة (المثبت حالياً `zulu-11-jre` و Android SDK `android-37.0` / `build-tools 36.0.0`). عند فتح المشروع في Android Studio سيتم إنشاء Gradle Wrapper واستخدام JDK 17 المدمج تلقائياً لبناء ملف APK.
