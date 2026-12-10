package pl.nauka;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultMatcher;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Samouczki od strony rodzica: kategorie, kolejność, edycja, walidacja, pliki (R-61, R-65). */
@SpringBootTest(properties = {
    "nauka.admin.password=test-haslo-123",
    "spring.datasource.url=jdbc:sqlite:target/test-${random.uuid}.db",
    "server.servlet.session.cookie.secure=false",
    "nauka.test.context=tutorial-admin"
})
@AutoConfigureMockMvc
class TutorialAdminTest {

    @Autowired
    MockMvc mvc;

    final ObjectMapper json = new ObjectMapper();

    @DynamicPropertySource
    static void dir(DynamicPropertyRegistry r) {
        String d = "target/test-samouczki-" + UUID.randomUUID();
        r.add("nauka.tutorials.dir", () -> d);
    }

    MockHttpServletRequestBuilder admin(MockHttpServletRequestBuilder b) {
        return b.with(csrf()).with(user("rodzic").roles("ADMIN"));
    }

    MockHttpServletRequestBuilder admin(MockHttpServletRequestBuilder b, String body) {
        return admin(b).contentType(MediaType.APPLICATION_JSON).content(body);
    }

    long id(MockHttpServletRequestBuilder b) throws Exception {
        return json.readTree(mvc.perform(b).andExpect(status().isOk()).andReturn().getResponse().getContentAsString()).get("id").asLong();
    }

    void expect(MockHttpServletRequestBuilder b, ResultMatcher m) throws Exception {
        mvc.perform(b).andExpect(m);
    }

    MockHttpServletRequestBuilder upload(long tut, String kind, String name, byte[] data) {
        return admin(multipart("/api/samouczki/" + tut + "/pliki").file(new MockMultipartFile("file", name, "application/octet-stream", data)).param("kind", kind));
    }

    @Test
    @DisplayName("[R-61] kategorie i samouczki: kolejność, edycja wszystkich pól, przeniesienie, usuwanie; uczeń widzi tylko widoczne")
    void categoriesAndTutorials() throws Exception {
        long a = id(admin(post("/api/samouczki/kategorie"), "{\"name\":\"Pętle\"}"));
        long b = id(admin(post("/api/samouczki/kategorie"), "{\"name\":\"Listy\",\"icon\":\"📋\",\"sort\":50,\"sequential\":false}"));
        mvc.perform(admin(get("/api/samouczki/wszystkie")))
            .andExpect(jsonPath("$[?(@.id==" + a + ")].icon").value("📁"))
            .andExpect(jsonPath("$[?(@.id==" + a + ")].sequential").value(true))
            .andExpect(jsonPath("$[?(@.id==" + b + ")].sort").value(50));
        expect(admin(put("/api/samouczki/kategorie/" + a), "{\"name\":\"Pętle i warunki\",\"icon\":\"🔁\",\"sort\":60,\"sequential\":false}"), status().isOk());
        // kolejność wg „sort”: Listy (50) przed Pętlami (60)
        var lista = json.readTree(mvc.perform(admin(get("/api/samouczki/wszystkie"))).andReturn().getResponse().getContentAsString());
        java.util.List<Long> ids = new java.util.ArrayList<>();
        lista.forEach(x -> ids.add(x.get("id").asLong()));
        assertThat(ids.indexOf(b)).isLessThan(ids.indexOf(a));
        mvc.perform(admin(get("/api/samouczki/wszystkie")))
            .andExpect(jsonPath("$[?(@.id==" + a + ")].name").value("Pętle i warunki"))
            .andExpect(jsonPath("$[?(@.id==" + a + ")].icon").value("🔁"))
            .andExpect(jsonPath("$[?(@.id==" + a + ")].sequential").value(false));

        long t1 = id(admin(post("/api/samouczki"), "{\"categoryId\":" + a + ",\"title\":\"Pierwszy\"}"));
        long t2 = id(admin(post("/api/samouczki"), "{\"categoryId\":" + a + ",\"title\":\"Drugi\",\"description\":\"  opis  \",\"level\":2,"
            + "\"sort\":7,\"hidden\":true,\"needsProject\":true}"));
        expect(admin(put("/api/samouczki/" + t1), "{\"categoryId\":" + b + ",\"title\":\"Pierwszy!\",\"description\":\"Nowy opis\",\"level\":3,"
            + "\"sort\":2,\"hidden\":false,\"needsProject\":false}"), status().isOk());
        mvc.perform(admin(get("/api/samouczki/wszystkie")))
            .andExpect(jsonPath("$[?(@.id==" + b + ")].tutorials[0].title").value("Pierwszy!"))
            .andExpect(jsonPath("$[?(@.id==" + b + ")].tutorials[0].level").value(3))
            .andExpect(jsonPath("$[?(@.id==" + a + ")].tutorials[0].description").value("opis"))
            .andExpect(jsonPath("$[?(@.id==" + a + ")].tutorials[0].needsProject").value(true));
        // uczeń: kategoria tylko z ukrytym samouczkiem jest niewidoczna
        mvc.perform(get("/api/samouczki"))
            .andExpect(jsonPath("$[?(@.id==" + b + ")].name").value("Listy"))
            .andExpect(jsonPath("$[?(@.id==" + a + ")]").isEmpty());

        // kategoria z samouczkami nie daje się usunąć
        expect(admin(delete("/api/samouczki/kategorie/" + a)), status().isBadRequest());
        expect(admin(delete("/api/samouczki/" + t2)), status().isOk());
        expect(admin(delete("/api/samouczki/kategorie/" + a)), status().isOk());
        expect(admin(delete("/api/samouczki/kategorie/" + a)), status().isNotFound());
        expect(admin(delete("/api/samouczki/" + t2)), status().isNotFound());
    }

