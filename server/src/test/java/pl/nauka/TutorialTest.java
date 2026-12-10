package pl.nauka;

import com.fasterxml.jackson.databind.JsonNode;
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
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import java.util.UUID;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Samouczki do Scratcha (R-61, R-62, R-65). */
@SpringBootTest(properties = {
    "nauka.admin.password=test-haslo-123",
    "spring.datasource.url=jdbc:sqlite:target/test-${random.uuid}.db",
    "server.servlet.session.cookie.secure=false"
})
@AutoConfigureMockMvc
class TutorialTest {

    @Autowired
    MockMvc mvc;

    final ObjectMapper json = new ObjectMapper();

    @DynamicPropertySource
    static void dir(DynamicPropertyRegistry r) {
        String d = "target/test-samouczki-" + UUID.randomUUID();
        r.add("nauka.tutorials.dir", () -> d);
    }

    static final byte[] PDF = "%PDF-1.4\n%test\n".getBytes();
    static final byte[] SB3 = {'P', 'K', 3, 4, 20, 0, 0, 0, 8, 0, 0, 0, 0, 0};

    private MockHttpServletRequestBuilder admin(MockHttpServletRequestBuilder b) {
        return b.with(csrf()).with(user("rodzic").roles("ADMIN"));
    }

    private long id(MockHttpServletRequestBuilder b) throws Exception {
        String body = mvc.perform(admin(b)).andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        JsonNode n = json.readTree(body);
        return n.get("id").asLong();
    }

