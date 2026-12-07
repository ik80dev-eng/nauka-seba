package pl.nauka;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;

import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.startsWith;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = {
    "nauka.admin.password=test-haslo-123",
    "server.servlet.session.cookie.secure=false",
    "nauka.test.context=backup"
})
@AutoConfigureMockMvc
class BackupTest {

    @Autowired MockMvc mvc;
    @Autowired JdbcTemplate jdbc;
    @Autowired ObjectMapper json;

    /** Osobna baza i katalog kopii (random.uuid losuje przy każdym odczycie, więc ustawiamy raz). */
    @DynamicPropertySource
    static void dirs(DynamicPropertyRegistry r) {
        String id = UUID.randomUUID().toString();
        r.add("spring.datasource.url", () -> "jdbc:sqlite:target/test-backup-" + id + ".db");
        r.add("nauka.db.path", () -> "target/test-backup-" + id + ".db");
        r.add("nauka.backup.dir", () -> "target/test-kopie-" + id);
    }

    static RequestPostProcessor admin() {
        return SecurityMockMvcRequestPostProcessors.user("rodzic").roles("ADMIN");
    }

    @Test
    void kopiaPobranieIPrzywrocenie() throws Exception {
        mvc.perform(get("/api/admin/backups")).andExpect(status().is3xxRedirection());

        // przy starcie powstaje kopia automatyczna
        mvc.perform(get("/api/admin/backups").with(admin())).andExpect(jsonPath("$", hasSize(1)))
            .andExpect(jsonPath("$[0].kind").value("auto"));

        String body = mvc.perform(post("/api/admin/backups").with(admin()).with(csrf()))
            .andExpect(status().isOk()).andExpect(jsonPath("$.name", startsWith("reczna-")))
            .andReturn().getResponse().getContentAsString();
        String name = json.readTree(body).path("name").asText();

        byte[] file = mvc.perform(get("/api/admin/backups/" + name).with(admin()))
            .andExpect(status().isOk()).andReturn().getResponse().getContentAsByteArray();
        assertThat(new String(Arrays.copyOf(file, 15), StandardCharsets.US_ASCII)).isEqualTo("SQLite format 3");
        mvc.perform(get("/api/admin/backups/..%2F..%2Fpom.xml").with(admin())).andExpect(status().is4xxClientError());
        mvc.perform(get("/api/admin/backups/pom.xml").with(admin())).andExpect(status().isNotFound());

        // zmiana po kopii, potem przywrócenie wgranego pliku kopii: zmiana znika, poprzedni stan trafia do kopii „przed-przywroceniem”
        jdbc.update("INSERT INTO student(id, name) VALUES (77, 'Ola')");
        String r = mvc.perform(multipart("/api/admin/backups/restore")
                .file(new MockMultipartFile("file", name, MediaType.APPLICATION_OCTET_STREAM_VALUE, file))
                .with(admin()).with(csrf()))
            .andExpect(status().isOk()).andExpect(jsonPath("$.safetyBackup", startsWith("przed-przywroceniem-")))
            .andReturn().getResponse().getContentAsString();
        assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM student WHERE id = 77", Integer.class)).isZero();
        assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM item_set", Integer.class)).isPositive();

        // przywrócenie kopii z serwera (tej sprzed przywrócenia) oddaje Olę
        String safety = json.readTree(r).path("safetyBackup").asText();
        mvc.perform(multipart("/api/admin/backups/restore").param("name", safety).with(admin()).with(csrf()))
            .andExpect(status().isOk());
        assertThat(jdbc.queryForObject("SELECT name FROM student WHERE id = 77", String.class)).isEqualTo("Ola");

        // śmieci nie przechodzą
        mvc.perform(multipart("/api/admin/backups/restore")
                .file(new MockMultipartFile("file", "x.db", "application/octet-stream", "to nie baza".getBytes()))
                .with(admin()).with(csrf()))
            .andExpect(status().isBadRequest());

        JsonNode st = json.readTree(mvc.perform(get("/api/admin/status").with(admin())).andExpect(status().isOk())
            .andReturn().getResponse().getContentAsString());
        assertThat(st.path("version").asText()).isNotBlank();
        assertThat(st.path("dbSize").asLong()).isPositive();
        assertThat(st.path("lastBackup").path("name").asText()).isNotBlank();

        mvc.perform(delete("/api/admin/backups/" + name).with(admin()).with(csrf())).andExpect(status().isOk());
        mvc.perform(delete("/api/admin/backups/" + name).with(admin()).with(csrf())).andExpect(status().isNotFound());
    }
}
