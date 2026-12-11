package pl.nauka.app;

import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

/**
 * Uczniowie (R-51). Urządzenie wysyła wybranego ucznia w nagłówku X-Student; bez nagłówka — uczeń 1
 * (zgodność ze starszą wersją aplikacji i z odpowiedziami zapisanymi offline przed aktualizacją).
 */
@Service
public class StudentService {

    public static final String HEADER = "X-Student";
    public static final long FIRST = 1;
    public static final String DEFAULT_NAME = "Uczeń";
    public static final int MAX_STUDENTS = 20;

    /** theme: wygląd aplikacji ucznia (R-79) — „klocki” (motyw klocki i bloki, R-72) albo „zwykly”. */
    public record Student(long id, String name, boolean named, String theme) {}

    public static final String THEME_KLOCKI = "klocki", THEME_ZWYKLY = "zwykly";

    private final JdbcTemplate jdbc;

    public StudentService(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public List<Student> list() {
        return jdbc.query("SELECT id, name, theme FROM student ORDER BY name COLLATE NOCASE, id",
            (rs, n) -> new Student(rs.getLong(1), rs.getString(2), !DEFAULT_NAME.equals(rs.getString(2)), rs.getString(3)));
    }

    public boolean exists(long id) {
        Integer n = jdbc.queryForObject("SELECT COUNT(*) FROM student WHERE id = ?", Integer.class, id);
        return n != null && n > 0;
    }

    /** Uczeń z nagłówka; nieznany → 404, żeby aplikacja pokazała wybór ucznia. */
    public long require(Long header) {
        long id = header == null ? FIRST : header;
        if (!exists(id)) throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Nie ma ucznia " + id + " — wybierz ucznia na ekranie startowym");
        return id;
    }

    public Student get(long id) {
        return list().stream().filter(s -> s.id() == id).findFirst()
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Nie ma ucznia " + id));
    }

    public static String cleanName(String raw) {
        String name = raw == null ? "" : raw.trim().replaceAll("\\s+", " ");
        if (!name.matches("\\p{L}[\\p{L} .'-]{0,29}")) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Imię: same litery, najwyżej 30 znaków");
        }
        return Character.toUpperCase(name.charAt(0)) + name.substring(1);
    }

    private void unique(String name, long exceptId) {
        Integer n = jdbc.queryForObject("SELECT COUNT(*) FROM student WHERE lower(name) = lower(?) AND id <> ?", Integer.class, name, exceptId);
        if (n != null && n > 0) throw new ResponseStatusException(HttpStatus.CONFLICT, "Uczeń o imieniu " + name + " już jest — wybierz go z listy");
    }

    @Transactional
    public Student create(String rawName) {
        String name = cleanName(rawName);
        Integer count = jdbc.queryForObject("SELECT COUNT(*) FROM student", Integer.class);
        if (count != null && count >= MAX_STUDENTS) throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Najwyżej " + MAX_STUDENTS + " uczniów");
        unique(name, -1);
        jdbc.update("INSERT INTO student(name) VALUES (?)", name);
        Long id = jdbc.queryForObject("SELECT last_insert_rowid()", Long.class);
        return get(id);
    }

    public Student rename(long id, String rawName) {
        get(id);
        String name = cleanName(rawName);
        unique(name, id);
        jdbc.update("UPDATE student SET name = ? WHERE id = ?", name, id);
        return get(id);
    }

    /** R-79: wygląd aplikacji dla ucznia — motyw klocki i bloki tylko u tego, kto go lubi. */
    public Student setTheme(long id, String theme) {
        get(id);
        if (!THEME_KLOCKI.equals(theme) && !THEME_ZWYKLY.equals(theme)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Motyw: klocki albo zwykly");
        }
        jdbc.update("UPDATE student SET theme = ? WHERE id = ?", theme, id);
        return get(id);
    }

    /** Usuwa ucznia razem z jego celami, postępem, odpowiedziami i testami. Ostatniego ucznia nie można usunąć. */
    @Transactional
    public void delete(long id) {
        get(id);
        Integer count = jdbc.queryForObject("SELECT COUNT(*) FROM student", Integer.class);
        if (count != null && count <= 1) throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Nie można usunąć jedynego ucznia — zmień mu imię");
        for (String t : List.of("goal", "progress", "answer_event", "learned", "session")) {
            jdbc.update("DELETE FROM " + t + " WHERE student_id = ?", id);
        }
        jdbc.update("DELETE FROM student WHERE id = ?", id);
    }
}
