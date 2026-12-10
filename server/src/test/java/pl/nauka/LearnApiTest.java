package pl.nauka;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultMatcher;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import pl.nauka.goal.GoalService;
import pl.nauka.learn.AnswerCheck;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.httpBasic;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** R-71: cała funkcjonalność przez REST — nauka i test liczone na serwerze, zmiany celów i zestawów, HTTP Basic, opis OpenAPI. */
@SpringBootTest(properties = {
    "nauka.admin.password=test-haslo-123",
    "spring.datasource.url=jdbc:sqlite:target/test-${random.uuid}.db",
    "server.servlet.session.cookie.secure=false",
    "nauka.test.context=learn"
})
@AutoConfigureMockMvc
class LearnApiTest {

    @Autowired
    MockMvc mvc;

    final ObjectMapper json = new ObjectMapper();

    static MockHttpServletRequestBuilder admin(MockHttpServletRequestBuilder b, String body) {
        return b.with(csrf()).with(user("rodzic").roles("ADMIN")).contentType(MediaType.APPLICATION_JSON).content(body);
    }

    JsonNode call(MockHttpServletRequestBuilder b, ResultMatcher expect) throws Exception {
        String s = mvc.perform(b).andExpect(expect).andReturn().getResponse().getContentAsString();
        return s.isBlank() ? null : json.readTree(s);
    }

    JsonNode ok(MockHttpServletRequestBuilder b) throws Exception {
        return call(b, status().isOk());
    }

    /** Uczeń: bez logowania, z CSRF jak aplikacja w przeglądarce. */
    static MockHttpServletRequestBuilder uczen(MockHttpServletRequestBuilder b) {
        return b.with(csrf());
    }

    static MockHttpServletRequestBuilder odp(long goal, String v) {
        return uczen(post("/api/nauka/" + goal + "/odpowiedz")).contentType(MediaType.APPLICATION_JSON).content("{\"odpowiedz\":\"" + v + "\"}");
    }

    long zestawICel(String setId, String text, String opcje) throws Exception {
        ok(admin(put("/api/sets/" + setId), "{\"topicId\":\"slowka\",\"name\":\"" + setId + "\",\"reverse\":false,\"text\":\"" + text + "\"}"));
        JsonNode g = ok(admin(post("/api/goals"), "{\"areaId\":\"angielski\",\"name\":\"API " + setId + "\",\"setIds\":[\"" + setId + "\"],"
            + "\"need\":1,\"options\":{" + opcje + "}}"));
        return g.path("goal").path("id").asLong();
    }

    @Test
    @DisplayName("[R-71][R-56][R-67] sprawdzanie odpowiedzi na serwerze jak w „Ćwicz”: liczby, godziny, polskie litery, literówka, zegar")
    void answerCheck() {
        AnswerCheck d = new AnswerCheck(GoalService.Options.DEFAULT);
        assertThat(d.isRight("Ile?", List.of("2500"), "2 500")).isTrue();
        assertThat(d.isRight("Ile?", List.of("1.5"), "1,5")).isTrue();
        assertThat(d.isRight("Która?", List.of("3:15"), "03.15")).isTrue();
        assertThat(d.isRight("Stolica?", List.of("Włochy"), "wlochy.")).isTrue();
        assertThat(d.spelling("Stolica?", List.of("Włochy"), "wlochy")).isEqualTo("Włochy");
        assertThat(d.spelling("Stolica?", List.of("Włochy"), "włochy")).isNull();
        assertThat(d.isRight("Kot?", List.of("mouse"), "mosue")).isFalse();   // literówka domyślnie nie
        assertThat(d.isRight("[ustaw] Ustaw 16:20. = 16:20", List.of("16:20"), "4:20")).isTrue();
        assertThat(d.isRight("[ustaw 8:00] Za 2 h.", List.of("10:00"), "11:00")).isFalse();
        AnswerCheck strict = new AnswerCheck(new GoalService.Options(null, null, null, null, null, null, null, false, false, false, true, null));
        assertThat(strict.isRight("Kot?", List.of("mouse"), "mosue")).isTrue();   // jedna literówka (zamiana sąsiednich)
        assertThat(strict.isRight("Kot?", List.of("Mouse"), "mouse")).isTrue();   // jedna inna litera mieści się w literówce
        AnswerCheck exact = new AnswerCheck(new GoalService.Options(null, null, null, null, null, null, null, false, false, false, false, null));
        assertThat(exact.isRight("Kot?", List.of("Mouse"), "mouse")).isFalse();
        assertThat(strict.almost(List.of("Mouse"), "mouse")).contains("wielkie i małe litery");
        assertThat(strict.almost(List.of("Włochy"), "Wlochy")).contains("polskie litery");
        assertThat(strict.almost(List.of("cat."), "cat")).contains("znak na końcu");
    }

