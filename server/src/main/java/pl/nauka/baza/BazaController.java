package pl.nauka.baza;

import org.springframework.beans.factory.annotation.Value;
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
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.util.stream.Stream;
import java.time.LocalDate;
import java.time.ZoneId;

/**
 * R-84: kopia całej bazy do apki na Androida (android-training-app), która ćwiczy bez internetu.
 * VACUUM INTO robi spójną kopię w jednym pliku (bez dziennika WAL), także gdy serwer w tym czasie zapisuje.
 * Obrazki wgrane przez rodzica (IMAGES_DIR) jadą w tym samym pliku, w tabeli obraz_plik — telefon nie ma sieci,
 * a pytania mogą ich używać ([obraz nazwa.png]). Rysunki dołączone do aplikacji telefon ma we własnej paczce.
 */
@RestController
@RequestMapping("/api")
public class BazaController {
    /** Jak w ImageController: wgrywane pliki mają najwyżej 3 MB. */
    static final long MAX_PLIK = 3L * 1024 * 1024;

    private final JdbcTemplate jdbc;
    private final Path obrazy;

    public BazaController(JdbcTemplate jdbc, @Value("${nauka.images.dir}") String imagesDir) {
        this.jdbc = jdbc;
        this.obrazy = Path.of(imagesDir).toAbsolutePath().normalize();
    }

    @GetMapping("/baza")
    public ResponseEntity<byte[]> download() throws IOException {
        Path dir = Files.createTempDirectory("nauka-baza");
        Path copy = dir.resolve("nauka.db");
        try {
            jdbc.execute("VACUUM INTO '" + copy.toAbsolutePath().toString().replace("'", "''") + "'");
            dolaczObrazki(copy);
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

    /** Tabela obraz_plik(sciezka, dane) w kopii bazy: wszystkie obrazki wgrane przez rodzica. */
    private void dolaczObrazki(Path kopia) throws IOException {
        try (Connection c = DriverManager.getConnection("jdbc:sqlite:" + kopia.toAbsolutePath())) {
            c.createStatement().execute("CREATE TABLE IF NOT EXISTS obraz_plik (sciezka TEXT PRIMARY KEY, dane BLOB NOT NULL)");
            if (!Files.isDirectory(obrazy)) return;
            try (Stream<Path> pliki = Files.list(obrazy);
                 PreparedStatement ins = c.prepareStatement("INSERT OR REPLACE INTO obraz_plik(sciezka, dane) VALUES (?, ?)")) {
                for (Path p : (Iterable<Path>) pliki::iterator) {
                    if (!Files.isRegularFile(p) || p.getFileName().toString().startsWith(".") || Files.size(p) > MAX_PLIK) continue;
                    ins.setString(1, p.getFileName().toString());
                    ins.setBytes(2, Files.readAllBytes(p));
                    ins.executeUpdate();
                }
            }
        } catch (SQLException e) {
            throw new IOException("Nie udało się dołączyć obrazków do kopii bazy: " + e.getMessage(), e);
        }
    }
}
