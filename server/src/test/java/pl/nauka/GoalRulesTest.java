package pl.nauka;

import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Zasady celu: walidacja ustawień (R-54–R-56) i wskaźniki liczone z postępu (R-37). */
@SpringBootTest(properties = {
    "nauka.admin.password=test-haslo-123",
    "spring.datasource.url=jdbc:sqlite:target/test-${random.uuid}.db",
    "server.servlet.session.cookie.secure=false",
    "nauka.test.context=goal-rules"
})
@AutoConfigureMockMvc
class GoalRulesTest {

    @Autowired
    MockMvc mvc;

    static MockHttpServletRequestBuilder admin(MockHttpServletRequestBuilder b, String body) {
        return b.with(csrf()).with(user("rodzic").roles("ADMIN")).contentType(MediaType.APPLICATION_JSON).content(body);
    }

    static final String OK = "\"areaId\":\"angielski\",\"name\":\"Cel\",\"setIds\":[\"be\"]";

    @ParameterizedTest(name = "[R-54][R-55][R-56] serwer odrzuca ustawienie celu spoza zakresu: {0}")
    @ValueSource(strings = {
        "{\"areaId\":\"angielski\",\"setIds\":[\"be\"]}",
        "{\"areaId\":\"angielski\",\"name\":\" \",\"setIds\":[\"be\"]}",
        "{\"areaId\":\"nie-ma\",\"name\":\"Cel\",\"setIds\":[\"be\"]}",
        "{\"areaId\":\"angielski\",\"name\":\"Cel\",\"setIds\":[]}",
        "{\"areaId\":\"angielski\",\"name\":\"Cel\"}",
        "{\"areaId\":\"angielski\",\"name\":\"Cel\",\"setIds\":[\"tab\"]}",
        "{" + OK + ",\"need\":0}", "{" + OK + ",\"need\":21}",
        "{" + OK + ",\"sayTries\":-1}", "{" + OK + ",\"sayTries\":11}",
        "{" + OK + ",\"poolSize\":0}",
        "{" + OK + ",\"masteredLevel\":0}", "{" + OK + ",\"masteredLevel\":6}",
        "{" + OK + ",\"targets\":{\"masteredPct\":101}}", "{" + OK + ",\"targets\":{\"testScore\":-5}}",
        "{" + OK + ",\"targets\":{\"practicedPct\":120}}", "{" + OK + ",\"targets\":{\"maxErrorPct7d\":101}}",
        "{" + OK + ",\"targets\":{\"practiceDays\":0}}", "{" + OK + ",\"targets\":{\"practiceDays\":61}}",
        "{" + OK + ",\"options\":{\"learnOrder\":\"wspak\"}}", "{" + OK + ",\"options\":{\"testOrder\":\"mieszane\"}}",
        "{" + OK + ",\"options\":{\"answerLearn\":\"glos\"}}", "{" + OK + ",\"options\":{\"answerTest\":\"glos\"}}",
        "{" + OK + ",\"options\":{\"roundSize\":1}}", "{" + OK + ",\"options\":{\"roundSize\":31}}",
        "{" + OK + ",\"options\":{\"testLen\":0}}", "{" + OK + ",\"options\":{\"testLen\":501}}",
        "{" + OK + ",\"options\":{\"typeFromLevel\":6}}", "{" + OK + ",\"options\":{\"typeFromLevel\":-1}}",
    })
    void rejectsOutOfRange(String body) throws Exception {
        mvc.perform(admin(post("/api/goals"), body)).andExpect(status().isBadRequest());
    }

    @Test
    @DisplayName("[R-69] efekty dźwiękowe: domyślnie włączone (także w starych celach bez opcji), rodzic może wyłączyć")
    void soundsOption() throws Exception {
        mvc.perform(admin(post("/api/goals"), "{" + OK + "}")).andExpect(jsonPath("$.goal.options.sounds").value(true));
        mvc.perform(admin(post("/api/goals"), "{" + OK + ",\"options\":{\"allowTypo\":true}}")).andExpect(jsonPath("$.goal.options.sounds").value(true));
        mvc.perform(admin(post("/api/goals"), "{" + OK + ",\"options\":{\"sounds\":false}}"))
            .andExpect(jsonPath("$.goal.options.sounds").value(false))
            .andExpect(jsonPath("$.goal.options.allowTypo").value(false));
        mvc.perform(get("/api/home")).andExpect(jsonPath("$[?(@.areaId=='angielski')].goal.goal.options.sounds").value(false));
    }

