package pl.nauka.resume;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;
import pl.nauka.app.StudentService;

import java.util.Map;

/**
 * Wznowienie przerwanej rundy i testu na innym urządzeniu (R-66).
 * GET /api/wznowienie?goal=ID            — {"runda": …|null, "test": …|null} dla wybranego ucznia
 * PUT /api/wznowienie {goalId, kind, data} — zapis; data = null usuwa
 */
@RestController
@RequestMapping("/api/wznowienie")
public class ResumeController {

    public record ResumeInput(Long goalId, String kind, JsonNode data) {}

    private final ResumeService service;
    private final StudentService students;
    private final JdbcTemplate jdbc;

    public ResumeController(ResumeService service, StudentService students, JdbcTemplate jdbc) {
        this.service = service;
        this.students = students;
        this.jdbc = jdbc;
    }

    @GetMapping
    public Map<String, JsonNode> get(@RequestHeader(value = StudentService.HEADER, required = false) Long student,
                                     @RequestParam("goal") long goal) {
        return service.get(students.require(student), goal);
    }

    @PutMapping
    public Map<String, Boolean> put(@RequestHeader(value = StudentService.HEADER, required = false) Long student,
                                    @RequestBody ResumeInput in) throws JsonProcessingException {
        if (in.goalId() == null) throw bad("Brak goalId");
        if (!ResumeService.RUNDA.equals(in.kind()) && !ResumeService.TEST.equals(in.kind())) throw bad("Rodzaj: runda albo test");
        // uczeń usunięty, a urządzenie wysyła jeszcze stary zapis — pomijamy
        if (student != null && !students.exists(student)) return Map.of("ok", false);
        long sid = students.require(student);
        Integer n = jdbc.queryForObject("SELECT COUNT(*) FROM goal WHERE id = ? AND student_id = ?", Integer.class, in.goalId(), sid);
        if (n == null || n == 0) throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Nie ma takiego celu ucznia");
        try {
            service.put(sid, in.goalId(), in.kind(), in.data());
        } catch (IllegalArgumentException e) {
            throw bad(e.getMessage());
        }
        return Map.of("ok", true);
    }

    private static ResponseStatusException bad(String why) {
        return new ResponseStatusException(HttpStatus.BAD_REQUEST, why);
    }
}