    @Test
    @DisplayName("[R-71][R-39][R-55] runda przez API: Poznaj, odpowiedź, błąd i poprawka, koniec rundy; potem test z wynikiem")
    void roundAndTestThroughApi() throws Exception {
        long g = zestawICel("api-runda", "jeden = one\\ndwa = two",
            "\"learnOrder\":\"kolejno\",\"answerLearn\":\"wpisywanie\",\"roundSize\":2,\"testOrder\":\"kolejno\",\"answerTest\":\"wpisywanie\"");

        // test zablokowany, dopóki pula nie jest poznana
        call(uczen(post("/api/nauka/" + g + "/start?tryb=test")), status().isConflict());

        JsonNode e = ok(uczen(post("/api/nauka/" + g + "/start")));
        assertThat(e.path("etap").asText()).isEqualTo("poznaj");
        assertThat(e.path("pytanie").path("odpowiedz").asText()).isEqualTo("one");
        assertThat(e.path("pytanie").path("nowe").asInt()).isEqualTo(1);
        assertThat(e.path("pytanie").path("noweZ").asInt()).isEqualTo(2);
        call(odp(g, "one"), status().isConflict());   // najpierw „dalej”
        e = ok(uczen(post("/api/nauka/" + g + "/dalej")));
        assertThat(e.path("pytanie").path("odpowiedz").asText()).isEqualTo("two");
        e = ok(uczen(post("/api/nauka/" + g + "/dalej")));
        assertThat(e.path("etap").asText()).isEqualTo("pytanie");
        assertThat(e.path("pytanie").path("tresc").asText()).isEqualTo("jeden");
        assertThat(e.path("pytanie").path("sposob").asText()).isEqualTo("wpisz");
        assertThat(e.path("pytanie").path("odpowiedz").isNull()).isTrue();   // bez podpowiedzi
        assertThat(e.path("postep").path("pytan").asInt()).isEqualTo(2);

        // odświeżenie klienta: ten sam ekran
        assertThat(ok(uczen(get("/api/nauka/" + g))).path("pytanie").path("tresc").asText()).isEqualTo("jeden");

        e = ok(odp(g, "One."));
        assertThat(e.path("etap").asText()).isEqualTo("wynik");
        assertThat(e.path("wynik").path("dobrze").asBoolean()).isTrue();
        assertThat(e.path("wynik").path("zaliczone").asBoolean()).isTrue();
        assertThat(e.path("postep").path("zaliczone").asInt()).isEqualTo(1);
        assertThat(e.path("postep").path("poznane").asInt()).isEqualTo(1);
        call(odp(g, "one"), status().isConflict());   // jedna odpowiedź na pytanie

        e = ok(uczen(post("/api/nauka/" + g + "/dalej")));
        assertThat(e.path("pytanie").path("tresc").asText()).isEqualTo("dwa");
        e = ok(odp(g, "three"));
        assertThat(e.path("etap").asText()).isEqualTo("pytanie");   // poprawka: to samo pytanie
        assertThat(e.path("wynik").path("dobrze").asBoolean()).isFalse();
        assertThat(e.path("wynik").path("poprawka").asBoolean()).isTrue();
        assertThat(e.path("wynik").path("poprawna").asText()).isEqualTo("two");
        assertThat(e.path("pytanie").path("poprawka").asBoolean()).isTrue();
        e = ok(odp(g, "two"));
        assertThat(e.path("etap").asText()).isEqualTo("wynik");
        assertThat(e.path("wynik").path("zaliczone").asBoolean()).isFalse();   // poprawka nie zalicza
        e = ok(uczen(post("/api/nauka/" + g + "/dalej")));
        assertThat(e.path("pytanie").path("tresc").asText()).isEqualTo("dwa");   // wraca, bo nie zaliczone
        e = ok(odp(g, "two"));
        assertThat(e.path("wynik").path("zaliczone").asBoolean()).isTrue();
        e = ok(uczen(post("/api/nauka/" + g + "/dalej")));
        assertThat(e.path("etap").asText()).isEqualTo("koniec");
        assertThat(e.path("koniec").path("pytan").asInt()).isEqualTo(3);
        assertThat(e.path("koniec").path("dobrych").asInt()).isEqualTo(2);
        assertThat(e.path("koniec").path("pomylek").asInt()).isEqualTo(1);
        assertThat(e.path("koniec").path("poznane").asInt()).isEqualTo(2);
        assertThat(e.path("koniec").path("testOdblokowany").asBoolean()).isTrue();
        assertThat(e.path("koniec").path("doPowtorki").get(0).path("odpowiedz").asText()).isEqualTo("two");
        assertThat(e.path("komunikat").asText()).contains("Cały materiał poznany");
        assertThat(ok(uczen(get("/api/nauka/" + g))).path("etap").asText()).isEqualTo("brak");

        // postęp i poznane zapisane jak z przeglądarki
        JsonNode p = ok(get("/api/progress?set=api-runda"));
        assertThat(p.size()).isEqualTo(2);
        p.forEach(x -> assertThat(x.path("learned").asBoolean()).isTrue());

        // test: po kolei, bez poprawki, wynik w procentach
        e = ok(uczen(post("/api/nauka/" + g + "/start?tryb=test")));
        assertThat(e.path("tryb").asText()).isEqualTo("test");
        assertThat(e.path("pytanie").path("tresc").asText()).isEqualTo("jeden");
        e = ok(odp(g, "one"));
        assertThat(e.path("wynik").path("dobrze").asBoolean()).isTrue();
        ok(uczen(post("/api/nauka/" + g + "/dalej")));
        e = ok(odp(g, "zzz"));
        assertThat(e.path("etap").asText()).isEqualTo("wynik");   // w teście bez poprawki
        assertThat(e.path("wynik").path("poprawka").asBoolean()).isFalse();
        e = ok(uczen(post("/api/nauka/" + g + "/dalej")));
        assertThat(e.path("etap").asText()).isEqualTo("koniec");
        assertThat(e.path("koniec").path("procent").asInt()).isEqualTo(50);
        // sesja testu zapisana — widać ją w statystykach rodzica
        JsonNode testy = ok(get("/api/stats").with(user("rodzic").roles("ADMIN"))).path("tests");
        assertThat(testy.size()).isGreaterThanOrEqualTo(1);
    }