    @Test
    @DisplayName("[R-61] walidacja: nazwa, ikonka, poziom, opis, brak kategorii, nieznane identyfikatory; tylko rodzic")
    void validation() throws Exception {
        long k = id(admin(post("/api/samouczki/kategorie"), "{\"name\":\"Gra\"}"));
        String dlugi = "x".repeat(121);
        expect(admin(post("/api/samouczki/kategorie"), "{\"name\":\" \"}"), status().isBadRequest());
        expect(admin(post("/api/samouczki/kategorie"), "{\"name\":\"" + dlugi + "\"}"), status().isBadRequest());
        expect(admin(post("/api/samouczki/kategorie"), "{\"name\":\"Ok\",\"icon\":\"🔁🔁🔁🔁🔁\"}"), status().isBadRequest());
        expect(admin(put("/api/samouczki/kategorie/" + k), "{\"name\":\"\"}"), status().isBadRequest());
        expect(admin(put("/api/samouczki/kategorie/9999"), "{\"name\":\"X\"}"), status().isNotFound());
        expect(admin(post("/api/samouczki"), "{\"title\":\"Bez kategorii\"}"), status().isBadRequest());
        expect(admin(post("/api/samouczki"), "{\"categoryId\":9999,\"title\":\"X\"}"), status().isNotFound());
        expect(admin(post("/api/samouczki"), "{\"categoryId\":" + k + "}"), status().isBadRequest());
        expect(admin(post("/api/samouczki"), "{\"categoryId\":" + k + ",\"title\":\"X\",\"level\":4}"), status().isBadRequest());
        expect(admin(post("/api/samouczki"), "{\"categoryId\":" + k + ",\"title\":\"X\",\"level\":0}"), status().isBadRequest());
        expect(admin(post("/api/samouczki"), "{\"categoryId\":" + k + ",\"title\":\"X\",\"description\":\"" + "y".repeat(5001) + "\"}"), status().isBadRequest());
        long t = id(admin(post("/api/samouczki"), "{\"categoryId\":" + k + ",\"title\":\"Ok\"}"));
        expect(admin(put("/api/samouczki/" + t), "{\"categoryId\":9999}"), status().isNotFound());
        expect(admin(put("/api/samouczki/" + t), "{\"title\":\" \"}"), status().isBadRequest());
        expect(admin(put("/api/samouczki/9999"), "{\"title\":\"X\"}"), status().isNotFound());
        // bez logowania: zmiany niedostępne
        mvc.perform(post("/api/samouczki/kategorie").with(csrf()).contentType(MediaType.APPLICATION_JSON).content("{\"name\":\"X\"}"))
            .andExpect(status().is3xxRedirection());
    }

