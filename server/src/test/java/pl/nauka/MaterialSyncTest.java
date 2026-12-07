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
import pl.nauka.material.SeedLoader;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** R-68, R-69: materiał z repozytorium, zestawy własne, postęp przy poprawkach treści. */
@SpringBootTest(properties = {
    "nauka.admin.password=test-haslo-123",
    "spring.datasource.url=jdbc:sqlite:target/test-${random.uuid}.db",
    "server.servlet.session.cookie.secure=false",
    "nauka.test.context=material-sync"
})
@AutoConfigureMockMvc
class MaterialSyncTest {

    @Autowired MockMvc mvc;
    @Autowired JdbcTemplate jdbc;
    @Autowired SeedLoader seed;
    @Autowired ObjectMapper json;

    private MockHttpServletRequestBuilder admin(MockHttpServletRequestBuilder r) {
        return r.with(csrf()).with(user("rodzic").roles("ADMIN")).contentType(MediaType.APPLICATION_JSON);
    }

    private void answer(String set, String key) throws Exception {
        mvc.perform(post("/api/events").with(csrf()).contentType(MediaType.APPLICATION_JSON)
                .content("[{\"id\":\"" + java.util.UUID.randomUUID() + "\",\"setId\":\"" + set + "\",\"itemKey\":\"" + key
                    + "\",\"correct\":true,\"at\":\"" + java.time.Instant.now() + "\",\"learned\":true}]"))
            .andExpect(status().isOk());
    }

    private int progress(String set, String key) {
        return jdbc.queryForObject("SELECT COUNT(*) FROM progress WHERE set_id = ? AND item_key = ?", Integer.class, set, key);
    }

    @Test
    void repoTylkoDoOdczytuKopiaIPostepPrzyPoprawkach() throws Exception {
        // zestawy z repozytorium mają pochodzenie „repo” i są tylko do odczytu
        mvc.perform(get("/api/sets/be")).andExpect(jsonPath("$.set.origin").value("repo"))
            .andExpect(jsonPath("$.set.name").value("to be: am / is / are"));
        mvc.perform(admin(put("/api/sets/be")).content("{\"topicId\":\"czasowniki\",\"name\":\"x\",\"text\":\"a = b\"}"))
            .andExpect(status().isBadRequest());
        assertThat(seed.sync()).isZero();   // drugi start bez zmian w plikach nic nie zmienia

        // własna kopia do przerobienia
        mvc.perform(admin(post("/api/sets/be/copy")).content("{}"))
            .andExpect(jsonPath("$.id").value("be-moj")).andExpect(jsonPath("$.origin").value("wlasny"));
        mvc.perform(post("/api/sets/be/copy").with(csrf()).contentType(MediaType.APPLICATION_JSON).content("{}"))
            .andExpect(status().is3xxRedirection());   // tylko rodzic

        // uczeń ćwiczy dwa pytania kopii; rodzic poprawia literówkę w jednym i zmienia odpowiedź w drugim
        String text = json.readTree(mvc.perform(get("/api/sets/be-moj")).andReturn().getResponse().getContentAsString(java.nio.charset.StandardCharsets.UTF_8)).path("text").asText();
        answer("be-moj", "I ___ happy.→am");
        answer("be-moj", "You ___ my friend.→are");
        String edited = text.replace("I ___ happy. = am", "I ___ very happy. = am")
            .replace("You ___ my friend.", "You ___ my best friend.")
            + "\nWe ___ here. = are | am, is ; my jesteśmy tutaj";
        String body = json.writeValueAsString(java.util.Map.of("topicId", "czasowniki", "name", "Moje be", "text", edited,
            "level", "A1", "tags", java.util.List.of("gramatyka")));
        mvc.perform(admin(post("/api/sets/be-moj/preview")).content(json.writeValueAsString(java.util.Map.of("text", edited))))
            .andExpect(jsonPath("$.migration.moved.length()").value(2))
            .andExpect(jsonPath("$.migration.added[0]").value("We ___ here. → are"))
            .andExpect(jsonPath("$.migration.progressLost").value(0));
        assertThat(progress("be-moj", "I ___ happy.→am")).isEqualTo(1);   // podgląd niczego nie zapisuje
        mvc.perform(admin(put("/api/sets/be-moj")).content(body))
            .andExpect(jsonPath("$.set.level").value("A1"))
            .andExpect(jsonPath("$.set.tags[0]").value("gramatyka"))
            .andExpect(jsonPath("$.migration.moved[0].from").value("I ___ happy. → am"))
            .andExpect(jsonPath("$.migration.moved[0].to").value("I ___ very happy. → am"));
        assertThat(progress("be-moj", "I ___ happy.→am")).isZero();
        assertThat(progress("be-moj", "I ___ very happy.→am")).isEqualTo(1);
        assertThat(progress("be-moj", "You ___ my best friend.→are")).isEqualTo(1);
        assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM learned WHERE item_key = 'I ___ very happy.→am'", Integer.class)).isEqualTo(1);
        assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM answer_event WHERE item_key = 'I ___ very happy.→am'", Integer.class)).isEqualTo(1);

        // eksport → usunięcie → import
        JsonNode exp = json.readTree(mvc.perform(admin(get("/api/material/export"))).andReturn().getResponse().getContentAsString(java.nio.charset.StandardCharsets.UTF_8));
        JsonNode mine = null;
        for (JsonNode e : exp.path("sets")) if (e.path("id").asText().equals("be-moj")) mine = e;
        assertThat(exp.path("sets")).allMatch(e -> !e.path("id").asText().equals("be"));   // tylko własne
        assertThat(mine.path("file").asText()).startsWith("# nazwa: Moje be\n# poziom: A1\n# tagi: gramatyka\n");
        mvc.perform(admin(delete("/api/sets/be-moj"))).andExpect(status().isOk());
        mvc.perform(get("/api/sets/be-moj")).andExpect(status().isNotFound());
        mvc.perform(admin(post("/api/material/import")).content(exp.toString())).andExpect(jsonPath("$.saved").value(org.hamcrest.Matchers.hasItem("be-moj")));
        mvc.perform(get("/api/sets/be-moj")).andExpect(jsonPath("$.set.name").value("Moje be"));
        assertThat(progress("be-moj", "I ___ very happy.→am")).isEqualTo(1);
    }

