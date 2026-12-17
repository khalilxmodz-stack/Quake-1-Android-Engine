# Quake 1 Android Engine

مشروع مفتوح المصدر لتشغيل محرك Quake على Android، مع دعم أجهزة ARM 32-bit مثل `armeabi-v7a`.

## ما أُضيف في المرحلة الأولى

- ربط محرك **FTEQW** كمكوّن Git submodule مثبت على commit محدد.
- استخدام منفذ Android الأصلي الموجود في المحرك (OpenGL ES، الصوت، اللمس).
- تطبيق Android لاستيراد ملفات بيانات Quake من مدير الملفات عبر Storage Access Framework.
- بناء Debug APK بواسطة GitHub Actions.

## توافق Android في مصدر المحرك

إصدار FTEQW المثبت يحتوي على backend Android، لكن اكتشاف OpenGL المكتبي لا يفعّل تعريف GLES تلقائياً في NDK، كما أن واجهة Vulkan في هذا الإصدار تتطلب وسيطاً إضافياً. قبل البناء يطبق CI مجموعة رقع محلية عبر `scripts/patch_fte_android.py`: تفعيل تعريف GLES على Android وتحديث استدعاء `VK_Init`، وحماية تعريفات `NO_PNG/NO_JPEG/NO_OGG` من التكرار مع `-Werror`، وإصلاح تعريف دالة عنوان نافذة GLES، وضبط ثلاث فئات من تحذيرات Clang القديمة دون تعطيل `-Werror` العام، ومواءمة ماكرو switch في مترجم QuakeC مع Android، وإصلاح المسافة الزائدة في استدعاء فصل الاتصال، وإضافة ملفات الخادم الداخلي حتى يعمل اللعب الفردي، وتعريف علم حالة الصوت داخل backend الصوت الخاص بـAndroid. تُطبّق الرقع على نسخة العمل أثناء البناء فقط؛ لا يتغير commit الـ submodule في Git ولا يُدفع أي تعديل إلى upstream.

## بناء المشروع

استنسخ المشروع مع المحرك الفرعي:

```bash
git clone --recurse-submodules https://github.com/khalilxmodz-stack/Quake-1-Android-Engine.git
```

يطبق CI رقع Android ثم ينفذ فحوصات البنية ويجمع APK:

```bash
python3 scripts/patch_fte_android.py
python3 scripts/verify_project.py
gradle :app:assembleDebug
```

الـ APK الناتج:
`app/build/outputs/apk/debug/app-debug.apk`

الإعداد الحالي يستهدف ABI `armeabi-v7a` لأجهزة Android ذات النظام 32-bit.

## ملفات اللعبة

المحرك لا يتضمن ملفات Quake التجارية. شغّل التطبيق واضغط **Import Quake PAK files** واختر `pak0.pak` من نسخة تملكها قانونياً. نسخة Quake المسجلة قد تحتاج أيضاً `pak1.pak`. ينسخ التطبيق الملفات إلى:

`Android/data/com.quake1.android/files/id1/`

بعد الاستيراد اضغط **Run Quake**. لا يحتاج التطبيق إلى صلاحية قراءة التخزين العام؛ الاستيراد يتم من خلال منتقي ملفات Android.

## الكود والتراخيص

المحرك موجود في `third_party/fteqw` كمكوّن فرعي مثبت على commit معروف. راجع `THIRD_PARTY_NOTICES.md` للتراخيص والمصدر. لا توجد ملفات PAK تجارية مضمنة في المشروع.

## الحالة

هذه مرحلة تأسيسية تتضمن دمج المحرك، تطبيق الاستيراد، وتهيئة البناء. نجاح GitHub Actions يثبت بناء APK فقط؛ لا نعلن عن عمل اللعبة على الهاتف قبل اختبارها فعلياً على جهاز Android.
