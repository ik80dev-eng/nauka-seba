package pl.nauka;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import java.util.stream.Collectors;
import java.util.stream.IntStream;

import static org.hamcrest.Matchers.hasSize;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Postęp i zdarzenia odpowiedzi na serwerze (R-19, R-25, R-36, R-39). */
@SpringBootTest(properties = {
    "nauka.admin.password=test-haslo-123",
    "spring.datasource.url=jdbc:sqlite:target/test-${random.uuid}.db",
    "server.servlet.session.cookie.secure=false",
    "nauka.test.context=progress"
})
@AutoConfigureMockMvc
class ProgressTest {

    @Autowired
    MockMvc mvc;

    static MockHttpServletRequestBuilder json(MockHttpServletRequestBuilder b, String body) {
        return b.with(csrf()).contentType(MediaType.APPLICATION_JSON).content(body);
    }

    static String event(String id, String key, boolean ok, Boolean learned) {
        return "{\"id\":\"" + id + "\",\"setId\":\"be\",\"itemKey\":\"" + key + "\",\"correct\":" + ok
            + ",\"at\":\"2026-12-01T10:00:0" + id.length() % 10 + "Z\"" + (learned == null ? "" : ",\"learned\":" + learned) + "}";
    }

    @Test
    @DisplayName("[R-19][R-25] poziom pytania na serwerze: dobra +1, błąd −2, zakres 0–5")
    void levelRules() throws Exception {
        // 6 dobrych → 5 (nie więcej), potem błąd → 3, dwa błędy → 0 (nie mniej)
        String batch = IntStream.range(0, 6).mapToObj(i -> event("lv-ok-" + i, "k1", true, null)).collect(Collectors.joining(","));
        mvc.perform(json(post("/api/events"), "[" + batch + "]")).andExpect(jsonPath("$.added").value(6));
        mvc.perform(get("/api/progress?set=be")).andExpect(jsonPath("$[?(@.itemKey=='k1')].level").value(5));
        mvc.perform(json(post("/api/events"), "[" + event("lv-bad-1", "k1", false, null) + "]"));
        mvc.perform(get("/api/progress?set=be")).andExpect(jsonPath("$[?(@.itemKey=='k1')].level").value(3))
            .andExpect(jsonPath("$[?(@.itemKey=='k1')].ok").value(6)).andExpect(jsonPath("$[?(@.itemKey=='k1')].bad").value(1));
        mvc.perform(json(post("/api/events"), "[" + event("lv-bad-2", "k1", false, null) + "," + event("lv-bad-3", "k1", false, null) + "]"));
        mvc.perform(get("/api/progress?set=be")).andExpect(jsonPath("$[?(@.itemKey=='k1')].level").value(0));
        // inny zestaw nie wchodzi do filtra ?set=
        mvc.perform(get("/api/progress?set=s")).andExpect(jsonPath("$", hasSize(0)));
    }

    @Test
    @DisplayName("[R-36] odpowiedzi wysłane ponownie po pracy offline liczą się raz; czas odpowiedzi z urządzenia")
    void resentEventsCountOnce() throws Exception {
        String e = "[" + event("dup-1", "k2", true, null) + "," + event("dup-2", "k2", true, null) + "]";
        mvc.perform(json(post("/api/events"), e)).andExpect(jsonPath("$.received").value(2)).andExpect(jsonPath("$.added").value(2));
        mvc.perform(json(post("/api/events"), e)).andExpect(jsonPath("$.received").value(2)).andExpect(jsonPath("$.added").value(0));
        mvc.perform(get("/api/progress")).andExpect(jsonPath("$[?(@.itemKey=='k2')].ok").value(2));
        // bez czasu: serwer wpisuje własny
        mvc.perform(json(post("/api/events"), "[{\"id\":\"no-at\",\"setId\":\"be\",\"itemKey\":\"k5\",\"correct\":true}]"))
            .andExpect(jsonPath("$.added").value(1));
    }

