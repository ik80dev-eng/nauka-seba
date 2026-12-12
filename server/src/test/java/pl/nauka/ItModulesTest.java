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

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import pl.nauka.material.SeedLoader;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** R-74: moduły „IT dla taty” w materiale startowym — Docker, Spring, JOSE, OAuth/OIDC, AI; po 3 poziomy. */
@SpringBootTest(properties = {
    "nauka.admin.password=test-haslo-123",
    "spring.datasource.url=jdbc:sqlite:target/test-${random.uuid}.db",
    "server.servlet.session.cookie.secure=false",
    "nauka.test.context=it"
})
@AutoConfigureMockMvc
class ItModulesTest {

    @Autowired
    MockMvc mvc;

    @Autowired
    SeedLoader seed;

    @Autowired
    org.springframework.jdbc.core.JdbcTemplate jdbc;

    final ObjectMapper json = new ObjectMapper();

    JsonNode read(org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder b) throws Exception {
        return json.readTree(mvc.perform(b).andExpect(status().isOk()).andReturn().getResponse().getContentAsString());
    }

    @Test
    @DisplayName("[R-74][R-76][R-77][R-78][R-80] obszar „IT dla taty”: 9 tematów (z sieciami, HTTP, REST i kryptografią) po 3–4 zestawy, każde pytanie z 3 błędnymi odpowiedziami i wyjaśnieniem, każde z oceną trudności")
    void modulesAreComplete() throws Exception {
        JsonNode it = null;
        for (JsonNode a : read(get("/api/areas"))) if ("it".equals(a.path("id").asText())) it = a;
        assertThat(it).isNotNull();
        assertThat(it.path("name").asText()).isEqualTo("IT dla taty");
        List<String> tematy = new ArrayList<>();
        it.path("topics").forEach(t -> tematy.add(t.path("id").asText()));
        assertThat(tematy).containsExactly("it-docker", "it-spring", "it-jose", "it-oauth", "it-sieci", "it-http", "it-rest", "it-krypto", "it-ai", "it-tls", "it-spring-moduly", "it-krypto-praktyk");
        int pytan = 0;
        for (JsonNode t : it.path("topics")) {
            assertThat(t.path("app").asText()).isEqualTo("cwicz");
            // Docker, Spring, sieci, HTTP, REST i krypto mają czwarty zestaw: przykłady konfiguracji z kodem na obrazku (R-75, R-76)
            // TLS i moduły Springa (R-86, R-87): pięć zestawów — podstawy, średni, zaawansowany, ekspert, przykłady
            // TLS ma dodatkowo sześć zestawów seniorskich z logami i diagramami komunikacji (R-86)
            // kryptografia dla praktyka (R-88): dziesięć zestawów seniorskich
            int zestawow = "it-tls".equals(t.path("id").asText()) ? 11
                : "it-krypto-praktyk".equals(t.path("id").asText()) ? 10
                : Set.of("it-spring-moduly").contains(t.path("id").asText()) ? 5
                : Set.of("it-docker", "it-spring", "it-sieci", "it-http", "it-rest", "it-krypto").contains(t.path("id").asText()) ? 4 : 3;
            assertThat(t.path("sets").size()).as(t.path("id").asText()).isEqualTo(zestawow);
            for (JsonNode z : t.path("sets")) {
                JsonNode d = read(get("/api/sets/" + z.path("id").asText()));
                assertThat(d.path("items").size()).as(z.path("id").asText()).isEqualTo(12);
                for (JsonNode i : d.path("items")) {
                    pytan++;
                    assertThat(i.path("wrong").size()).as(i.path("question").asText()).isEqualTo(3);
                    assertThat(i.path("answers").size()).as(i.path("question").asText()).isEqualTo(1);
                    assertThat(i.path("hint").isTextual()).isTrue();
                }
                JsonNode tr = read(get("/api/trudnosc/zestaw/" + z.path("id").asText()).with(user("rodzic").roles("ADMIN")));
                tr.forEach(x -> assertThat(x.path("rating").isNull()).as("ocena: " + x.path("key").asText()).isFalse());
            }
        }
        assertThat(pytan).isEqualTo(708);
    }

    @Test
    @DisplayName("[R-74] cel z modułów IT: wg trudności od podstaw, odpowiedzi wyborem; nauka przez API działa")
    void goalFromItModules() throws Exception {
        JsonNode g = read(post("/api/goals").with(csrf()).with(user("rodzic").roles("ADMIN")).contentType(MediaType.APPLICATION_JSON)
            .content("{\"areaId\":\"it\",\"name\":\"Docker i Spring od podstaw\",\"topicIds\":[\"it-docker\",\"it-spring\"],"
                + "\"minDifficulty\":1,\"maxDifficulty\":40,\"need\":1,\"options\":{\"answerLearn\":\"wybor\",\"answerTest\":\"wybor\"}}"));
        long id = g.path("goal").path("id").asLong();
        JsonNode items = read(get("/api/goals/" + id + "/items"));
        assertThat(items.size()).isEqualTo(24);   // podstawy Dockera i Springa: oceny 18–40
        items.forEach(i -> assertThat(i.path("setId").asText()).isIn("dk-podstawy", "sp-podstawy"));
        JsonNode e = read(post("/api/nauka/" + id + "/start").with(csrf()));
        assertThat(e.path("etap").asText()).isEqualTo("poznaj");
    }

