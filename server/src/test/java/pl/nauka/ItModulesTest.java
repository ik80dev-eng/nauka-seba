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

    final ObjectMapper json = new ObjectMapper();

    JsonNode read(org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder b) throws Exception {
        return json.readTree(mvc.perform(b).andExpect(status().isOk()).andReturn().getResponse().getContentAsString());
    }

    @Test
    @DisplayName("[R-74] obszar „IT dla taty”: 5 tematów po 3 poziomy, każde pytanie z 3 błędnymi odpowiedziami i wyjaśnieniem, każde z oceną trudności")
    void modulesAreComplete() throws Exception {
        JsonNode it = null;
        for (JsonNode a : read(get("/api/areas"))) if ("it".equals(a.path("id").asText())) it = a;
        assertThat(it).isNotNull();
        assertThat(it.path("name").asText()).isEqualTo("IT dla taty");
        List<String> tematy = new ArrayList<>();
        it.path("topics").forEach(t -> tematy.add(t.path("id").asText()));
        assertThat(tematy).containsExactly("it-docker", "it-spring", "it-jose", "it-oauth", "it-ai");
        int pytan = 0;
        for (JsonNode t : it.path("topics")) {
            assertThat(t.path("app").asText()).isEqualTo("cwicz");
            assertThat(t.path("sets").size()).as(t.path("id").asText()).isEqualTo(3);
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
        assertThat(pytan).isEqualTo(180);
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
}
