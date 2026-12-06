package pl.nauka.progress;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import pl.nauka.app.StudentService;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Map;

/**
 * Postęp ucznia (R-25, R-36). Na razie jeden uczeń (id 1).
 * POST /api/events     — paczka odpowiedzi [{id, setId, itemKey, correct, at}], można wysłać ponownie
 * POST /api/sessions   — zakończona sesja nauki lub testu
 * GET  /api/progress   — poziomy pytań (opcjonalnie ?set=be)
 */
@RestController
@RequestMapping("/api")
public class ProgressController {

    private static final int MAX_BATCH = 1000;

    private final ProgressService progress;
    private final ObjectMapper mapper;
    private final StudentService students;

    public ProgressController(ProgressService progress, ObjectMapper mapper, StudentService students) {
        this.progress = progress;
        this.mapper = mapper;
        this.students = students;
    }

    @PostMapping("/events")
    public Map<String, Integer> events(@RequestHeader(value = StudentService.HEADER, required = false) Long student,
                                       @RequestBody List<ProgressService.AnswerEvent> events) {
        if (events.size() > MAX_BATCH) throw bad("Za dużo zdarzeń naraz (max " + MAX_BATCH + ")");
        for (ProgressService.AnswerEvent e : events) {
            if (blank(e.id()) || blank(e.setId()) || blank(e.itemKey())) throw bad("Zdarzenie wymaga id, setId i itemKey");
        }
        // uczeń usunięty przez rodzica, a urządzenie miało jeszcze jego odpowiedzi offline — przyjmujemy i pomijamy
        if (student != null && !students.exists(student)) return Map.of("received", events.size(), "added", 0);
        return Map.of("received", events.size(), "added", progress.record(students.require(student), events));
    }

    @PostMapping("/sessions")
    public Map<String, Boolean> session(@RequestHeader(value = StudentService.HEADER, required = false) Long student,
                                       @RequestBody ProgressService.SessionDto s) {
        if (blank(s.id()) || s.setIds() == null || s.setIds().isEmpty()) throw bad("Sesja wymaga id i setIds");
        if (!"nauka".equals(s.mode()) && !"test".equals(s.mode())) throw bad("Tryb: nauka albo test");
        if (s.questions() < 0 || s.correct() < 0 || s.correct() > s.questions()) throw bad("Niepoprawne liczby pytań");
        if (blank(s.startedAt()) || blank(s.endedAt())) throw bad("Sesja wymaga startedAt i endedAt");
        if (student != null && !students.exists(student)) return Map.of("added", false);
        try {
            return Map.of("added", progress.recordSession(students.require(student), s, mapper.writeValueAsString(s.setIds())));
        } catch (JsonProcessingException e) {
            throw bad("Niepoprawne setIds");
        }
    }

    @GetMapping("/progress")
    public List<ProgressService.ItemProgress> progress(@RequestHeader(value = StudentService.HEADER, required = false) Long student,
                                                       @RequestParam(name = "set", required = false) String setId) {
        return progress.progress(students.require(student), setId);
    }

    private static boolean blank(String s) {
        return s == null || s.isBlank();
    }

    private static ResponseStatusException bad(String why) {
        return new ResponseStatusException(HttpStatus.BAD_REQUEST, why);
    }
}