    @Test
    @DisplayName("[R-71][R-53] runda przez API: wznowienie, przerwanie, wybór z opcjami, błędy wejścia")
    void resumeAbandonAndChoices() throws Exception {
        long g = zestawICel("api-wybor", "kot = cat | dog, cow, pig",
            "\"answerLearn\":\"wybor\",\"roundSize\":2");
        ok(uczen(post("/api/nauka/" + g + "/start")));
        JsonNode e = ok(uczen(post("/api/nauka/" + g + "/dalej")));
        assertThat(e.path("pytanie").path("sposob").asText()).isEqualTo("wybor");
        List<String> opcje = json.convertValue(e.path("pytanie").path("opcje"), json.getTypeFactory().constructCollectionType(List.class, String.class));
        assertThat(opcje).containsExactlyInAnyOrder("cat", "dog", "cow", "pig");
        // start drugi raz wznawia tę samą rundę i to samo pytanie z tymi samymi opcjami
        JsonNode again = ok(uczen(post("/api/nauka/" + g + "/start")));
        assertThat(again.path("pytanie").path("opcje")).isEqualTo(e.path("pytanie").path("opcje"));
        call(odp(g, " "), status().isBadRequest());
        call(uczen(post("/api/nauka/" + g + "/start?tryb=inny")), status().isBadRequest());
        call(uczen(post("/api/nauka/999999/start")), status().isNotFound());
        call(uczen(post("/api/nauka/" + g + "/start")).header("X-Student", "999"), status().isNotFound());
        ok(uczen(delete("/api/nauka/" + g)));
        assertThat(ok(uczen(get("/api/nauka/" + g))).path("etap").asText()).isEqualTo("brak");
        call(uczen(post("/api/nauka/" + g + "/dalej")), status().isConflict());
        call(odp(g, "cat"), status().isConflict());
    }