    @Test
    @DisplayName("[R-61][R-62] rodzic wgrywa samouczek, uczeń pobiera")
    void parentUploadsAndStudentDownloads() throws Exception {
        // uczeń nie może zakładać kategorii
        mvc.perform(post("/api/samouczki/kategorie").with(csrf()).contentType(MediaType.APPLICATION_JSON).content("{\"name\":\"x\"}"))
            .andExpect(status().is3xxRedirection());

        long petle = id(post("/api/samouczki/kategorie").contentType(MediaType.APPLICATION_JSON)
            .content("{\"name\":\"Pętle\",\"icon\":\"🔁\"}"));
        long pierwszy = id(post("/api/samouczki").contentType(MediaType.APPLICATION_JSON)
            .content("{\"categoryId\":" + petle + ",\"title\":\"Kot chodzi w kółko\",\"description\":\"Powtórz 10 razy\",\"level\":1}"));
        long szkic = id(post("/api/samouczki").contentType(MediaType.APPLICATION_JSON)
            .content("{\"categoryId\":" + petle + ",\"title\":\"Szkic\",\"hidden\":true}"));

        String instr = mvc.perform(admin(multipart("/api/samouczki/" + pierwszy + "/pliki")
                .file(new MockMultipartFile("file", "Pętla — instrukcja.pdf", "application/pdf", PDF)).param("kind", "instrukcja")))
            .andExpect(status().isOk()).andExpect(jsonPath("$.ext").value("pdf")).andReturn().getResponse().getContentAsString();
        long pdfId = json.readTree(instr).get("id").asLong();
        long startId = json.readTree(mvc.perform(admin(multipart("/api/samouczki/" + pierwszy + "/pliki")
                .file(new MockMultipartFile("file", "kot-start.sb3", "application/octet-stream", SB3)).param("kind", "start")))
            .andExpect(status().isOk()).andReturn().getResponse().getContentAsString()).get("id").asLong();
        long solId = json.readTree(mvc.perform(admin(multipart("/api/samouczki/" + pierwszy + "/pliki")
                .file(new MockMultipartFile("file", "kot-gotowy.sb3", "application/octet-stream", SB3)).param("kind", "rozwiazanie")))
            .andExpect(status().isOk()).andReturn().getResponse().getContentAsString()).get("id").asLong();

        // uczeń: bez szkicu i bez rozwiązania
        mvc.perform(get("/api/samouczki"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$", hasSize(1)))
            .andExpect(jsonPath("$[0].icon").value("🔁"))
            .andExpect(jsonPath("$[0].tutorials", hasSize(1)))
            .andExpect(jsonPath("$[0].tutorials[0].files", hasSize(2)));
        mvc.perform(get("/api/samouczki/pliki/" + pdfId))
            .andExpect(status().isOk())
            .andExpect(header().string("Content-Type", "application/pdf"))
            .andExpect(header().string("Content-Disposition", containsString("inline")))
            .andExpect(content().bytes(PDF));
        mvc.perform(get("/api/samouczki/pliki/" + startId))
            .andExpect(status().isOk())
            .andExpect(header().string("Content-Disposition", containsString("attachment")));
        mvc.perform(get("/api/samouczki/pliki/" + solId)).andExpect(status().isNotFound());
        // rodzic widzi wszystko
        mvc.perform(get("/api/samouczki/wszystkie").with(user("rodzic").roles("ADMIN")))
            .andExpect(jsonPath("$[0].tutorials", hasSize(2)))
            .andExpect(jsonPath("$[0].tutorials[0].files", hasSize(3)));
        mvc.perform(get("/api/samouczki/pliki/" + solId).with(user("rodzic").roles("ADMIN"))).andExpect(status().isOk());

        // odkrycie szkicu, usunięcie pliku i samouczka
        mvc.perform(admin(put("/api/samouczki/" + szkic)).contentType(MediaType.APPLICATION_JSON).content("{\"hidden\":false}"))
            .andExpect(status().isOk());
        mvc.perform(get("/api/samouczki")).andExpect(jsonPath("$[0].tutorials", hasSize(2)));
        mvc.perform(admin(delete("/api/samouczki/kategorie/" + petle))).andExpect(status().isBadRequest());
        mvc.perform(admin(delete("/api/samouczki/pliki/" + startId))).andExpect(status().isOk());
        mvc.perform(get("/api/samouczki/pliki/" + startId)).andExpect(status().isNotFound());
        mvc.perform(admin(delete("/api/samouczki/" + pierwszy))).andExpect(status().isOk());
        mvc.perform(admin(delete("/api/samouczki/" + szkic))).andExpect(status().isOk());
        mvc.perform(admin(delete("/api/samouczki/kategorie/" + petle))).andExpect(status().isOk());
        mvc.perform(get("/api/samouczki")).andExpect(jsonPath("$", hasSize(0)));
    }

    @Test
    @DisplayName("[R-65] złe typy i rozmiary plików odrzucone")
    void rejectsWrongFiles() throws Exception {
        long k = id(post("/api/samouczki/kategorie").contentType(MediaType.APPLICATION_JSON).content("{\"name\":\"Listy\"}"));
        long t = id(post("/api/samouczki").contentType(MediaType.APPLICATION_JSON).content("{\"categoryId\":" + k + ",\"title\":\"Lista zakupów\"}"));
        // strona HTML udająca PDF
        mvc.perform(admin(multipart("/api/samouczki/" + t + "/pliki")
                .file(new MockMultipartFile("file", "x.pdf", "application/pdf", "<html>".getBytes())).param("kind", "instrukcja")))
            .andExpect(status().isBadRequest());
        // nieobsługiwany typ
        mvc.perform(admin(multipart("/api/samouczki/" + t + "/pliki")
                .file(new MockMultipartFile("file", "x.exe", "application/octet-stream", SB3)).param("kind", "instrukcja")))
            .andExpect(status().isBadRequest());
        // projekt startowy musi być .sb3
        mvc.perform(admin(multipart("/api/samouczki/" + t + "/pliki")
                .file(new MockMultipartFile("file", "x.pdf", "application/pdf", PDF)).param("kind", "start")))
            .andExpect(status().isBadRequest());
        // zły poziom
        mvc.perform(admin(post("/api/samouczki")).contentType(MediaType.APPLICATION_JSON)
                .content("{\"categoryId\":" + k + ",\"title\":\"x\",\"level\":7}"))
            .andExpect(status().isBadRequest());
        // ikonka domyślna
        mvc.perform(get("/api/samouczki/wszystkie").with(user("rodzic").roles("ADMIN")))
            .andExpect(jsonPath("$[?(@.name == 'Listy')].icon", hasItem("📁")));
    }
}