    @Test
    @DisplayName("[R-75] diagramy i kod na obrazkach: każdy znacznik [obraz it/…] w materiale wskazuje istniejący plik SVG; co najmniej 80 pytań IT ma obrazek")
    void diagramsExist() throws Exception {
        String seedJson = Files.readString(Path.of("src/main/resources/seed/materials.json"));
        Matcher m = Pattern.compile("\\[obraz (it/[a-z0-9.-]+\\.svg)\\]").matcher(seedJson);
        Set<String> files = new java.util.HashSet<>();
        int markers = 0;
        while (m.find()) { files.add(m.group(1)); markers++; }
        assertThat(markers).isGreaterThanOrEqualTo(80);
        for (String f : files) {
            Path p = Path.of("../apps/obrazy", f);
            assertThat(p).as(f).exists();
            assertThat(Files.readString(p)).as(f).startsWith("<svg").contains("<title>");
        }
        // diagram w wyjaśnieniu, kod w pytaniu
        JsonNode dk = read(get("/api/sets/dk-podstawy"));
        assertThat(dk.toString()).contains("[obraz it/docker-porty.svg]");
        JsonNode konfig = read(get("/api/sets/dk-konfig"));
        assertThat(konfig.path("items").get(0).path("question").asText()).startsWith("[obraz it/kod-dockerfile-multistage.svg]");
    }

    @Test
    @DisplayName("[R-75] nowa wersja materiału startowego trafia do zestawów niezmienianych przez rodzica; zmienionych przez rodzica nie rusza")
    void seedRefresh() throws Exception {
        String stary = "kot = cat ; zwierzę", nowy = "kot = cat ; zwierzę [obraz it/docker-porty.svg]";
        for (String id : new String[]{"seed-a", "seed-b"}) {
            mvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put("/api/sets/" + id).with(csrf()).with(user("rodzic").roles("ADMIN"))
                .contentType(MediaType.APPLICATION_JSON).content("{\"topicId\":\"it-docker\",\"name\":\"X\",\"reverse\":false,\"text\":\"" + stary + "\"}"))
                .andExpect(status().isOk());
            jdbc.update("UPDATE item_set SET seed_text = source_text WHERE id = ?", id);   // jak wczytany z materiału startowego
        }
        // rodzic zmienia seed-b
        mvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put("/api/sets/seed-b").with(csrf()).with(user("rodzic").roles("ADMIN"))
            .contentType(MediaType.APPLICATION_JSON).content("{\"topicId\":\"it-docker\",\"name\":\"X\",\"reverse\":false,\"text\":\"kot = cat ; mój opis\"}"))
            .andExpect(status().isOk());
        assertThat(seed.refresh("seed-a", "it-docker", "X", false, nowy, 0)).isTrue();
        assertThat(seed.refresh("seed-b", "it-docker", "X", false, nowy, 0)).isFalse();
        assertThat(seed.refresh("seed-a", "it-docker", "X", false, nowy, 0)).as("drugi raz nic do zrobienia").isFalse();
        assertThat(read(get("/api/sets/seed-a")).path("items").get(0).path("hint").asText()).contains("[obraz it/docker-porty.svg]");
        assertThat(read(get("/api/sets/seed-b")).path("items").get(0).path("hint").asText()).isEqualTo("mój opis");
        assertThat(read(get("/api/sets/seed-a")).path("items").get(0).path("key").asText()).isEqualTo("kot→cat");   // klucz bez zmian = postęp zostaje
    }

    @Test
    @DisplayName("[R-77] materiał startowy: identyfikatory obszarów, tematów i zestawów są unikalne, oceny trudności bez zdublowanych kluczy")
    void seedIdsAreUnique() throws Exception {
        JsonNode root = json.readTree(Files.readString(Path.of("src/main/resources/seed/materials.json")));
        for (String kind : new String[]{"areas", "topics", "sets"}) {
            List<String> ids = new ArrayList<>();
            root.path(kind).forEach(x -> ids.add(x.path("id").asText()));
            assertThat(ids).as(kind).doesNotHaveDuplicates();
        }
        // ten sam klucz dwa razy w JSON-ie = ciche nadpisanie ocen innego zestawu
        ObjectMapper strict = new ObjectMapper().enable(com.fasterxml.jackson.core.JsonParser.Feature.STRICT_DUPLICATE_DETECTION);
        strict.readTree(Files.readString(Path.of("src/main/resources/seed/trudnosc.json")));
    }
}
