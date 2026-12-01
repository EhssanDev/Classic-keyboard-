package dev.ehssan.classickeyboard

import java.util.Locale

/**
 * Tiny ar/en translation helper. Safe to call t() twice on the same
 * string — a second call on an already-translated English value just
 * misses the Arabic-key lookup and returns the input unchanged.
 */
object L {
    private val map = mapOf(
        "الإعدادات" to "Settings",
        "لوحة المفاتيح الكلاسيكية" to "Classic Keyboard",
        "آلة كاتبة ميكانيكية حقيقية على هاتفك" to "A real mechanical typewriter, on your phone",
        "1. فعّل اللوحة" to "1. Enable the keyboard",
        "افتح إعدادات لوحات المفاتيح في أندرويد وفعّل Classic Keyboard" to "Open Android's keyboard settings and turn on Classic Keyboard",
        "فتح الإعدادات" to "Open settings",
        "2. اختر اللوحة" to "2. Select the keyboard",
        "اضغط مطولاً على زر المسافة في أي حقل كتابة واختر Classic Keyboard" to "Long-press the space key in any text field and pick Classic Keyboard",
        "اختيار لوحة الإدخال" to "Choose input method",
        "الصوت" to "Sound",
        "أصوات الآلة الكاتبة" to "Typewriter sounds",
        "يشغّل صوت نقرة ميكانيكية حقيقية مع كل حرف" to "Plays a real mechanical click with every key",
        "مستوى الصوت" to "Volume",
        "الاهتزاز اللمسي" to "Haptic feedback",
        "رجّة خفيفة مع كل ضغطة مفتاح" to "A light buzz with every keypress",
        "الحافظة" to "Clipboard",
        "حفظ سجل النسخ" to "Remember copy history",
        "يحفظ آخر ما نسخته ليظهر بزر الحافظة فوق اللوحة" to "Keeps what you copy so it shows up behind the clipboard button",
        "مسح السجل" to "Clear history",
        "السجل فارغ حالياً" to "History is empty right now",
        "عن التطبيق" to "About",
        "صُنع يدوياً بدون إعلانات ولا صلاحيات زائدة" to "Hand-built, no ads, no unnecessary permissions",
        "تثبيت" to "Pin",
        "إلغاء التثبيت" to "Unpin",
        "حذف" to "Delete",
        "تم المسح" to "Cleared",
        "نسخ" to "Copy",
        "لصق" to "Paste",
        "الحافظة فارغة" to "Clipboard is empty",
        "مثبّت" to "Pinned",
        "إغلاق" to "Close",
    )

    fun t(ar: String): String {
        if (Locale.getDefault().language == "ar") return ar
        return map[ar] ?: ar
    }
}