    @Test
    void zmianaPlikuWRepozytoriumPrzenosiPostep() throws Exception {
        // baza ma starszą wersję zestawu „s” (literówka w pierwszym pytaniu), uczeń ma do niej postęp
        JsonNode s = json.readTree(mvc.perform(get("/api/sets/s")).andReturn().getResponse().getContentAsString(java.nio.charset.StandardCharsets.UTF_8));
        String q = s.path("items").get(0).path("question").asText(), a = s.path("items").get(0).path("answers").get(0).asText();
        String oldQ = q.replace(" ", "  ") + "x";
        jdbc.update("UPDATE item SET question = ?, item_key = ? WHERE set_id = 's' AND ord = 0", oldQ, oldQ + "→" + a);
        jdbc.update("UPDATE item_set SET repo_hash = 'stary', source_text = replace(source_text, ?, ?) WHERE id = 's'", q + " =", oldQ + " =");
        answer("s", oldQ + "→" + a);
        assertThat(seed.sync()).isEqualTo(1);
        assertThat(progress("s", oldQ + "→" + a)).isZero();
        assertThat(jdbc.queryForList("SELECT item_key FROM progress WHERE set_id = 's'", String.class)).containsExactly(q + "→" + a);

        // baza sprzed R-68: zestaw zmieniony w panelu (wersja > 1, bez skrótu) — ta wersja zostaje jako „-moj”
        jdbc.update("UPDATE item_set SET repo_hash = NULL, origin = 'wlasny', version = 3, source_text = 'kot = cat' WHERE id = 'es'");
        seed.sync();
        mvc.perform(get("/api/sets/es-moj")).andExpect(jsonPath("$.set.origin").value("wlasny"))
            .andExpect(jsonPath("$.text").value("kot = cat"));
        mvc.perform(get("/api/sets/es")).andExpect(jsonPath("$.set.origin").value("repo"));
    }
}
