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
import pl.nauka.token.JwtKeys;

import java.util.HashMap;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.httpBasic;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** R-73: tokeny JWT (JWS ES256) dla skryptów, JWKS z rotacją kluczy i laboratorium tokenów. */
@SpringBootTest(properties = {
    "nauka.admin.password=test-haslo-123",
    "spring.datasource.url=jdbc:sqlite:target/test-${random.uuid}.db",
    "server.servlet.session.cookie.secure=false",
    "nauka.keys.dir=target/test-klucze-jwt",
    "nauka.test.context=jwt"
})
@AutoConfigureMockMvc
class JwtTest {

    @Autowired
    MockMvc mvc;

    @Autowired
    JwtKeys keys;

    final ObjectMapper json = new ObjectMapper();

    String token() throws Exception {
        String s = mvc.perform(post("/api/token").with(httpBasic("rodzic", "test-haslo-123")))
            .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        JsonNode t = json.readTree(s);
        assertThat(t.path("token_type").asText()).isEqualTo("Bearer");
        assertThat(t.path("expires_in").asLong()).isEqualTo(900);
        return t.path("access_token").asText();
    }

    int apiStatus(String bearer) throws Exception {
        return mvc.perform(get("/api/goals").header("Authorization", "Bearer " + bearer)).andReturn().getResponse().getStatus();
    }

    @Test
    @DisplayName("[R-73] token z HTTP Basic otwiera API rodzica (także zapis bez CSRF); bez tokena i z hasłem ucznia — nie")
    void tokenOpensParentApi() throws Exception {
        String t = token();
        assertThat(apiStatus(t)).isEqualTo(200);
        mvc.perform(put("/api/sets/jwt-zestaw").header("Authorization", "Bearer " + t).contentType(MediaType.APPLICATION_JSON)
            .content("{\"topicId\":\"slowka\",\"name\":\"JWT\",\"reverse\":false,\"text\":\"kot = cat\"}")).andExpect(status().isOk());
        // tokenem nie da się wziąć nowego tokena ani obrócić kluczy (skradziony token nie żyje wiecznie)
        mvc.perform(post("/api/token").header("Authorization", "Bearer " + t)).andExpect(status().isForbidden());
        mvc.perform(post("/api/token/rotacja").header("Authorization", "Bearer " + t)).andExpect(status().isForbidden());
        // bez logowania: przekierowanie (jak dotąd); złe hasło: 401
        mvc.perform(post("/api/token").with(csrf())).andExpect(status().is3xxRedirection());
        mvc.perform(post("/api/token").with(httpBasic("rodzic", "zle"))).andExpect(status().isUnauthorized());
        // śmieci zamiast tokena: 401 z WWW-Authenticate
        mvc.perform(get("/api/goals").header("Authorization", "Bearer abc.def.ghi"))
            .andExpect(status().isUnauthorized()).andExpect(header().string("WWW-Authenticate", org.hamcrest.Matchers.startsWith("Bearer")));
        // panel (sesja + CSRF) też może wziąć token
        mvc.perform(post("/api/token").with(csrf()).with(user("rodzic").roles("ADMIN"))).andExpect(status().isOk());
    }

