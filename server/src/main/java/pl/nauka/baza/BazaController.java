package pl.nauka.baza;

import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.time.ZoneId;

/**
 * R-84: kopia całej bazy do apki na Androida (android-training-app), która ćwiczy bez internetu.
 * VACUUM INTO robi spójną kopię w jednym pliku (bez dziennika WAL), także gdy serwer w tym czasie zapisuje.
 */
@RestController
@RequestMapping("/api")
public class BazaController {
    private final JdbcTemplate jdbc;

    public BazaController(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @GetMapping("/baza")
    public ResponseEntity<byte[]> download() throws IOException {
        Path dir = Files.createTempDirectory("nauka-baza");
        Path copy = dir.resolve("nauka.db");
        try {
            jdbc.execute("VACUUM INTO '" + copy.toAbsolutePath().toString().replace("'", "''") + "'");
            byte[] bytes = Files.readAllBytes(copy);
            String name = "nauka-" + LocalDate.now(ZoneId.of("Europe/Warsaw")) + ".db";
            return ResponseEntity.ok()
                .contentType(MediaType.APPLICATION_OCTET_STREAM)
                .header(HttpHeaders.CONTENT_DISPOSITION, ContentDisposition.attachment().filename(name).build().toString())
                .header(HttpHeaders.CACHE_CONTROL, "no-store")
                .body(bytes);
        } finally {
            Files.deleteIfExists(copy);
            Files.deleteIfExists(dir);
        }
    }
}
