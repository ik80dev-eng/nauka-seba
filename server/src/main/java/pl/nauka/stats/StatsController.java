package pl.nauka.stats;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

/**
 * Panel rodzica (R-50), tylko rodzic:
 * GET /api/stats?student=1  — statystyki ucznia dla całego materiału
 * GET /api/stats/students   — lista uczniów do wyboru
 * GET /api/stats/time?student=1 — czas nauki i ostatnie podejścia (R-67)
 */
@RestController
@RequestMapping("/api/stats")
public class StatsController {

    private final StatsService stats;
    private final TimeService time;
    private final JdbcTemplate jdbc;
    private final SuggestionService suggestions;

    public StatsController(StatsService stats, TimeService time, JdbcTemplate jdbc, SuggestionService suggestions) {
        this.suggestions = suggestions;
        this.stats = stats;
        this.time = time;
        this.jdbc = jdbc;
    }

    /** R-73: podpowiedzi dla rodzica z danych ucznia. */
    @GetMapping("/suggestions")
    public List<SuggestionService.Suggestion> suggestions(@RequestParam(name = "student", defaultValue = "1") long student) {
        return suggestions.suggestions(student);
    }

    @GetMapping("/time")
    public TimeService.Time time(@RequestParam(name = "student", defaultValue = "1") long student) {
        return time.time(student);
    }

    @GetMapping
    public StatsService.Stats get(@RequestParam(name = "student", defaultValue = "1") long student) {
        return stats.stats(student);
    }

    @GetMapping("/students")
    public List<Map<String, Object>> students() {
        return jdbc.queryForList("SELECT id, name FROM student ORDER BY id");
    }
}
