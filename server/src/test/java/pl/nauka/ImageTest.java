package pl.nauka;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;

import java.util.UUID;

import static org.hamcrest.Matchers.hasSize;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = {
    "nauka.admin.password=test-haslo-123",
    "spring.datasource.url=jdbc:sqlite:target/test-${random.uuid}.db",
    "server.servlet.session.cookie.secure=false"
})
@AutoConfigureMockMvc
class ImageTest {

    @Autowired
    MockMvc mvc;

    /** Jedna ścieżka dla kontrolera i serwowania (random.uuid losuje przy każdym odczycie). */
    @DynamicPropertySource
    static void imagesDir(DynamicPropertyRegistry r) {
        String dir = "target/test-obrazy-" + UUID.randomUUID();
        r.add("nauka.images.dir", () -> dir);
    }

    static final byte[] PNG = {(byte) 0x89, 'P', 'N', 'G', 13, 10, 26, 10, 0, 0, 0, 13, 'I', 'H', 'D', 'R'};

    @Test
    @DisplayName("[R-43] rodzic wgrywa obrazek, uczeń go widzi")
    void parentUploadsImageAndStudentSeesIt() throws Exception {
        MockMultipartFile kot = new MockMultipartFile("file", "Mój Kot (1).PNG", "image/png", PNG);
        mvc.perform(multipart("/api/obrazy").file(kot).with(csrf()))
            .andExpect(status().is3xxRedirection());
        mvc.perform(multipart("/api/obrazy").file(kot).with(csrf()).with(user("rodzic").roles("ADMIN")))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.name").value("moj-kot-1.png"))
            .andExpect(jsonPath("$.marker").value("[obraz moj-kot-1.png]"));
        mvc.perform(multipart("/api/obrazy").file(kot).with(csrf()).with(user("rodzic").roles("ADMIN")))
            .andExpect(jsonPath("$.name").value("moj-kot-1-2.png"));
        mvc.perform(get("/api/obrazy").with(user("rodzic").roles("ADMIN"))).andExpect(jsonPath("$", hasSize(2)));
        // uczeń (bez logowania) widzi obrazek
        mvc.perform(get("/obrazy/moj-kot-1.png")).andExpect(status().isOk()).andExpect(content().bytes(PNG));
        mvc.perform(delete("/api/obrazy/moj-kot-1-2.png").with(csrf()).with(user("rodzic").roles("ADMIN")))
            .andExpect(jsonPath("$.deleted").value(true));
        mvc.perform(get("/api/obrazy").with(user("rodzic").roles("ADMIN"))).andExpect(jsonPath("$", hasSize(1)));
    }

    @Test
    @DisplayName("[R-43] serwer odrzuca SVG i pliki udające obrazki")
    void rejectsSvgAndFakeImages() throws Exception {
        mvc.perform(multipart("/api/obrazy").file(new MockMultipartFile("file", "x.svg", "image/svg+xml", "<svg/>".getBytes()))
                .with(csrf()).with(user("rodzic").roles("ADMIN")))
            .andExpect(status().isBadRequest());
        mvc.perform(multipart("/api/obrazy").file(new MockMultipartFile("file", "x.png", "image/png", "<html>".getBytes()))
                .with(csrf()).with(user("rodzic").roles("ADMIN")))
            .andExpect(status().isBadRequest());
        mvc.perform(delete("/api/obrazy/..%2Fnauka.db").with(csrf()).with(user("rodzic").roles("ADMIN")))
            .andExpect(status().is4xxClientError());
    }
}
