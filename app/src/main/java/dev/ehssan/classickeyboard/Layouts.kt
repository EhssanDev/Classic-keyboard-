package dev.ehssan.classickeyboard

/**
 * Key layout data. Three rows of letters (English QWERTY / Arabic),
 * plus a symbols/numbers layer. Arabic has no letter case, so its
 * "shift" row swaps row 1 for the tashkeel diacritic marks that real
 * Arabic mechanical typewriters carried on their keys.
 */
object Layouts {

    val EN_ROWS: List<List<String>> = listOf(
        "q w e r t y u i o p".split(" "),
        "a s d f g h j k l".split(" "),
        "z x c v b n m".split(" "),
    )

    val AR_ROWS: List<List<String>> = listOf(
        "ض ص ث ق ف غ ع ه خ ح ج".split(" "),
        "ش س ي ب ل ا ت ن م ك".split(" "),
        "ئ ء ؤ ر ى ة و ز ظ".split(" "),
    )

    /** Tashkeel diacritics shown in place of Arabic row 1 while shift is held. */
    val AR_ROW1_SHIFT: List<String> =
        "ّ ً ٌ ٍ َ ُ ِ ْ ـ".split(" ")

    val SYM_ROWS: List<List<String>> = listOf(
        "1 2 3 4 5 6 7 8 9 0".split(" "),
        "@ # $ % & - _ + ( )".split(" "),
        "* \" ' : ; ! ? ~ /".split(" "),
    )

    val SYM_ROWS_2: List<List<String>> = listOf(
        "€ £ ¥ ^ ° = { } [ ]".split(" "),
        "\\ | < > § ¶ ، ؛ ؟ …".split(" "),
        ". , ? ! ' \" ` ´ » «".split(" "),
    )
}
