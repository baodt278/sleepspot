package vn.local.sleepspot.core;

import static vn.local.sleepspot.Check.*;
import static vn.local.sleepspot.core.Lang.tr;

import java.io.*;
import java.util.*;

public class LangTest {
    private static void use(String words, String base) throws IOException { Lang.use("x", Lang.read(new StringReader(words)), Lang.read(new StringReader(base))); }

    public void valuesGoWhereTheSentenceWantsThem() throws IOException {
        use("a.b={1} of {0}!", "");
        same("5 of 2!", tr("a.b", 2, 5));
    }
    public void aValueThatLooksLikeAMarkIsLeftAlone() throws IOException {
        use("a.b={0} and {1}, {7} {x}", "");
        same("{1} and me, {7} {x}", tr("a.b", "{1}", "me"));
    }
    public void oneHasItsOwnText() throws IOException {
        use("a.b={0} days\na.b.one=a day", "");
        same("a day", tr("a.b", 1)); same("a day", tr("a.b", 1L)); same("2 days", tr("a.b", 2)); same("1 days", tr("a.b", "1"));
    }
    public void aMissingTextIsShownInEnglish() throws IOException {
        use("a.c=oui", "a.b={0} days\na.b.one=a day\na.c=yes");
        same("a day", tr("a.b", 1)); same("oui", tr("a.c")); same("a.d", tr("a.d"));
    }
    public void aLanguageWithoutOneNeverBorrowsTheEnglishOne() throws IOException {
        use("a.b={0} ngày", "a.b={0} days\na.b.one=a day");
        same("1 ngày", tr("a.b", 1));
    }
    public void theFirstLanguageOfThePhoneThatIsThere() {
        List<String> there = Arrays.asList("en", "pt-BR", "vi");
        same("vi", Lang.best(Arrays.asList("vi-VN", "en-US"), there));
        same("pt-BR", Lang.best(Arrays.asList("ja-JP", "pt-PT"), there));
        same("en", Lang.best(Arrays.asList("ja-JP"), there)); same("en", Lang.best(Collections.emptyList(), there));
    }
}
