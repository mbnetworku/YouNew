package com.liskovsoft.smartyoutubetv2.tv.ui.search.tags

import android.content.Context
import com.liskovsoft.smartyoutubetv2.common.prefs.SearchData
import java.util.Locale

/**
 * YouNew: one language of the search keyboard: its letters and the words on the three grey keys.
 * The list and its order follow YouTube TV. Chinese, Japanese, Korean, Thai and Vietnamese are left out: their
 * letters have to be composed, which this keyboard cannot do.
 */
class KeyboardLanguage(val code: String, val name: String, private val letters: String,
                       val space: String, val clear: String, val search: String) {
    private val locale: Locale = Locale.forLanguageTag(code)

    /** Written from right to left: the first letter is on the right. */
    val isRtl: Boolean get() = code == "ar" || code == "he-IL"

    /** The label of the key that leads from the symbols back to the letters: the first three letters. */
    val abc: String get() = if (code == "ar") "ا ب ت" else letters.take(3).uppercase(locale)

    /** How a letter looks on its key: a capital, where the language has one of its own. */
    fun label(letter: String): String =
        if (letter == "ß" || letter == "ς") letter else letter.uppercase(locale)

    /** The letters in rows of 7 to 9 keys, 4 rows where they fit and never more than 5. */
    fun rows(): List<List<String>> {
        val keys = letters.map { it.toString() } + if (isRtl) listOf("-") else listOf("-", "'")
        val columns = when {
            keys.size <= 28 -> 7
            keys.size <= 40 -> 8
            else -> 9
        }
        return keys.chunked(columns)
    }

    companion object {
        val ALL = listOf(
            KeyboardLanguage("en-US", "English (US)", "abcdefghijklmnopqrstuvwxyz", "SPACE", "CLEAR", "SEARCH"),
            KeyboardLanguage("da-DK", "Dansk", "abcdefghijklmnopqrstuvwxyzæøå", "MELLEMRUM", "RYD", "SØG"),
            KeyboardLanguage("de-DE", "Deutsch", "abcdefghijklmnopqrstuvwxyzäöüß", "LEERZEICHEN", "LÖSCHEN", "SUCHEN"),
            KeyboardLanguage("es-ES", "Español (España)", "abcdefghijklmnopqrstuvwxyzñáéíóúü", "ESPACIO", "BORRAR", "BUSCAR"),
            KeyboardLanguage("es-419", "Español (Latinoamérica)", "abcdefghijklmnopqrstuvwxyzñáéíóúü", "ESPACIO", "BORRAR", "BUSCAR"),
            KeyboardLanguage("es-US", "Español (US)", "abcdefghijklmnopqrstuvwxyzñáéíóúü", "ESPACIO", "BORRAR", "BUSCAR"),
            KeyboardLanguage("fr-FR", "Français", "abcdefghijklmnopqrstuvwxyzéèàçùâêîôûëïüœ", "ESPACE", "EFFACER", "RECHERCHER"),
            KeyboardLanguage("fr-CA", "Français (Canada)", "abcdefghijklmnopqrstuvwxyzéèàçùâêîôûëïüœ", "ESPACE", "EFFACER", "RECHERCHER"),
            KeyboardLanguage("it-IT", "Italiano", "abcdefghijklmnopqrstuvwxyzàèéìòù", "SPAZIO", "CANCELLA", "CERCA"),
            KeyboardLanguage("hu-HU", "Magyar", "abcdefghijklmnopqrstuvwxyzáéíóöőúüű", "SZÓKÖZ", "TÖRLÉS", "KERESÉS"),
            KeyboardLanguage("nl-NL", "Nederlands", "abcdefghijklmnopqrstuvwxyzéëïó", "SPATIE", "WISSEN", "ZOEKEN"),
            KeyboardLanguage("nb-NO", "Norsk", "abcdefghijklmnopqrstuvwxyzæøå", "MELLOMROM", "TØM", "SØK"),
            KeyboardLanguage("pl-PL", "Polski", "abcdefghijklmnopqrstuvwxyząćęłńóśźż", "SPACJA", "WYCZYŚĆ", "SZUKAJ"),
            KeyboardLanguage("pt-PT", "Português", "abcdefghijklmnopqrstuvwxyzãáàâçéêíóôõú", "ESPAÇO", "LIMPAR", "PESQUISAR"),
            KeyboardLanguage("pt-BR", "Português (Brasil)", "abcdefghijklmnopqrstuvwxyzãáàâçéêíóôõú", "ESPAÇO", "LIMPAR", "PESQUISAR"),
            KeyboardLanguage("sv-SE", "Svenska", "abcdefghijklmnopqrstuvwxyzåäö", "BLANKSTEG", "RENSA", "SÖK"),
            KeyboardLanguage("tr-TR", "Türkçe", "abcçdefgğhıijklmnoöpqrsştuüvwxyz", "BOŞLUK", "TEMİZLE", "ARA"),
            KeyboardLanguage("ru-RU", "Русский", "абвгдеёжзийклмнопрстуфхцчшщъыьэюя", "ПРОБЕЛ", "ОЧИСТИТЬ", "НАЙТИ"),
            KeyboardLanguage("uk-UA", "Українська", "абвгґдеєжзиіїйклмнопрстуфхцчшщьюя", "ПРОБІЛ", "ОЧИСТИТИ", "ПОШУК"),
            KeyboardLanguage("el-GR", "Ελληνικά", "αβγδεζηθικλμνξοπρσςτυφχψωάέήίόύώ", "ΚΕΝΟ", "ΔΙΑΓΡΑΦΗ", "ΑΝΑΖΗΤΗΣΗ"),
            KeyboardLanguage("he-IL", "עברית", "אבגדהוזחטיכךלמםנןסעפףצץקרשת", "רווח", "ניקוי", "חיפוש"),
            KeyboardLanguage("ar", "العربية", "ابتثجحخدذرزسشصضطظعغفقكلمنهويىةء", "مسافة", "محو", "بحث")
        )

        /** The language with this code, or null. */
        fun byCode(code: String?): KeyboardLanguage? = ALL.find { it.code == code }

        /** The picked language; before the first pick the language of the app, or English. */
        fun current(context: Context): KeyboardLanguage {
            val app = context.resources.configuration.locale?.language
            return byCode(SearchData.instance(context).keyboardLanguage)
                ?: ALL.find { it.code.substringBefore('-') == app } ?: ALL[0]
        }
    }
}
