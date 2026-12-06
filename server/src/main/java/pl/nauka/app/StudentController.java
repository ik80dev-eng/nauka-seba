package pl.nauka.app;

import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import java.util.Map;

/**
 * Imię ucznia (R-49). Publiczne: uczeń podaje imię sam na ekranie startowym, rodzic może je zmienić w panelu.
 * GET  /api/student        → {"name":"Seba","named":true}
 * POST /api/student/name   {"name":"Seba"}
 */
@RestController
@RequestMapping("/api/student")
public class StudentController {

    static final long STUDENT = 1;
    static final String DEFAULT_NAME = "Uczeń";
    private final JdbcTemplate jdbc;

    public StudentController(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public record Student(String name, boolean named) {}

    @GetMapping
    public Student get() {
        String name = jdbc.queryForList("SELECT name FROM student WHERE id = ?", String.class, STUDENT).stream().findFirst().orElse(DEFAULT_NAME);
        return new Student(name, !DEFAULT_NAME.equals(name));
    }

    @PostMapping("/name")
    public Student setName(@RequestBody Map<String, String> body) {
        String name = body.getOrDefault("name", "") == null ? "" : body.get("name").trim().replaceAll("\\s+", " ");
        if (!name.matches("\\p{L}[\\p{L} .'-]{0,29}")) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Imię: same litery, najwyżej 30 znaków");
        }
        name = Character.toUpperCase(name.charAt(0)) + name.substring(1);
        jdbc.update("UPDATE student SET name = ? WHERE id = ?", name, STUDENT);
        return get();
    }
}
