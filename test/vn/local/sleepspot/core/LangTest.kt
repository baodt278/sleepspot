package vn.local.sleepspot.core

import vn.local.sleepspot.*

class LangTest {
    private fun use(words: String, base: String) = Lang.use("x", Lang.read(words.reader()), Lang.read(base.reader()))

    fun valuesGoWhereTheSentenceWantsThem() {
        use("a.b={1} of {0}!", "")
        same("5 of 2!", tr("a.b", 2, 5))
    }
    fun aValueThatLooksLikeAMarkIsLeftAlone() {
        use("a.b={0} and {1}, {7} {x}", "")
        same("{1} and me, {7} {x}", tr("a.b", "{1}", "me"))
    }
    fun oneHasItsOwnText() {
        use("a.b={0} days\na.b.one=a day", "")
        same("a day", tr("a.b", 1)); same("a day", tr("a.b", 1L)); same("2 days", tr("a.b", 2)); same("1 days", tr("a.b", "1"))
    }
    fun aMissingTextIsShownInEnglish() {
        use("a.c=oui", "a.b={0} days\na.b.one=a day\na.c=yes")
        same("a day", tr("a.b", 1)); same("oui", tr("a.c")); same("a.d", tr("a.d"))
    }
    fun aLanguageWithoutOneNeverBorrowsTheEnglishOne() {
        use("a.b={0} ngày", "a.b={0} days\na.b.one=a day")
        same("1 ngày", tr("a.b", 1))
    }
    fun theFirstLanguageOfThePhoneThatIsThere() {
        val there = listOf("en", "pt-BR", "vi")
        same("vi", Lang.best(listOf("vi-VN", "en-US"), there))
        same("pt-BR", Lang.best(listOf("ja-JP", "pt-PT"), there))
        same("en", Lang.best(listOf("ja-JP"), there)); same("en", Lang.best(emptyList(), there))
    }
}
