package pl.nauka.progress;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;

/**
 * Postęp ucznia (R-19, R-25) i zdarzenia odpowiedzi (R-36).
 * Zasada poziomu jak w aplikacjach: dobra odpowiedź +1, błędna −2, zakres 0–5.
 * Zdarzenie o tym samym id liczy się tylko raz, więc aplikacja może bezpiecznie wysłać je ponownie.
 */
@Service
public class ProgressService {

    public static final int MAX_LEVEL = 5;
    public static final int MASTERED_LEVEL = 3;

    /** learned = ta odpowiedź zamknęła serię `need` dobrych pod rząd w trybie nauki (R-39); może być null. */
    public record AnswerEvent(String id, String setId, String itemKey, boolean correct, String at, Boolean learned) {}

    public record SessionDto(String id, List<String> setIds, String mode, int questions, int correct, String startedAt, String endedAt) {}

    public record ItemProgress(String setId, String itemKey, int level, int ok, int bad, String lastAt, boolean learned) {}

    private final JdbcTemplate jdbc;

    public ProgressService(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    /** Zwraca liczbę nowych (wcześniej nieznanych) zdarzeń. */
    @Transactional
    public int record(long studentId, List<AnswerEvent> events) {
        int added = 0;
        for (AnswerEvent e : events) {
            String at = e.at() == null || e.at().isBlank() ? Instant.now().toString() : e.at();
            int inserted = jdbc.update(
                "INSERT INTO answer_event(id, student_id, set_id, item_key, correct, at) VALUES (?, ?, ?, ?, ?, ?) ON CONFLICT(id) DO NOTHING",
                e.id(), studentId, e.setId(), e.itemKey(), e.correct() ? 1 : 0, at);
            if (inserted == 0) continue;
            added++;
            jdbc.update(
                "INSERT INTO progress(student_id, set_id, item_key, level, ok, bad, last_at) VALUES (?, ?, ?, ?, ?, ?, ?) "
                    + "ON CONFLICT(student_id, set_id, item_key) DO UPDATE SET "
                    + "level = MAX(0, MIN(" + MAX_LEVEL + ", progress.level + (CASE WHEN excluded.ok = 1 THEN 1 ELSE -2 END))), "
                    + "ok = progress.ok + excluded.ok, bad = progress.bad + excluded.bad, "
                    + "last_at = MAX(COALESCE(progress.last_at, ''), excluded.last_at)",
                studentId, e.setId(), e.itemKey(), e.correct() ? 1 : 0, e.correct() ? 1 : 0, e.correct() ? 0 : 1, at);
            if (e.correct() && Boolean.TRUE.equals(e.learned())) {
                jdbc.update("INSERT INTO learned(student_id, set_id, item_key, at) VALUES (?, ?, ?, ?) ON CONFLICT DO NOTHING",
                    studentId, e.setId(), e.itemKey(), at);
            }
        }
        return added;
    }

    public boolean recordSession(long studentId, SessionDto s, String setIdsJson) {
        return jdbc.update(
            "INSERT INTO session(id, student_id, set_ids, mode, questions, correct, started_at, ended_at) VALUES (?, ?, ?, ?, ?, ?, ?, ?) "
                + "ON CONFLICT(id) DO NOTHING",
            s.id(), studentId, setIdsJson, s.mode(), s.questions(), s.correct(), s.startedAt(), s.endedAt()) > 0;
    }

    public List<ItemProgress> progress(long studentId, String setId) {
        return jdbc.query(
            "SELECT p.set_id, p.item_key, p.level, p.ok, p.bad, p.last_at, l.at IS NOT NULL FROM progress p "
                + "LEFT JOIN learned l ON l.student_id = p.student_id AND l.set_id = p.set_id AND l.item_key = p.item_key "
                + "WHERE p.student_id = ? AND (? IS NULL OR p.set_id = ?) ORDER BY p.set_id, p.item_key",
            (rs, n) -> new ItemProgress(rs.getString(1), rs.getString(2), rs.getInt(3), rs.getInt(4), rs.getInt(5), rs.getString(6), rs.getBoolean(7)),
            studentId, setId, setId);
    }
}
