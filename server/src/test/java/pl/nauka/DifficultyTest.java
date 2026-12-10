package pl.nauka;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.core.io.ClassPathResource;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import pl.nauka.difficulty.DifficultyService;
import pl.nauka.material.SetParser;

import java.io.InputStream;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Trudność pytań i cel wg trudności (R-70). */
@SpringBootTest(properties = {
    "nauka.admin.password=test-haslo-123",
    "spring.datasource.url=jdbc:sqlite:target/test-${random.uuid}.db",
    "server.servlet.session.cookie.secure=false",
    "nauka.test.context=difficulty"
})
@AutoConfigureMockMvc
class DifficultyTest {

    @Autowired
    MockMvc mvc;

    final ObjectMapper json = new ObjectMapper();

    static MockHttpServletRequestBuilder admin(MockHttpServletRequestBuilder b) {
        return b.with(csrf()).with(user("rodzic").roles("ADMIN"));
    }

    static MockHttpServletRequestBuilder admin(MockHttpServletRequestBuilder b, String body) {
        return admin(b).contentType(MediaType.APPLICATION_JSON).content(body);
    }

    JsonNode read(MockHttpServletRequestBuilder b) throws Exception {
        return json.readTree(mvc.perform(b).andExpect(status().isOk()).andReturn().getResponse().getContentAsString());
    }

    @Test
    @DisplayName("[R-70] seed/trudnosc.json: po jednej ocenie 1–100 na każdą linijkę każdego zestawu startowego")
    void seedFileMatchesMaterial() throws Exception {
        JsonNode mat, tr;
        try (InputStream a = new ClassPathResource("seed/materials.json").getInputStream();
             InputStream b = new ClassPathResource("seed/trudnosc.json").getInputStream()) {
            mat = json.readTree(a);
            tr = json.readTree(b);
        }
        for (JsonNode s : mat.path("sets")) {
            String id = s.path("id").asText();
            long linijek = SetParser.parse(s.path("text").asText(), false).items().size();
            assertThat(tr.path(id).size()).as("liczba ocen zestawu %s", id).isEqualTo((int) linijek);
            tr.path(id).forEach(v -> assertThat(v.asInt()).as("ocena w %s", id).isBetween(1, 100));
        }
    }

    @Test
    @DisplayName("[R-70] każde pytanie materiału startowego ma ocenę; pytanie odwrotne o 10 łatwiejsze")
    void everySeedItemIsRated() throws Exception {
        JsonNode zw = read(admin(get("/api/trudnosc/zestaw/zw")));
        assertThat(rating(zw, "kot→cat")).isEqualTo(3);
        assertThat(rating(zw, "cat→kot")).isEqualTo(1);      // 3 − 10, najmniej 1
        assertThat(rating(zw, "królik→rabbit")).isEqualTo(15);
        assertThat(rating(zw, "rabbit→królik")).isEqualTo(5);
        for (JsonNode a : read(get("/api/areas")))
            for (JsonNode t : a.path("topics"))
                for (JsonNode z : t.path("sets")) {
                    if (z.path("generated").asBoolean() || z.path("id").asText().startsWith("tr-")) continue;   // tr-: zestaw z innego testu
                    for (JsonNode i : read(admin(get("/api/trudnosc/zestaw/" + z.path("id").asText()))))
                        assertThat(i.path("rating").isNull()).as("bez oceny: %s / %s", z.path("id").asText(), i.path("key").asText()).isFalse();
                }
    }

    static int rating(JsonNode list, String key) {
        for (JsonNode i : list) if (i.path("key").asText().equals(key)) return i.path("rating").asInt();
        throw new AssertionError("brak " + key);
    }

    static int difficulty(JsonNode list, String key) {
        for (JsonNode i : list) if (i.path("key").asText().equals(key)) return i.path("difficulty").asInt();
        throw new AssertionError("brak " + key);
    }

