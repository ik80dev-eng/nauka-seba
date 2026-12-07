package pl.nauka.backup;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.core.io.ClassPathResource;
import org.springframework.jdbc.datasource.init.ScriptUtils;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import pl.nauka.material.SeedLoader;

import javax.sql.DataSource;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Arrays;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.regex.Pattern;
import java.util.stream.Stream;

/**
 * Kopie zapasowe bazy (R-54). Kopia to spójny plik SQLite zrobiony poleceniem „backup to” sterownika sqlite-jdbc,
 * czyli w trakcie pracy serwera, bez zatrzymywania aplikacji.
 * <ul>
 *   <li>automatycznie codziennie o 3:17 (czas polski) i przy starcie, gdy ostatnia kopia ma ponad dobę
 *       (malinka bywa wyłączona w nocy);</li>
 *   <li>trzymamy {@value #KEEP_AUTO} najnowszych kopii automatycznych; kopie ręczne i „przed przywróceniem” zostają, aż rodzic je usunie;</li>
 *   <li>przywrócenie podmienia zawartość bazy w miejscu (polecenie „restore from”), wcześniej zapisuje kopię bieżącego stanu.</li>
 * </ul>
 */
@Service
public class BackupService {

    static final int KEEP_AUTO = 14;
    static final ZoneId ZONE = ZoneId.of("Europe/Warsaw");
    private static final DateTimeFormatter STAMP = DateTimeFormatter.ofPattern("yyyy-MM-dd-HHmmss");
    /** auto-2026-12-07-031700.db, reczna-…, przed-przywroceniem-… */
    static final Pattern NAME = Pattern.compile("^(auto|reczna|przed-przywroceniem)-\\d{4}-\\d{2}-\\d{2}-\\d{6}\\.db$");
    private static final byte[] SQLITE_MAGIC = "SQLite format 3\0".getBytes(StandardCharsets.US_ASCII);
    /** Tabele, które musi mieć plik, żeby dało się go przywrócić. */
    private static final List<String> REQUIRED = List.of("student", "progress", "goal", "item_set");
    private static final Logger log = LoggerFactory.getLogger(BackupService.class);

    public record BackupInfo(String name, String kind, long size, String createdAt) {}

    private final DataSource dataSource;
    private final SeedLoader seed;
    private final Path dir;

    public BackupService(DataSource dataSource, SeedLoader seed, @Value("${nauka.backup.dir}") String dir) {
        this.dataSource = dataSource;
        this.seed = seed;
        this.dir = Path.of(dir).toAbsolutePath().normalize();
    }

    public Path dir() { return dir; }

    public synchronized List<BackupInfo> list() throws IOException {
        if (!Files.isDirectory(dir)) return List.of();
        try (Stream<Path> files = Files.list(dir)) {
            return files.filter(p -> NAME.matcher(p.getFileName().toString()).matches())
                .sorted(Comparator.comparing((Path p) -> p.getFileName().toString().replaceAll("^[a-z-]+?-(?=\\d)", "")).reversed())
                .map(this::info).toList();
        }
    }

    private BackupInfo info(Path p) {
        String n = p.getFileName().toString();
        String kind = n.startsWith("auto-") ? "auto" : n.startsWith("reczna-") ? "reczna" : "przed-przywroceniem";
        try {
            return new BackupInfo(n, kind, Files.size(p), Files.getLastModifiedTime(p).toInstant().toString());
        } catch (IOException e) {
            return new BackupInfo(n, kind, 0, null);
        }
    }

    /** Plik kopii o podanej nazwie albo null (nazwa spoza wzorca też daje null — bez wychodzenia z katalogu). */
    public Path file(String name) {
        if (name == null || !NAME.matcher(name).matches()) return null;
        Path p = dir.resolve(name).normalize();
        return p.startsWith(dir) && Files.isRegularFile(p) ? p : null;
    }