    @Test
    @DisplayName("[R-65] pliki: rodzaje i rozszerzenia, rozpoznanie po zawartości (PNG, JPG, GIF, WEBP, MP4), usuwanie, rozwiązanie niedostępne dla ucznia")
    void files() throws Exception {
        long k = id(admin(post("/api/samouczki/kategorie"), "{\"name\":\"Pliki\"}"));
        long t = id(admin(post("/api/samouczki"), "{\"categoryId\":" + k + ",\"title\":\"Pliki\"}"));
        byte[] png = {(byte) 0x89, 'P', 'N', 'G', 13, 10, 26, 10, 0, 0, 0, 13};
        byte[] jpg = {(byte) 0xFF, (byte) 0xD8, (byte) 0xFF, (byte) 0xE0, 0, 16, 'J', 'F', 'I', 'F', 0, 1};
        byte[] gif = {'G', 'I', 'F', '8', '9', 'a', 1, 0, 1, 0, 0, 0};
        byte[] webp = {'R', 'I', 'F', 'F', 0, 0, 0, 0, 'W', 'E', 'B', 'P'};
        byte[] mp4 = {0, 0, 0, 24, 'f', 't', 'y', 'p', 'i', 's', 'o', 'm'};
        byte[] sb3 = {'P', 'K', 3, 4, 20, 0, 0, 0, 8, 0, 0, 0};
        for (var p : new Object[][]{{"a.png", png}, {"b.JPEG", jpg}, {"c.gif", gif}, {"d.webp", webp}, {"e.mp4", mp4}})
            mvc.perform(upload(t, "instrukcja", (String) p[0], (byte[]) p[1])).andExpect(status().isOk());
        mvc.perform(upload(t, "instrukcja", "f.jpeg", jpg)).andExpect(jsonPath("$.ext").value("jpg")).andExpect(jsonPath("$.mime").value("image/jpeg"));
        // ścieżka w nazwie pliku jest obcinana
        mvc.perform(upload(t, "start", "C:\\Users\\seba\\gra.sb3", sb3)).andExpect(jsonPath("$.name").value("gra.sb3"));
        long roz = json.readTree(mvc.perform(upload(t, "rozwiazanie", "gotowe.sb3", sb3)).andReturn().getResponse().getContentAsString()).get("id").asLong();

        mvc.perform(upload(t, "zly-rodzaj", "a.pdf", "%PDF-1".getBytes())).andExpect(status().isBadRequest());
        mvc.perform(upload(t, "instrukcja", "pusty.pdf", new byte[0])).andExpect(status().isBadRequest());
        mvc.perform(upload(t, "instrukcja", "bez-rozszerzenia", "%PDF-1".getBytes())).andExpect(status().isBadRequest());
        mvc.perform(upload(t, "start", "start.pdf", "%PDF-1".getBytes())).andExpect(status().isBadRequest());
        mvc.perform(upload(t, "instrukcja", "falszywy.webp", new byte[]{'R', 'I', 'F', 'F', 0, 0, 0, 0, 'A', 'V', 'I', ' '})).andExpect(status().isBadRequest());
        mvc.perform(upload(t, "instrukcja", "falszywy.mp4", new byte[]{1, 2, 3})).andExpect(status().isBadRequest());
        mvc.perform(upload(t, "instrukcja", "falszywy.gif", "<html>".getBytes())).andExpect(status().isBadRequest());
        mvc.perform(upload(9999, "instrukcja", "a.pdf", "%PDF-1".getBytes())).andExpect(status().isNotFound());

        // rozwiązanie: rodzic pobiera, uczeń nie (samouczek widoczny)
        expect(admin(put("/api/samouczki/" + t), "{\"hidden\":false}"), status().isOk());
        expect(admin(get("/api/samouczki/pliki/" + roz)), status().isOk());
        expect(get("/api/samouczki/pliki/" + roz), status().isNotFound());
        expect(get("/api/samouczki/pliki/9999"), status().isNotFound());
        // usunięcie pliku i samouczka razem z plikami
        expect(admin(delete("/api/samouczki/pliki/" + roz)), status().isOk());
        expect(admin(delete("/api/samouczki/pliki/" + roz)), status().isNotFound());
        expect(admin(get("/api/samouczki/pliki/" + roz)), status().isNotFound());
        String wszystkie = mvc.perform(admin(get("/api/samouczki/wszystkie"))).andReturn().getResponse().getContentAsString();
        assertThat(json.readTree(wszystkie).findValues("files").stream().mapToInt(f -> f.size()).sum()).isEqualTo(7);
        expect(admin(delete("/api/samouczki/" + t)), status().isOk());
    }
}
