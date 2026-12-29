# صحّيني صح (SmartWake) — منبّه ذكي وويدجت ساعة مربوط بالخرائط

> 📲 **تحميل التطبيق مباشرة للأندرويد (APK جاهز):** [SmartWake-v1.0.0-debug.apk](https://github.com/modatherelkhayam-ui/SmartWake/raw/main/releases/SmartWake-v1.0.0-debug.apk) (أندرويد 8.0 أو أحدث)

تطبيق أندرويد (Kotlin + Jetpack Compose + Material 3) بيعملك **ويدجت ساعة على الشاشة الرئيسية** فيه:
- الساعة الحالية شغّالة لايف (`TextClock`)
- عدّاد تنازلي شغّال بالثانية (`Chronometer` من غير استهلاك بطارية) يقولك **فاضل قد إيه وتبقى الساعة 3:00** (أو أي معاد تحدده)، وتقدر تبدّل باللمس بين *الوقت الباقي على الوصول* و*الوقت الباقي على الصحيان*
- **مربوط بالخرائط** (Google Maps Routes API للزحمة لايف، ومعاه OpenStreetMap + OSRM مجاني شغال تلقائي بدون مفتاح API!)
- **بيحسبلك التوقيت بالظبط**:
  $$\text{وقت الصحيان} = \text{معاد الوصول} - (\text{وقت الطريق} + \text{هامش الأمان} + \text{وقت التجهيز})$$
- **بيحدّث المنبّه تلقائياً** كل 15 دقيقة (`WorkManager`) لو الطريق اتزحم أو خفّ
- **منبّه حقيقي دقيق** باستخدام `AlarmManager.setAlarmClock` + شاشة صحيان فوق القفل (مع زر غفوة 5 دقائق)

## هيكل المشروع
- `app/src/main/java/com/smartwake/app/widget/SmartClockWidgetProvider.kt` — ويدجت الساعة والعدّاد للشاشة الرئيسية
- `app/src/main/res/layout/widget_smart_clock.xml` — تصميم الويدجت (دعم RTL + قابل لتغيير الحجم)
- `app/src/main/java/com/smartwake/app/maps/TravelTimeService.kt` — حساب وقت الطريق والبحث عن الأماكن (Google Routes + OSRM + Nominatim + وضع أوفلاين)
- `app/src/main/java/com/smartwake/app/maps/LocationHelper.kt` — قراءة موقعك الحالي بالـ GPS
- `app/src/main/java/com/smartwake/app/alarm/` — جدولة المنبّه الدقيق، شاشة الصحيان، خدمة الصوت والاهتزاز، والتحديث التلقائي مع الزحمة
- `app/src/main/java/com/smartwake/app/ui/MainActivity.kt` — واجهة التطبيق الكاملة بالعربي (RTL) مع معاينة حيّة للويدجت وزر إضافته للشاشة

## تشغيل المشروع
1. افتح مجلد `SmartWake` في **Android Studio**.
2. استنى تحميل Gradle وربطه بـ Android SDK.
3. شغّل التطبيق على موبايلك أو الإيميوليتور (أندرويد 8.0 / API 26 أو أحدث).
4. اضغط **"إضافة ويدجت الساعة للشاشة الرئيسية"** من جوه التطبيق (أو اضغط مطوّلاً على الشاشة الرئيسية ← الويدجتس ← **صحّيني صح**).

## تفعيل زحمة خرائط جوجل لايف (اختياري)
التطبيق شغّال افتراضياً بخرائط **OpenStreetMap** المجانية. لو عايز بيانات الزحمة اللحظية من Google:
- افتح أيقونة الإعدادات ⚙️ جوه التطبيق وحط **Google Maps Routes API Key**، أو ضيفه في `gradle.properties`:
  ```properties
  GOOGLE_MAPS_API_KEY=YOUR_KEY_HERE
  ```
