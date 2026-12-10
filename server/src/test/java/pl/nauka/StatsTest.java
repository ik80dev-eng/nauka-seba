package pl.nauka;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.time.Instant;
import java.time.temporal.ChronoUnit;

import static org.hamcrest.Matchers.hasSize;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = {
    "nauka.admin.password=test-haslo-123",
    "spring.datasource.url=jdbc:sqlite:target/test-${random.uuid}.db",
    "server.servlet.session.cookie.secure=false",
    "nauka.test.context=stats"   // osobny kontekst = osobna, pusta baza (inne testy też odpowiadają na pdz)
})
@AutoConfigureMockMvc
class StatsTest {

    @Autowired
    MockMvc mvc;

    private String ev(String id, String key, boolean ok, String at) {
        return "{\"id\":\"" + id + "\",\"setId\":\"pdz\",\"itemKey\":\"" + key + "\",\"correct\":" + ok + ",\"at\":\"" + at + "\"}";
    }

    @Test
    @DisplayName("[R-18][R-50] statystyki: co opanowane, co do powtórki")
    void statsShowWhatIsMasteredAndWhatToRepeat() throws Exception {
        mvc.perform(get("/api/stats")).andExpect(status().is3xxRedirection());   // tylko rodzic

        // pdz ma 9 pytań; klucze jak w aplikacji: „pytanie→odpowiedź”
        String body = mvc.perform(get("/api/sets/pdz")).andReturn().getResponse().getContentAsString();
        var items = new com.fasterxml.jackson.databind.ObjectMapper().readTree(body).path("items");
        String now = Instant.now().toString(), old = Instant.now().minus(3, ChronoUnit.DAYS).toString();
        StringBuilder events = new StringBuilder("[");
        int n = 0;
        // 8 pytań na poziom 3 (3 dobre), jedno źle 2× → do powtórki
        for (int i = 0; i < 8; i++) for (int r = 0; r < 3; r++) {
            if (n++ > 0) events.append(',');
            events.append(ev("e" + i + "-" + r, items.get(i).path("key").asText(), true, r == 0 ? old : now));
        }
        events.append(',').append(ev("bad1", items.get(8).path("key").asText(), false, now));
        events.append(',').append(ev("bad2", items.get(8).path("key").asText(), false, now)).append(']');
        mvc.perform(post("/api/events").with(csrf()).contentType(MediaType.APPLICATION_JSON).content(events.toString()))
            .andExpect(jsonPath("$.added").value(26));

        mvc.perform(get("/api/stats").with(user("rodzic").roles("ADMIN")))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.summary.mastered").value(8))
            .andExpect(jsonPath("$.summary.answers7").value(26))
            .andExpect(jsonPath("$.summary.accuracy7").value(92))
            .andExpect(jsonPath("$.activity", hasSize(30)))
            .andExpect(jsonPath("$.activity[29].correct").value(16))
            .andExpect(jsonPath("$.activity[29].wrong").value(2))
            .andExpect(jsonPath("$.weak", hasSize(1)))
            .andExpect(jsonPath("$.weak[0].bad").value(2))
            // Matematyka → Cechy podzielności → zestaw pdz: 8/9 = 89% opanowane, błędów w tygodniu 2/26 = 8% → opanowany
            .andExpect(jsonPath("$.areas[?(@.id=='matematyka')].children[?(@.id=='podzielnosc')].children[0].masteredPct").value(89))
            .andExpect(jsonPath("$.areas[?(@.id=='matematyka')].children[?(@.id=='podzielnosc')].children[0].status").value("opanowany"))
            .andExpect(jsonPath("$.areas[?(@.id=='matematyka')].children[?(@.id=='tabliczka')].status").value("nierozpoczety"))
            .andExpect(jsonPath("$.summary.setsByStatus.opanowany").value(1));
        mvc.perform(get("/api/stats/students").with(user("rodzic").roles("ADMIN"))).andExpect(jsonPath("$[0].id").value(1));
    }
}
