# Quake 1 Android Engine

مشروع مفتوح المصدر لتشغيل محرك Quake على Android، مع دعم أجهزة ARM 32-bit مثل `armeabi-v7a`.

## ما أُضيف في المرحلة الأولى

- ربط محرك **FTEQW** كمكوّن Git submodule مثبت على commit محدد.
- استخدام منفذ Android الأصلي الموجود في المحرك (OpenGL ES، الصوت، اللمس).
- تطبيق Android بسيط لاستيراد ملفات بيانات Quake من مدير الملفات عبر Storage Access Framework.
- بناء Debug APK بواسطة GitHub Actions.

## بناء المشروع

يجب جلب المحرك الفرعي عند الاستنساخ:

```bash
git clone --recurse-submodules https://github.com/khalilxmodz-stack/Quake-1-Android-Engine.git
```

ثم افتح المشروع في Android Studio أو نفّذ:

```bash
gradle :app:assembleDebug
```

الـ APK الناتج هو:
`app/build/outputs/apk/debug/app-debug.apk`

الإعداد الحالي يبني ABI `armeabi-v7a` لتوافق أجهزة Android ذات النظام 32-bit.

## ملفات اللعبة

المحرك لا يتضمن ملفات Quake التجارية. شغّل التطبيق واضغط **Import Quake PAK files** واختر ملف `pak0.pak` من نسخة تملكها قانونياً. نسخة Quake المسجلة قد تحتاج أيضاً `pak1.pak`. ينقل التطبيق الملفات إلى مجلد بياناته الخاص:

`Android/data/com.quake1.android/files/id1/`

بعد الاستيراد اضغط **Run Quake**. لا يحتاج التطبيق إلى صلاحية قراءة التخزين العام؛ الاستيراد يتم من خلال منتقي ملفات Android.

## الكود المستخدم

المحرك موجود في `third_party/fteqw` كمكوّن فرعي منفصل، ولم نعدّل ملفات المصدر الأصلية للمحرك في هذه المرحلة. راجع `THIRD_PARTY_NOTICES.md` للتراخيص والمصدر.

## الحالة الحالية

هذه أول مرحلة تأسيسية: دمج المحرك، واجهة استيراد ملفات اللعبة، وإعداد البناء الآلي. لا نعلن عن تشغيل فعلي على الهاتف قبل اختبار APK على جهاز Android حقيقي؛ نجاح GitHub Actions وحده يثبت البناء فقط.
