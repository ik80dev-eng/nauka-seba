package pl.nauka;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import pl.nauka.material.SetParser;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SetParserTest {

    @Test
    @DisplayName("[R-02] pełny format linijki")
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
    @DisplayName("[R-02] odwrotnie: słówka w obie strony, bez zdań z luką")
    void reverseAddsBackwardItemsExceptGaps() {
        SetParser.Result r = SetParser.parse("kot = cat\nI ___ ten. = am", true);
        assertEquals(3, r.items().size());
        assertTrue(r.items().get(1).reversed());
        assertEquals("cat", r.items().get(1).question());
    }

    @Test
    @DisplayName("[R-03] błędne linijki zgłaszane, komentarze pomijane")
    void reportsErrorsAndSkipsComments() {
        SetParser.Result r = SetParser.parse("# komentarz\n// też\n\nbez znaku\nkot - cat\n = pusto", false);
        assertEquals(1, r.items().size());
        assertEquals(2, r.errors().size());
        assertEquals(4, r.errors().get(0).line());
    }

    /** Każdy zestaw z materiału startowego parsuje się bez błędów (np. „=” w pytaniu rozbiłoby linię). */
    @Test
    @DisplayName("[R-01] materiał startowy wczytuje się bez błędów")
    void seedSetsParseWithoutErrors() throws Exception {
        com.fasterxml.jackson.databind.JsonNode root = new com.fasterxml.jackson.databind.ObjectMapper()
            .readTree(getClass().getResourceAsStream("/seed/materials.json"));
        for (com.fasterxml.jackson.databind.JsonNode s : root.path("sets")) {
            SetParser.Result r = SetParser.parse(s.path("text").asText(), s.path("reverse").asBoolean(false));
            assertEquals(List.of(), r.errors(), "zestaw " + s.path("id").asText());
            assertTrue(r.items().stream().allMatch(it -> !it.wrong().contains(it.answers().get(0))), "zestaw " + s.path("id").asText());
        }
    }
}