    @Test
    @DisplayName("[R-39] pytanie poznane tylko po dobrej odpowiedzi z oznaczeniem „learned”, poznanie się nie cofa")
    void learnedOnlyWhenCorrect() throws Exception {
        mvc.perform(json(post("/api/events"), "[" + event("ln-1", "k3", false, true) + "]"));
        mvc.perform(get("/api/progress")).andExpect(jsonPath("$[?(@.itemKey=='k3')].learned").value(false));
        mvc.perform(json(post("/api/events"), "[" + event("ln-2", "k3", true, true) + "," + event("ln-3", "k3", false, false) + "]"));
        mvc.perform(get("/api/progress")).andExpect(jsonPath("$[?(@.itemKey=='k3')].learned").value(true));
    }

    @Test
    @DisplayName("[R-36] błędne dane odrzucane (400), żeby nie blokowały kolejki; odpowiedzi usuniętego ucznia przyjęte i pominięte")
    void validation() throws Exception {
        mvc.perform(json(post("/api/events"), "[{\"id\":\"\",\"setId\":\"be\",\"itemKey\":\"x\",\"correct\":true}]")).andExpect(status().isBadRequest());
        mvc.perform(json(post("/api/events"), "[{\"id\":\"a\",\"setId\":\" \",\"itemKey\":\"x\",\"correct\":true}]")).andExpect(status().isBadRequest());
        mvc.perform(json(post("/api/events"), "[{\"id\":\"a\",\"setId\":\"be\",\"correct\":true}]")).andExpect(status().isBadRequest());
        String za = IntStream.range(0, 1001).mapToObj(i -> event("big-" + i, "k", true, null)).collect(Collectors.joining(","));
        mvc.perform(json(post("/api/events"), "[" + za + "]")).andExpect(status().isBadRequest());
        mvc.perform(json(post("/api/events"), "[" + event("gone-1", "k4", true, null) + "]").header("X-Student", "999"))
            .andExpect(jsonPath("$.received").value(1)).andExpect(jsonPath("$.added").value(0));

        String ok = "\"setIds\":[\"be\"],\"startedAt\":\"2026-12-01T10:00:00Z\",\"endedAt\":\"2026-12-01T10:05:00Z\"";
        mvc.perform(json(post("/api/sessions"), "{\"id\":\"s1\",\"mode\":\"nauka\",\"questions\":5,\"correct\":4," + ok + "}"))
            .andExpect(jsonPath("$.added").value(true));
        mvc.perform(json(post("/api/sessions"), "{\"id\":\"s1\",\"mode\":\"nauka\",\"questions\":5,\"correct\":4," + ok + "}"))
            .andExpect(jsonPath("$.added").value(false));
        mvc.perform(json(post("/api/sessions"), "{\"id\":\"s2\",\"mode\":\"test\",\"questions\":5,\"correct\":5," + ok + "}").header("X-Student", "999"))
            .andExpect(jsonPath("$.added").value(false));
        mvc.perform(json(post("/api/sessions"), "{\"id\":\"\",\"mode\":\"nauka\",\"questions\":1,\"correct\":1," + ok + "}")).andExpect(status().isBadRequest());
        mvc.perform(json(post("/api/sessions"), "{\"id\":\"s3\",\"mode\":\"nauka\",\"questions\":1,\"correct\":1,\"setIds\":[],"
            + "\"startedAt\":\"a\",\"endedAt\":\"b\"}")).andExpect(status().isBadRequest());
        mvc.perform(json(post("/api/sessions"), "{\"id\":\"s4\",\"mode\":\"gra\",\"questions\":1,\"correct\":1," + ok + "}")).andExpect(status().isBadRequest());
        mvc.perform(json(post("/api/sessions"), "{\"id\":\"s5\",\"mode\":\"test\",\"questions\":1,\"correct\":2," + ok + "}")).andExpect(status().isBadRequest());
        mvc.perform(json(post("/api/sessions"), "{\"id\":\"s6\",\"mode\":\"test\",\"questions\":-1,\"correct\":0," + ok + "}")).andExpect(status().isBadRequest());
        mvc.perform(json(post("/api/sessions"), "{\"id\":\"s7\",\"mode\":\"test\",\"questions\":1,\"correct\":1,\"setIds\":[\"be\"],\"startedAt\":\"\",\"endedAt\":\"x\"}"))
            .andExpect(status().isBadRequest());
    }
}