    @Test
    @DisplayName("[R-73] laboratorium: każdy atak zatrzymany na właściwym kroku i odrzucony przez Spring Security")
    void labExperiments() throws Exception {
        JsonNode list = json.readTree(mvc.perform(get("/api/token/eksperymenty").with(user("rodzic").roles("ADMIN")))
            .andExpect(status().isOk()).andReturn().getResponse().getContentAsString());
        Map<String, String> failsAt = Map.of(
            "podmieniony", "Podpis", "alg-none", "Algorytm", "hs256", "Algorytm",
            "obcy-klucz", "Klucz (kid)", "wygasly", "Ważność (exp, nbf)", "zle-aud", "Odbiorca (aud)");
        Map<String, Boolean> seen = new HashMap<>();
        for (JsonNode e : list) {
            String rodzaj = e.path("rodzaj").asText(), tok = e.path("token").asText();
            JsonNode a = json.readTree(mvc.perform(post("/api/token/sprawdz").with(csrf()).with(user("rodzic").roles("ADMIN"))
                .contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsString(Map.of("token", tok))))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString());
            seen.put(rodzaj, true);
            if ("poprawny".equals(rodzaj)) {
                assertThat(a.path("przyjety").asBoolean()).isTrue();
                a.path("kroki").forEach(k -> assertThat(k.path("status").asText()).as(k.path("nazwa").asText()).isEqualTo("ok"));
                assertThat(a.path("naglowek").path("alg").asText()).isEqualTo("ES256");
                assertThat(a.path("ladunek").path("aud").toString()).contains("nauka-api");
                assertThat(apiStatus(tok)).isEqualTo(200);
            } else {
                assertThat(a.path("przyjety").asBoolean()).as(rodzaj).isFalse();
                assertThat(a.path("werdykt").asText()).as(rodzaj).startsWith("Odrzucony");
                boolean stopped = false;
                for (JsonNode k : a.path("kroki"))
                    if (k.path("nazwa").asText().equals(failsAt.get(rodzaj))) stopped = "blad".equals(k.path("status").asText());
                assertThat(stopped).as(rodzaj + " zatrzymany na kroku " + failsAt.get(rodzaj)).isTrue();
                assertThat(apiStatus(tok)).as(rodzaj + " przez API").isEqualTo(401);
            }
        }
        assertThat(seen.keySet()).containsAll(failsAt.keySet()).contains("poprawny");
        // nie-token
        JsonNode bad = json.readTree(mvc.perform(post("/api/token/sprawdz").with(csrf()).with(user("rodzic").roles("ADMIN"))
            .contentType(MediaType.APPLICATION_JSON).content("{\"token\":\"to nie token\"}")).andReturn().getResponse().getContentAsString());
        assertThat(bad.path("kroki").get(0).path("status").asText()).isEqualTo("blad");
        // laboratorium tylko dla rodzica
        mvc.perform(get("/api/token/eksperymenty")).andExpect(status().is3xxRedirection());
    }

    @Test
    @DisplayName("[R-73] JWKS bez części prywatnej; rotacja: stary token działa po jednej rotacji, po drugiej już nie")
    void jwksAndRotation() throws Exception {
        String before = token();
        JsonNode set = json.readTree(mvc.perform(get("/.well-known/jwks.json")).andExpect(status().isOk()).andReturn().getResponse().getContentAsString());
        assertThat(set.path("keys").size()).isGreaterThanOrEqualTo(1);
        JsonNode k = set.path("keys").get(0);
        assertThat(k.path("kty").asText()).isEqualTo("EC");
        assertThat(k.path("crv").asText()).isEqualTo("P-256");
        assertThat(k.has("d")).as("bez klucza prywatnego").isFalse();
        assertThat(k.path("kid").asText()).isEqualTo(keys.current().getKeyID());

        String kid1 = json.readTree(mvc.perform(post("/api/token/rotacja").with(httpBasic("rodzic", "test-haslo-123")))
            .andExpect(status().isOk()).andReturn().getResponse().getContentAsString()).path("kid").asText();
        assertThat(kid1).isEqualTo(keys.current().getKeyID());
        assertThat(keys.publicSet().getKeys()).hasSize(2);
        assertThat(apiStatus(before)).as("po pierwszej rotacji stary token działa").isEqualTo(200);
        assertThat(apiStatus(token())).as("nowy token (nowym kluczem)").isEqualTo(200);

        mvc.perform(post("/api/token/rotacja").with(httpBasic("rodzic", "test-haslo-123"))).andExpect(status().isOk());
        assertThat(keys.publicSet().getKeys()).hasSize(2);
        assertThat(apiStatus(before)).as("po drugiej rotacji najstarszy klucz zniknął").isEqualTo(401);

        // klucze przetrwają restart: nowy obiekt czyta ten sam plik
        JwtKeys again = new JwtKeys("target/test-klucze-jwt");
        assertThat(again.current().getKeyID()).isEqualTo(keys.current().getKeyID());
        assertThat(again.current().isPrivate()).isTrue();
    }

    @Test
    @DisplayName("[R-73] opis API: schemat Bearer JWT, endpointy tokena i JWKS; strona laboratorium w panelu")
    void docsAndLabPage() throws Exception {
        String doc = mvc.perform(get("/api/docs/openapi.json")).andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        assertThat(doc).contains("\"bearerFormat\":\"JWT\"", "/api/token", "/.well-known/jwks.json", "/api/token/sprawdz");
        mvc.perform(get("/admin/tokeny.html")).andExpect(status().is3xxRedirection());
        mvc.perform(get("/admin/tokeny.html").with(user("rodzic").roles("ADMIN"))).andExpect(status().isOk());
    }
}
