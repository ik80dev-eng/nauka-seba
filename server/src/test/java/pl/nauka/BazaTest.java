package pl.nauka;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.web.servlet.MockMvc;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.ResultSet;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = {
    "nauka.admin.password=test-haslo-123",
    "spring.datasource.url=jdbc:sqlite:target/test-baza.db",
    "server.servlet.session.cookie.secure=false",
    "nauka.images.dir=target/test-obrazy-baza"
})
@AutoConfigureMockMvc
class BazaTest {
    @Autowired
    MockMvc mvc;

    @Test
    @DisplayName("[R-84] kopia bazy do apki na Androida: tylko rodzic, plik SQLite z materiałem i uczniami")
    void download() throws Exception {
        mvc.perform(get("/api/baza")).andExpect(status().is3xxRedirection());
        byte[] body = mvc.perform(get("/api/baza").with(user("rodzic").roles("ADMIN")))
            .andExpect(status().isOk())
            .andExpect(header().string("Content-Disposition", org.hamcrest.Matchers.matchesPattern("attachment; filename=\"nauka-\\d{4}-\\d{2}-\\d{2}\\.db\"")))
            .andReturn().getResponse().getContentAsByteArray();
        assertThat(new String(body, 0, 16, StandardCharsets.US_ASCII)).isEqualTo("SQLite format 3\u0000");
        Path f = Files.createTempFile("kopia", ".db");
        Files.write(f, body);
        try (Connection c = DriverManager.getConnection("jdbc:sqlite:" + f);
             ResultSet items = c.createStatement().executeQuery("SELECT COUNT(*) FROM item");
             ResultSet students = c.createStatement().executeQuery("SELECT COUNT(*) FROM student")) {
            assertThat(items.getInt(1)).isGreaterThan(100);
            assertThat(students.getInt(1)).isGreaterThan(0);
        } finally {
            Files.deleteIfExists(f);
        }
    }

    @Test
    @DisplayName("[R-84] obrazki wgrane przez rodzica jadą w kopii bazy (tabela obraz_plik), bo telefon nie ma sieci")
    void uploadedImages() throws Exception {
        Path dir = Files.createDirectories(Path.of("target/test-obrazy-baza"));
        byte[] png = {(byte) 0x89, 'P', 'N', 'G', 13, 10, 26, 10, 1, 2, 3};
        Files.write(dir.resolve("kot.png"), png);
        byte[] body = mvc.perform(get("/api/baza").with(user("rodzic").roles("ADMIN")))
            .andExpect(status().isOk()).andReturn().getResponse().getContentAsByteArray();
        Path f = Files.createTempFile("kopia", ".db");
        Files.write(f, body);
        try (Connection c = DriverManager.getConnection("jdbc:sqlite:" + f);
             ResultSet r = c.createStatement().executeQuery("SELECT dane FROM obraz_plik WHERE sciezka = 'kot.png'")) {
            assertThat(r.next()).isTrue();
            assertThat(r.getBytes(1)).isEqualTo(png);
        } finally {
            Files.deleteIfExists(dir.resolve("kot.png"));
            Files.deleteIfExists(f);
        }
    }
}