    public synchronized BackupInfo create(String kind) throws IOException, SQLException {
        Files.createDirectories(dir);
        String name = kind + "-" + ZonedDateTime.now(ZONE).format(STAMP) + ".db";
        Path target = dir.resolve(name);
        Path tmp = dir.resolve(name + ".tmp");
        Files.deleteIfExists(tmp);
        try (Connection c = dataSource.getConnection(); Statement st = c.createStatement()) {
            st.executeUpdate("backup to " + quote(tmp));
        }
        Files.move(tmp, target, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
        if (kind.equals("auto")) prune();
        log.info("Kopia bazy: {}", name);
        return info(target);
    }

    public synchronized boolean delete(String name) throws IOException {
        Path p = file(name);
        return p != null && Files.deleteIfExists(p);
    }

    private void prune() throws IOException {
        List<BackupInfo> autos = list().stream().filter(b -> b.kind().equals("auto")).toList();
        for (BackupInfo b : autos.subList(Math.min(KEEP_AUTO, autos.size()), autos.size())) {
            Files.deleteIfExists(dir.resolve(b.name()));
        }
    }

    /**
     * Przywraca bazę z pliku (np. wgranego przez rodzica). Sprawdza, że to baza tej aplikacji,
     * zapisuje kopię bieżącego stanu, podmienia bazę, a potem dokłada brakujące tabele, kolumny i materiał
     * (kopia mogła powstać w starszej wersji aplikacji).
     * @return kopia zrobiona tuż przed przywróceniem
     */
    public synchronized BackupInfo restore(InputStream upload) throws IOException, SQLException {
        Files.createDirectories(dir);
        Path incoming = Files.createTempFile(dir, "wgrana-", ".tmp");
        try {
            Files.copy(upload, incoming, StandardCopyOption.REPLACE_EXISTING);
            validate(incoming);
            BackupInfo safety = create("przed-przywroceniem");
            try (Connection c = dataSource.getConnection()) {
                try (Statement st = c.createStatement()) {
                    st.executeUpdate("restore from " + quote(incoming));
                }
                ScriptUtils.executeSqlScript(c, new ClassPathResource("schema.sql"));
            }
            try {
                seed.run(null);
            } catch (Exception e) {
                throw new IllegalStateException("Przywrócono bazę, ale nie udało się uzupełnić materiału: " + e.getMessage(), e);
            }
            log.info("Przywrócono bazę z wgranego pliku; poprzedni stan w {}", safety.name());
            return safety;
        } finally {
            Files.deleteIfExists(incoming);
        }
    }

    /** Odrzuca plik, który nie jest bazą SQLite tej aplikacji. */
    static void validate(Path file) throws IOException {
        byte[] head = new byte[SQLITE_MAGIC.length];
        try (InputStream in = Files.newInputStream(file)) {
            if (in.readNBytes(head, 0, head.length) != head.length || !Arrays.equals(head, SQLITE_MAGIC)) {
                throw new IllegalArgumentException("To nie jest plik bazy SQLite.");
            }
        }
        Set<String> tables = new HashSet<>();
        try (Connection c = DriverManager.getConnection("jdbc:sqlite:file:" + file + "?mode=ro");
             ResultSet rs = c.createStatement().executeQuery("SELECT name FROM sqlite_master WHERE type = 'table'")) {
            while (rs.next()) tables.add(rs.getString(1));
        } catch (SQLException e) {
            throw new IllegalArgumentException("Nie mogę odczytać pliku bazy: " + e.getMessage());
        }
        List<String> missing = REQUIRED.stream().filter(t -> !tables.contains(t)).toList();
        if (!missing.isEmpty()) {
            throw new IllegalArgumentException("To nie jest kopia tej aplikacji (brak tabel: " + String.join(", ", missing) + ").");
        }
    }

    private static String quote(Path p) {
        String s = p.toString();
        if (s.contains("'")) throw new IllegalArgumentException("Niedozwolona ścieżka kopii");
        return "'" + s + "'";
    }

    /** Ostatnia kopia dowolnego rodzaju (do stanu serwera). */
    public BackupInfo latest() throws IOException {
        return list().stream().findFirst().orElse(null);
    }

    @Scheduled(cron = "0 17 3 * * *", zone = "Europe/Warsaw")
    public void nightly() {
        try {
            create("auto");
        } catch (Exception e) {
            log.error("Nie udała się automatyczna kopia bazy", e);
        }
    }

    /** Malinka bywa wyłączona o 3:17 — przy starcie nadrabiamy, jeśli ostatnia kopia automatyczna ma ponad dobę. */
    @EventListener(ApplicationReadyEvent.class)
    public void catchUp() {
        try {
            BackupInfo last = list().stream().filter(b -> b.kind().equals("auto")).findFirst().orElse(null);
            if (last == null || last.createdAt() == null
                || Duration.between(Instant.parse(last.createdAt()), Instant.now()).compareTo(Duration.ofHours(24)) > 0) {
                create("auto");
            }
        } catch (Exception e) {
            log.error("Nie udała się kopia bazy przy starcie", e);
        }
    }
}
