package pl.nauka;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** R-70…R-73: kolejka celów, cel z pytań, kopia celu, plan dzienny, podpowiedzi. */
@SpringBootTest(properties = {
    "nauka.admin.password=test-haslo-123",
    "spring.datasource.url=jdbc:sqlite:target/test-${random.uuid}.db",
    "server.servlet.session.cookie.secure=false",
    "nauka.test.context=goal-plan"
})
@AutoConfigureMockMvc
class GoalPlanTest {

    @Autowired MockMvc mvc;
    @Autowired ObjectMapper json;
    @Autowired JdbcTemplate jdbc;

    private MockHttpServletRequestBuilder admin(MockHttpServletRequestBuilder r) {
        return r.with(csrf()).with(user("rodzic").roles("ADMIN")).contentType(MediaType.APPLICATION_JSON);
    }

    private JsonNode call(MockHttpServletRequestBuilder r, Object body) throws Exception {
        if (body != null) r.content(json.writeValueAsString(body));
        String s = mvc.perform(admin(r)).andExpect(status().isOk()).andReturn().getResponse().getContentAsString(StandardCharsets.UTF_8);
        return s.isEmpty() ? null : json.readTree(s);
    }

    private long goal(Map<String, Object> body) throws Exception {
        return call(post("/api/goals"), body).path("goal").path("id").asLong();
    }

    private void answers(String set, List<String> keys, boolean ok, boolean learned) throws Exception {
        StringBuilder s = new StringBuilder("[");
        for (String k : keys) {
            if (s.length() > 1) s.append(',');
            s.append(json.writeValueAsString(Map.of("id", java.util.UUID.randomUUID().toString(), "setId", set, "itemKey", k,
                "correct", ok, "at", Instant.now().toString(), "learned", learned)));
        }
        mvc.perform(post("/api/events").with(csrf()).contentType(MediaType.APPLICATION_JSON).content(s.append(']').toString()))
            .andExpect(status().isOk());
    }

    private String goalStatus(long id) {
        return jdbc.queryForObject("SELECT status FROM goal WHERE id = ?", String.class, id);
    }

    private List<String> keys(String set) throws Exception {
        JsonNode items = json.readTree(mvc.perform(get("/api/sets/" + set)).andReturn().getResponse().getContentAsString(StandardCharsets.UTF_8)).path("items");
        List<String> out = new java.util.ArrayList<>();
        items.forEach(i -> out.add(i.path("key").asText()));
        return out;
    }