    @Test
    @DisplayName("[R-70] trudność po korekcie: ocena waży jak 10 odpowiedzi, odsetek błędów jak liczba odpowiedzi")
    void correctionByResults() throws Exception {
        assertThat(DifficultyService.effective(null, 0, 0)).isEqualTo(50);
        assertThat(DifficultyService.effective(20, 0, 0)).isEqualTo(20);
        assertThat(DifficultyService.effective(20, 10, 10)).isEqualTo(60);     // (20·10 + 100·10) / 20
        assertThat(DifficultyService.effective(80, 30, 0)).isEqualTo(21);      // (80·10 + 1·30) / 40
        // „koń → horse” (ocena 8): 10 błędnych odpowiedzi → (8·10 + 100·10) / 20 = 54
        String ev = IntStream.range(0, 10).mapToObj(i -> "{\"id\":\"tr-" + i + "\",\"setId\":\"zw\",\"itemKey\":\"koń→horse\",\"correct\":false,\"at\":\"2026-12-01T10:00:00Z\"}")
            .collect(Collectors.joining(",", "[", "]"));
        mvc.perform(post("/api/events").with(csrf()).contentType(MediaType.APPLICATION_JSON).content(ev)).andExpect(status().isOk());
        JsonNode zw = read(admin(get("/api/trudnosc/zestaw/zw")));
        assertThat(rating(zw, "koń→horse")).isEqualTo(8);
        assertThat(difficulty(zw, "koń→horse")).isEqualTo(54);
    }

    @Test
    @DisplayName("[R-70] cel wg trudności: tematy domyślnie wszystkie, pytania z przedziału od najłatwiejszych, stała pula, losowe N")
    void goalByDifficulty() throws Exception {
        JsonNode g = read(admin(post("/api/goals"), "{\"areaId\":\"angielski\",\"name\":\"Łatwe\",\"minDifficulty\":1,\"maxDifficulty\":10}"));
        assertThat(g.path("goal").path("selection").path("minDifficulty").asInt()).isEqualTo(1);
        assertThat(g.path("goal").path("selection").path("topicIds").isNull()).isTrue();
        assertThat(g.path("goal").has("poolKeys")).isFalse();
        long id = g.path("goal").path("id").asLong();
        JsonNode items = read(get("/api/goals/" + id + "/items"));
        assertThat(items.size()).isEqualTo(g.path("poolSize").asInt()).isGreaterThan(10);
        List<Integer> trud = difficulties(items);
        assertThat(trud).allMatch(d -> d >= 1 && d <= 10).isSorted();
        List<String> tematy = new ArrayList<>();
        items.forEach(i -> tematy.add(i.path("setId").asText()));
        assertThat(tematy).contains("be", "zw", "ob-kolory");   // różne tematy obszaru

        // tylko wybrany temat
        JsonNode s = read(admin(post("/api/goals"), "{\"areaId\":\"angielski\",\"name\":\"Słówka\",\"topicIds\":[\"slowka\"],\"minDifficulty\":1,\"maxDifficulty\":100}"));
        JsonNode si = read(get("/api/goals/" + s.path("goal").path("id").asLong() + "/items"));
        si.forEach(i -> assertThat(i.path("setId").asText()).isEqualTo("zw"));
        assertThat(si.size()).isEqualTo(16);

        // losowe 5 z puli, nadal od najłatwiejszych
        JsonNode p = read(admin(post("/api/goals"), "{\"areaId\":\"angielski\",\"name\":\"Pięć\",\"poolSize\":5,\"minDifficulty\":20,\"maxDifficulty\":40}"));
        JsonNode pi = read(get("/api/goals/" + p.path("goal").path("id").asLong() + "/items"));
        assertThat(pi.size()).isEqualTo(5);
        assertThat(difficulties(pi)).allMatch(d -> d >= 20 && d <= 40).isSorted();

        // ocena zmieniona później nie zmienia puli istniejącego celu
        mvc.perform(admin(put("/api/sets/zw/trudnosc"), "{\"pies→dog\":98}")).andExpect(jsonPath("$.updated").value(1));
        JsonNode po = read(get("/api/goals/" + id + "/items"));
        assertThat(po.size()).isEqualTo(items.size());
    }

    List<Integer> difficulties(JsonNode items) throws Exception {
        List<Integer> out = new ArrayList<>();
        for (JsonNode i : items) {
            JsonNode set = read(admin(get("/api/trudnosc/zestaw/" + i.path("setId").asText())));
            out.add(difficulty(set, i.path("key").asText()));
        }
        return out;
    }

