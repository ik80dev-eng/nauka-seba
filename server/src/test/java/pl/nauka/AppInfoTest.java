package pl.nauka;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import pl.nauka.app.AppInfoController;

import java.nio.file.Files;
import java.nio.file.Path;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.greaterThan;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = {
    "nauka.admin.password=test-haslo-123",
    "spring.datasource.url=jdbc:sqlite:target/test-${random.uuid}.db",
    "server.servlet.session.cookie.secure=false"
})
@AutoConfigureMockMvc
class AppInfoTest {

    @Autowired
    MockMvc mvc;

    @Autowired
    AppInfoController info;

    @Test
    @DisplayName("[R-48] wersja publiczna i zgodna z pom.xml")
    void versionIsPublicAndMatchesPom() throws Exception {
        mvc.perform(get("/api/version"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.version").value(info.version()))
            .andExpect(jsonPath("$.versions.length()").value(greaterThan(1)))
            .andExpect(jsonPath("$.features[0].items.length()").value(greaterThan(3)));
        // nowa wersja: wpis w wersje.json i ta sama wersja w pom.xml
        assertThat(Files.readString(Path.of("pom.xml"))).contains("<version>" + info.version() + "</version>");
    }

    @Test
    @DisplayName("[R-49] uczeń ustawia swoje imię")
    void studentSetsOwnName() throws Exception {
        mvc.perform(get("/api/student")).andExpect(jsonPath("$.named").value(false)).andExpect(jsonPath("$.name").value("Uczeń"));
        mvc.perform(post("/api/student/name").with(csrf()).contentType(MediaType.APPLICATION_JSON).content("{\"name\":\"  sebastian \"}"))
            .andExpect(status().isOk()).andExpect(jsonPath("$.name").value("Sebastian"));
        mvc.perform(get("/api/student")).andExpect(jsonPath("$.named").value(true)).andExpect(jsonPath("$.name").value("Sebastian"));
        mvc.perform(post("/api/student/name").with(csrf()).contentType(MediaType.APPLICATION_JSON).content("{\"name\":\"<script>\"}"))
            .andExpect(status().isBadRequest());
        mvc.perform(post("/api/student/name").with(csrf()).contentType(MediaType.APPLICATION_JSON).content("{\"name\":\"\"}"))
            .andExpect(status().isBadRequest());
    }
}