    @Test
    @DisplayName("[R-37] zmiana stanu i wymowy: błędne wartości 400, nieznany cel 404, tylko rodzic")
    void statusAndSayErrors() throws Exception {
        String id = JsonPath.read(mvc.perform(admin(post("/api/goals"), "{" + OK + "}")).andReturn().getResponse().getContentAsString(), "$.goal.id").toString();
        mvc.perform(admin(put("/api/goals/" + id + "/status"), "{\"status\":\"skasowany\"}")).andExpect(status().isBadRequest());
        mvc.perform(admin(put("/api/goals/9999/status"), "{\"status\":\"aktywny\"}")).andExpect(status().isNotFound());
        mvc.perform(admin(put("/api/goals/" + id + "/say"), "{}")).andExpect(status().isBadRequest());
        mvc.perform(admin(put("/api/goals/" + id + "/say"), "{\"sayTries\":11}")).andExpect(status().isBadRequest());
        mvc.perform(admin(put("/api/goals/9999/say"), "{\"sayTries\":3}")).andExpect(status().isNotFound());
        // R-82: sposób odpowiadania w istniejącym celu — zmienia tylko podane pole, reszta opcji zostaje
        String przed = mvc.perform(get("/api/goals?student=1").with(user("rodzic").roles("ADMIN"))).andReturn().getResponse().getContentAsString();
        Object runda = JsonPath.read(przed, "$[?(@.goal.id==" + id + ")].goal.options.roundSize");
        mvc.perform(admin(put("/api/goals/" + id + "/odpowiadanie"), "{\"answerLearn\":\"wybor\"}"))
            .andExpect(jsonPath("$.goal.options.answerLearn").value("wybor"))
            .andExpect(jsonPath("$.goal.options.answerTest").value("mieszane"));
        mvc.perform(admin(put("/api/goals/" + id + "/odpowiadanie"), "{\"answerTest\":\"wybor\"}"))
            .andExpect(jsonPath("$.goal.options.answerLearn").value("wybor"))
            .andExpect(jsonPath("$.goal.options.answerTest").value("wybor"));
        mvc.perform(get("/api/goals?student=1").with(user("rodzic").roles("ADMIN")))
            .andExpect(jsonPath("$[?(@.goal.id==" + id + ")].goal.options.roundSize").value(runda));
        mvc.perform(admin(put("/api/goals/" + id + "/odpowiadanie"), "{\"answerLearn\":\"zgadywanie\"}")).andExpect(status().isBadRequest());
        mvc.perform(admin(put("/api/goals/9999/odpowiadanie"), "{\"answerLearn\":\"wybor\"}")).andExpect(status().isNotFound());
        // R-83: pozostałe ustawienia celu — tylko podane pola, materiał zostaje
        mvc.perform(admin(put("/api/goals/" + id + "/ustawienia"),
                "{\"name\":\"Nowa nazwa\",\"need\":2,\"dueDate\":\"2027-01-31\",\"options\":{\"roundSize\":25,\"allowTypo\":true},"
                + "\"targets\":{\"masteredPct\":90,\"testScore\":70}}"))
            .andExpect(jsonPath("$.goal.name").value("Nowa nazwa"))
            .andExpect(jsonPath("$.goal.need").value(2))
            .andExpect(jsonPath("$.goal.dueDate").value("2027-01-31"))
            .andExpect(jsonPath("$.goal.options.roundSize").value(25))
            .andExpect(jsonPath("$.goal.options.allowTypo").value(true))
            .andExpect(jsonPath("$.goal.options.answerTest").value("wybor"))      // z R-82 — nie zmienione
            .andExpect(jsonPath("$.goal.targets.masteredPct").value(90))
            .andExpect(jsonPath("$.goal.setIds[0]").value("be"));
        mvc.perform(admin(put("/api/goals/" + id + "/ustawienia"), "{\"dueDate\":\"\"}"))
            .andExpect(jsonPath("$.goal.dueDate").value(org.hamcrest.Matchers.nullValue()))
            .andExpect(jsonPath("$.goal.name").value("Nowa nazwa"));
        mvc.perform(admin(put("/api/goals/" + id + "/ustawienia"), "{\"need\":21}")).andExpect(status().isBadRequest());
        mvc.perform(admin(put("/api/goals/" + id + "/ustawienia"), "{\"options\":{\"roundSize\":31}}")).andExpect(status().isBadRequest());
        mvc.perform(admin(put("/api/goals/" + id + "/ustawienia"), "{\"name\":\" \"}")).andExpect(status().isBadRequest());
        mvc.perform(admin(put("/api/goals/9999/ustawienia"), "{\"need\":2}")).andExpect(status().isNotFound());
        mvc.perform(get("/api/goals/9999/items")).andExpect(status().isNotFound());
        mvc.perform(put("/api/goals/" + id + "/status").with(csrf()).contentType(MediaType.APPLICATION_JSON).content("{\"status\":\"zakończony\"}"))
            .andExpect(status().is3xxRedirection());
        // ponowne ustawienie jako bieżący kończy inny aktywny cel w tym obszarze
        String id2 = JsonPath.read(mvc.perform(admin(post("/api/goals"), "{" + OK + "}")).andReturn().getResponse().getContentAsString(), "$.goal.id").toString();
        mvc.perform(admin(put("/api/goals/" + id + "/status"), "{\"status\":\"aktywny\"}")).andExpect(jsonPath("$.goal.status").value("aktywny"));
        mvc.perform(get("/api/goals?student=1").with(user("rodzic").roles("ADMIN")))
            .andExpect(jsonPath("$[?(@.goal.id==" + id2 + ")].goal.status").value("zakończony"));
    }

