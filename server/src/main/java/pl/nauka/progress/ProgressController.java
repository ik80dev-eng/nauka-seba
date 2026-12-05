package pl.nauka.progress;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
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

    static final long STUDENT = 1;
    private static final int MAX_BATCH = 1000;

    private final ProgressService progress;
    private final ObjectMapper mapper;

    public ProgressController(ProgressService progress, ObjectMapper mapper) {
        this.progress = progress;
        this.mapper = mapper;
    }

    @PostMapping("/events")
    public Map<String, Integer> events(@RequestBody List<ProgressService.AnswerEvent> events) {
        if (events.size() > MAX_BATCH) throw bad("Za dużo zdarzeń naraz (max " + MAX_BATCH + ")");
        for (ProgressService.AnswerEvent e : events) {
            if (blank(e.id()) || blank(e.setId()) || blank(e.itemKey())) throw bad("Zdarzenie wymaga id, setId i itemKey");
        }
        return Map.of("received", events.size(), "added", progress.record(STUDENT, events));
    }

    @PostMapping("/sessions")
    public Map<String, Boolean> session(@RequestBody ProgressService.SessionDto s) {
        if (blank(s.id()) || s.setIds() == null || s.setIds().isEmpty()) throw bad("Sesja wymaga id i setIds");
        if (!"nauka".equals(s.mode()) && !"test".equals(s.mode())) throw bad("Tryb: nauka albo test");
        if (s.questions() < 0 || s.correct() < 0 || s.correct() > s.questions()) throw bad("Niepoprawne liczby pytań");
        if (blank(s.startedAt()) || blank(s.endedAt())) throw bad("Sesja wymaga startedAt i endedAt");
        try {
            return Map.of("added", progress.recordSession(STUDENT, s, mapper.writeValueAsString(s.setIds())));
        } catch (JsonProcessingException e) {
            throw bad("Niepoprawne setIds");
        }
    }

    @GetMapping("/progress")
    public List<ProgressService.ItemProgress> progress(@RequestParam(name = "set", required = false) String setId) {
        return progress.progress(STUDENT, setId);
    }

    private static boolean blank(String s) {
        return s == null || s.isBlank();
    }

    private static ResponseStatusException bad(String why) {
        return new ResponseStatusException(HttpStatus.BAD_REQUEST, why);
    }
}