    @Test
    @DisplayName("[R-71] zmiana i usunięcie celu oraz usunięcie zestawu przez API; zestaw w aktywnym celu jest chroniony")
    void editGoalAndDeleteSet() throws Exception {
        long g = zestawICel("api-edycja", "kot = cat\\npies = dog", "");
        JsonNode v = ok(admin(put("/api/goals/" + g), "{\"areaId\":\"angielski\",\"name\":\"Zmieniony\",\"setIds\":[\"api-edycja\"],\"need\":2,\"poolSize\":1}"));
        assertThat(v.path("goal").path("name").asText()).isEqualTo("Zmieniony");
        assertThat(v.path("goal").path("need").asInt()).isEqualTo(2);
        assertThat(v.path("poolSize").asInt()).isEqualTo(1);
        assertThat(v.path("goal").path("status").asText()).isEqualTo("aktywny");
        call(admin(put("/api/goals/" + g), "{\"areaId\":\"angielski\",\"name\":\"\",\"setIds\":[\"api-edycja\"]}"), status().isBadRequest());
        call(admin(put("/api/goals/999999"), "{\"areaId\":\"angielski\",\"name\":\"X\",\"setIds\":[\"api-edycja\"]}"), status().isNotFound());

        call(admin(delete("/api/sets/api-edycja"), ""), status().isConflict());   // w aktywnym celu
        call(admin(delete("/api/sets/nie-ma"), ""), status().isNotFound());
        call(admin(delete("/api/sets/pdz"), ""), status().isBadRequest());   // generowany (podzielność)
        mvc.perform(delete("/api/sets/api-edycja").with(csrf())).andExpect(status().is3xxRedirection());   // tylko rodzic

        assertThat(ok(admin(delete("/api/goals/" + g), "")).path("deleted").asBoolean()).isTrue();
        call(admin(delete("/api/goals/" + g), ""), status().isNotFound());
        assertThat(ok(admin(delete("/api/sets/api-edycja"), "")).path("deleted").asBoolean()).isTrue();
        call(get("/api/sets/api-edycja"), status().isNotFound());
    }

    @Test
    @DisplayName("[R-71] skrypty logują się jako rodzic przez HTTP Basic (bez CSRF); złe hasło 401; bez logowania przekierowanie")
    void httpBasicForScripts() throws Exception {
        mvc.perform(get("/api/goals").with(httpBasic("rodzic", "test-haslo-123"))).andExpect(status().isOk());
        mvc.perform(put("/api/sets/api-basic").with(httpBasic("rodzic", "test-haslo-123")).contentType(MediaType.APPLICATION_JSON)
            .content("{\"topicId\":\"slowka\",\"name\":\"Basic\",\"reverse\":false,\"text\":\"kot = cat\"}")).andExpect(status().isOk());
        mvc.perform(get("/api/goals").with(httpBasic("rodzic", "zle-haslo"))).andExpect(status().isUnauthorized());
        mvc.perform(get("/api/goals")).andExpect(status().is3xxRedirection());
        mvc.perform(put("/api/sets/api-basic").contentType(MediaType.APPLICATION_JSON).content("{}")).andExpect(status().isForbidden());   // sesja bez CSRF
    }

    @Test
    @DisplayName("[R-71] opis API: OpenAPI JSON i Swagger UI pod /api/docs, z nauką, celami i zestawami")
    void openApiDocs() throws Exception {
        JsonNode doc = ok(get("/api/docs/openapi.json"));
        assertThat(doc.path("info").path("title").asText()).isEqualTo("Nauka — REST API");
        JsonNode paths = doc.path("paths");
        for (String p : new String[]{"/api/nauka/{goalId}/start", "/api/nauka/{goalId}/odpowiedz", "/api/nauka/{goalId}/dalej",
            "/api/goals/{id}", "/api/sets/{id}", "/api/obrazy/brakujace", "/api/trudnosc", "/api/students", "/api/home"})
            assertThat(paths.has(p)).as("opis %s", p).isTrue();
        String ui = mvc.perform(get("/api/docs")).andExpect(status().is3xxRedirection()).andReturn().getResponse().getRedirectedUrl();
        assertThat(ui).contains("swagger-ui");
        mvc.perform(get(ui.replaceFirst("^https?://[^/]+", ""))).andExpect(status().isOk());
    }
}