    @Test
    @DisplayName("[R-37] wskaźniki celu: opanowane, przećwiczone, wynik testu, dni ćwiczeń, błędy w tygodniu → cel osiągnięty")
    void metricsReachGoal() throws Exception {
        String g = mvc.perform(admin(post("/api/goals"), "{\"areaId\":\"angielski\",\"name\":\"Wskaźniki\",\"setIds\":[\"be\"],\"need\":2,\"masteredLevel\":3,"
            + "\"targets\":{\"masteredPct\":50,\"practicedPct\":50,\"testScore\":80,\"practiceDays\":1,\"maxErrorPct7d\":20}}"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.achieved").value(false))
            .andExpect(jsonPath("$.metrics[?(@.id=='test')].met").value(false))
            .andReturn().getResponse().getContentAsString();
        String id = JsonPath.read(g, "$.goal.id").toString();
        List<String> keys = JsonPath.read(mvc.perform(get("/api/goals/" + id + "/items")).andReturn().getResponse().getContentAsString(), "$[*].key");

        // połowa pytań: 3 dobre odpowiedzi (poziom 3, przećwiczone ≥ 2 razy)
        List<String> ev = new ArrayList<>();
        String now = Instant.now().toString();
        for (int i = 0; i < keys.size() / 2; i++)
            for (int r = 0; r < 3; r++)
                ev.add("{\"id\":\"m-" + i + "-" + r + "\",\"setId\":\"be\",\"itemKey\":" + com.fasterxml.jackson.databind.json.JsonMapper.builder().build().writeValueAsString(keys.get(i))
                    + ",\"correct\":true,\"at\":\"" + now + "\"}");
        mvc.perform(post("/api/events").with(csrf()).contentType(MediaType.APPLICATION_JSON).content("[" + String.join(",", ev) + "]"))
            .andExpect(status().isOk());
        mvc.perform(get("/api/home"))
            .andExpect(jsonPath("$[0].goal.metrics[?(@.id=='opanowane')].met").value(true))
            .andExpect(jsonPath("$[0].goal.metrics[?(@.id=='przecwiczone')].met").value(true))
            .andExpect(jsonPath("$[0].goal.metrics[?(@.id=='dni')].value").value(1))
            .andExpect(jsonPath("$[0].goal.metrics[?(@.id=='bledy')].value").value(0))
            .andExpect(jsonPath("$[0].goal.achieved").value(false));
        // test 9/10 → 90% ≥ 80% → wszystkie wskaźniki spełnione
        mvc.perform(post("/api/sessions").with(csrf()).contentType(MediaType.APPLICATION_JSON).content(
            "{\"id\":\"t-1\",\"setIds\":[\"be\"],\"mode\":\"test\",\"questions\":10,\"correct\":9,\"startedAt\":\"" + now + "\",\"endedAt\":\"" + Instant.now() + "\"}"))
            .andExpect(jsonPath("$.added").value(true));
        mvc.perform(get("/api/home"))
            .andExpect(jsonPath("$[0].goal.metrics[?(@.id=='test')].value").value(90))
            .andExpect(jsonPath("$[0].goal.achieved").value(true))
            .andExpect(jsonPath("$[0].goal.progressPct").value(100));
        // jeden błąd na 19 odpowiedzi ≈ 5% ≤ 20% — nadal spełnione
        mvc.perform(post("/api/events").with(csrf()).contentType(MediaType.APPLICATION_JSON).content(
            "[{\"id\":\"bad-1\",\"setId\":\"be\",\"itemKey\":" + com.fasterxml.jackson.databind.json.JsonMapper.builder().build().writeValueAsString(keys.get(0))
                + ",\"correct\":false,\"at\":\"" + Instant.now() + "\"}]"));
        mvc.perform(get("/api/home")).andExpect(jsonPath("$[0].goal.metrics[?(@.id=='bledy')].met").value(true));
    }
}