    @Test
    void kolejkaCelowCelZPytanKopiaPlanIPodpowiedzi() throws Exception {
        // kolejka: A bieżący, B i C czekają; C przesunięty przed B
        long a = goal(Map.of("areaId", "angielski", "name", "A", "setIds", List.of("be"), "need", 1, "targets", Map.of("masteredPct", 100)));
        long b = goal(Map.of("areaId", "angielski", "name", "B", "setIds", List.of("s"), "queue", true, "targets", Map.of("masteredPct", 100)));
        long c = goal(Map.of("areaId", "angielski", "name", "C", "setIds", List.of("es"), "queue", true, "targets", Map.of("practiceDays", 1)));
        assertThat(List.of(goalStatus(a), goalStatus(b), goalStatus(c))).containsExactly("aktywny", "zaplanowany", "zaplanowany");
        JsonNode list = call(put("/api/goals/" + c + "/move"), Map.of("dir", -1));
        assertThat(jdbc.queryForObject("SELECT queue_pos FROM goal WHERE id = ?", Integer.class, c)).isEqualTo(1);
        assertThat(list).hasSize(3);
        mvc.perform(get("/api/home")).andExpect(jsonPath("$[0].goal.goal.name").value("A"));   // uczeń widzi tylko bieżący

        // A osiągnięty ręcznie → startuje C; C osiąga wskaźnik (1 dzień ćwiczeń) → sam przechodzi w „osiągnięty”, startuje B
        call(put("/api/goals/" + a + "/status"), Map.of("status", "osiągnięty"));
        assertThat(goalStatus(c)).isEqualTo("aktywny");
        answers("es", keys("es").subList(0, 1), true, false);
        mvc.perform(get("/api/home")).andExpect(jsonPath("$[0].goal.goal.name").value("B"));
        assertThat(List.of(goalStatus(c), goalStatus(b))).containsExactly("osiągnięty", "aktywny");

        // cel z wybranych pytań (polski), z terminem: plan dzienny
        List<String> ou = keys("pl-o-u");
        String due = LocalDate.now(ZoneId.of("Europe/Warsaw")).plusDays(4).toString();
        List<Map<String, String>> picked = ou.subList(0, 12).stream().map(k -> Map.of("setId", "pl-o-u", "key", k)).toList();
        long p = goal(Map.of("areaId", "polski", "name", "Ó i U", "items", picked, "need", 1, "dueDate", due,
            "targets", Map.of("masteredPct", 80, "testScore", 90)));
        JsonNode items = json.readTree(mvc.perform(get("/api/goals/" + p + "/items")).andReturn().getResponse().getContentAsString(StandardCharsets.UTF_8));
        assertThat(items).hasSize(12);
        JsonNode v = call(get("/api/goals?student=1"), null);
        JsonNode pv = null;
        for (JsonNode x : v) if (x.path("goal").path("id").asLong() == p) pv = x;
        assertThat(pv.path("goal").path("setIds").get(0).asText()).isEqualTo("pl-o-u");
        // 5 dni łącznie z dzisiaj, ostatni na test → 4 dni nauki po 3 pytania
        assertThat(pv.path("plan").path("daysLeft").asInt()).isEqualTo(5);
        assertThat(pv.path("plan").path("perDay").asInt()).isEqualTo(3);
        assertThat(pv.path("plan").path("onTrack").isNull()).isTrue();
        answers("pl-o-u", ou.subList(0, 2), true, true);
        v = call(get("/api/goals?student=1"), null);
        for (JsonNode x : v) if (x.path("goal").path("id").asLong() == p) pv = x;
        assertThat(pv.path("plan").path("learnedToday").asInt()).isEqualTo(2);
        assertThat(pv.path("plan").path("remaining").asInt()).isEqualTo(10);
        assertThat(pv.path("plan").path("pace").asDouble()).isEqualTo(2.0);
        assertThat(pv.path("plan").path("onTrack").asBoolean()).isFalse();   // 2 dziennie × 4 dni < 10

        // podpowiedzi: zagrożony termin; słabe pytania → gotowy cel z nich
        answers("pl-o-u", ou.subList(2, 8), false, false);
        JsonNode sug = call(get("/api/stats/suggestions?student=1"), null);
        List<String> kinds = new java.util.ArrayList<>();
        sug.forEach(x -> kinds.add(x.path("kind").asText()));
        assertThat(kinds).contains("tempo", "slabe");
        JsonNode weak = null;
        for (JsonNode x : sug) if (x.path("kind").asText().equals("slabe")) weak = x.path("action");
        assertThat(weak.path("areaId").asText()).isEqualTo("polski");
        assertThat(weak.path("items")).hasSize(6);

        // kopia celu dla drugiego ucznia — do kolejki nie trafia, bo uczeń nie ma bieżącego celu w obszarze
        jdbc.update("INSERT INTO student(id, name) VALUES (2, 'Ola')");
        JsonNode copy = call(post("/api/goals/" + p + "/copy"), Map.of("studentId", 2, "queue", true));
        assertThat(copy.path("goal").path("studentId").asLong()).isEqualTo(2);
        assertThat(copy.path("goal").path("status").asText()).isEqualTo("aktywny");
        assertThat(copy.path("goal").path("items")).hasSize(12);
        assertThat(copy.path("learned").asInt()).isZero();
        mvc.perform(post("/api/goals/" + p + "/copy").with(csrf()).contentType(MediaType.APPLICATION_JSON).content("{\"studentId\":2}"))
            .andExpect(status().is3xxRedirection());

        // poprawka treści przenosi klucz w celu z pytań (R-69 + R-71)
        long own = goal(Map.of("areaId", "angielski", "name", "Moje", "items", List.of(Map.of("setId", "be", "key", "I ___ happy.→am")), "queue", true));
        call(post("/api/sets/be/copy"), Map.of("id", "be2"));
        assertThat(own).isPositive();
        jdbc.update("UPDATE goal SET item_keys = '[{\"setId\":\"be2\",\"key\":\"I ___ happy.→am\"}]', set_ids = '[\"be2\"]' WHERE id = ?", own);
        String text = json.readTree(mvc.perform(get("/api/sets/be2")).andReturn().getResponse().getContentAsString(StandardCharsets.UTF_8)).path("text").asText();
        call(put("/api/sets/be2"), Map.of("topicId", "czasowniki", "name", "be2", "text", text.replace("I ___ happy.", "I ___ so happy.")));
        assertThat(jdbc.queryForObject("SELECT item_keys FROM goal WHERE id = ?", String.class, own)).contains("I ___ so happy.→am");
    }
}
