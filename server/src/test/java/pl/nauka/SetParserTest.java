package pl.nauka;

import org.junit.jupiter.api.Test;
import pl.nauka.material.SetParser;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SetParserTest {

    @Test
    void parsesFullLine() {
        SetParser.Result r = SetParser.parse("He ___ TV. (watch) = watches / is watching | watchs, watchies ; on ogląda", false);
        assertEquals(1, r.items().size());
        SetParser.Item i = r.items().get(0);
        assertEquals("He ___ TV. (watch)", i.question());
        assertEquals(List.of("watches", "is watching"), i.answers());
        assertEquals(List.of("watchs", "watchies"), i.wrong());
        assertEquals("on ogląda", i.hint());
        assertEquals("He ___ TV. (watch)→watches", i.key());
    }

    @Test
    void reverseAddsBackwardItemsExceptGaps() {
        SetParser.Result r = SetParser.parse("kot = cat\nI ___ ten. = am", true);
        assertEquals(3, r.items().size());
        assertTrue(r.items().get(1).reversed());
        assertEquals("cat", r.items().get(1).question());
    }

    @Test
    void reportsErrorsAndSkipsComments() {
        SetParser.Result r = SetParser.parse("# komentarz\n// też\n\nbez znaku\nkot - cat\n = pusto", false);
        assertEquals(1, r.items().size());
        assertEquals(2, r.errors().size());
        assertEquals(4, r.errors().get(0).line());
    }

    /** Każdy zestaw z repozytorium (material/) parsuje się bez błędów (np. „=” w pytaniu rozbiłoby linię). */
    @Test
    void repoSetsParseWithoutErrors() {
        pl.nauka.material.MaterialFiles files = new pl.nauka.material.MaterialFiles(new com.fasterxml.jackson.databind.ObjectMapper());
        int n = 0;
        for (var a : files.areas()) for (var t : a.topics()) for (var s : t.sets()) {
            n++;
            if (s.generated()) { assertTrue(!s.items().isEmpty(), "zestaw " + s.id()); continue; }
            SetParser.Result r = SetParser.parse(s.text(), s.reverse());
            assertEquals(List.of(), r.errors(), "zestaw " + s.id());
            assertTrue(!r.items().isEmpty(), "zestaw " + s.id());
            assertTrue(r.items().stream().allMatch(it -> !it.wrong().contains(it.answers().get(0))), "zestaw " + s.id());
            assertTrue(!s.name().equals(s.id()), "zestaw " + s.id() + " bez „# nazwa:”");
        }
        assertTrue(n > 60);
    }

    @Test
    void headerOfSetFile() {
        var h = pl.nauka.material.MaterialFiles.header("# nazwa: Słówka\n# w-obie-strony: tak\n# poziom: A1\n# tagi: dom, zwierzęta\n# komentarz\nkot = cat\n", "x");
        assertEquals("Słówka", h.name());
        assertTrue(h.reverse());
        assertEquals("A1", h.level());
        assertEquals(List.of("dom", "zwierzęta"), h.tags());
        assertEquals("# komentarz\nkot = cat", h.body());
        assertEquals("# nazwa: Słówka\n# w-obie-strony: tak\n# poziom: A1\n# tagi: dom, zwierzęta\nkot = cat\n",
            pl.nauka.material.MaterialFiles.withHeader("Słówka", true, "A1", List.of("dom", "zwierzęta"), "kot = cat"));
    }
}