    @Test
    @DisplayName("[R-70] walidacja celu wg trudności: przedział, temat spoza obszaru albo bez pytań, pusty wynik")
    void goalValidation() throws Exception {
        for (String body : new String[]{
            "{\"areaId\":\"angielski\",\"name\":\"X\",\"minDifficulty\":30,\"maxDifficulty\":10}",
            "{\"areaId\":\"angielski\",\"name\":\"X\",\"minDifficulty\":0,\"maxDifficulty\":10}",
            "{\"areaId\":\"angielski\",\"name\":\"X\",\"minDifficulty\":1,\"maxDifficulty\":101}",
            "{\"areaId\":\"angielski\",\"name\":\"X\",\"topicIds\":[\"czas\"],\"minDifficulty\":1,\"maxDifficulty\":100}",
            "{\"areaId\":\"matematyka\",\"name\":\"X\",\"topicIds\":[\"podzielnosc\"],\"minDifficulty\":1,\"maxDifficulty\":100}",
            "{\"areaId\":\"angielski\",\"name\":\"X\",\"minDifficulty\":99,\"maxDifficulty\":100}",
        }) mvc.perform(admin(post("/api/goals"), body)).andExpect(status().isBadRequest());
        // samo „do” = od 1
        mvc.perform(admin(post("/api/goals"), "{\"areaId\":\"matematyka\",\"name\":\"X\",\"maxDifficulty\":5}"))
            .andExpect(jsonPath("$.goal.selection.minDifficulty").value(1));
    }

    @Test
    @DisplayName("[R-70] podgląd dla rodzica: ile pytań pasuje, w których tematach, przykłady z przedziału; tylko rodzic")
    void preview() throws Exception {
        JsonNode p = read(admin(get("/api/trudnosc?area=angielski&min=1&max=10")));
        assertThat(p.path("count").asInt()).isGreaterThan(10);
        assertThat(p.path("unrated").asInt()).isZero();
        assertThat(p.path("examples").size()).isBetween(1, 6);
        p.path("examples").forEach(e -> assertThat(e.path("difficulty").asInt()).isBetween(1, 10));
        int suma = 0;
        for (JsonNode t : p.path("topics")) suma += t.path("count").asInt();
        assertThat(suma).isEqualTo(p.path("count").asInt());
        JsonNode jeden = read(admin(get("/api/trudnosc?area=angielski&topics=slowka&min=1&max=100")));
        assertThat(jeden.path("count").asInt()).isEqualTo(16);
        mvc.perform(admin(get("/api/trudnosc?area=angielski&min=50&max=10"))).andExpect(status().isBadRequest());
        mvc.perform(admin(get("/api/trudnosc?area=nie-ma&min=1&max=10"))).andExpect(status().isBadRequest());
        mvc.perform(get("/api/trudnosc?area=angielski")).andExpect(status().is3xxRedirection());
        mvc.perform(admin(get("/api/trudnosc/zestaw/nie-ma"))).andExpect(status().isNotFound());
    }

    @Test
    @DisplayName("[R-70] ocena rodzica albo Claude dla pytań zestawu: zapis, zakres 1–100, nieznany zestaw, tylko rodzic")
    void rateItems() throws Exception {
        mvc.perform(admin(put("/api/sets/zw/trudnosc"), "{\"mysz→mouse\":77,\"nie ma takiego\":5}")).andExpect(jsonPath("$.updated").value(1));
        assertThat(rating(read(admin(get("/api/trudnosc/zestaw/zw"))), "mysz→mouse")).isEqualTo(77);
        mvc.perform(admin(put("/api/sets/zw/trudnosc"), "{\"mysz→mouse\":0}")).andExpect(status().isBadRequest());
        mvc.perform(admin(put("/api/sets/zw/trudnosc"), "{\"mysz→mouse\":101}")).andExpect(status().isBadRequest());
        mvc.perform(admin(put("/api/sets/nie-ma/trudnosc"), "{\"a\":5}")).andExpect(status().isNotFound());
        mvc.perform(put("/api/sets/zw/trudnosc").with(csrf()).contentType(MediaType.APPLICATION_JSON).content("{\"mysz→mouse\":5}"))
            .andExpect(status().is3xxRedirection());
        // nowy zestaw rodzica: bez oceny = 50 w podglądzie
        mvc.perform(admin(put("/api/sets/tr-nowy"), "{\"topicId\":\"obrazki\",\"name\":\"Nowy\",\"reverse\":false,\"text\":\"stół = table\"}"))
            .andExpect(status().isOk());
        JsonNode n = read(admin(get("/api/trudnosc/zestaw/tr-nowy")));
        assertThat(n.get(0).path("rating").isNull()).isTrue();
        assertThat(n.get(0).path("difficulty").asInt()).isEqualTo(50);
        assertThat(JsonPath.<Integer>read(mvc.perform(admin(get("/api/trudnosc?area=angielski&topics=obrazki&min=50&max=50")))
            .andReturn().getResponse().getContentAsString(), "$.unrated")).isEqualTo(1);
    }
}
