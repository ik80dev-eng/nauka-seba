package pl.nauka.resume;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Przerwana runda nauki i przerwany test na serwerze (R-66), żeby dało się je dokończyć na innym urządzeniu.
 * Zasady:
 * - runda nauki: ważna 14 dni (jak w R-53);
 * - test: ważny tylko w dniu, w którym był przerwany (strefa nauka.timezone), i przepada,
 *   gdy uczeń w międzyczasie ćwiczy ten cel w trybie nauki (zapis rundy kasuje test).
 */
@Service
public class ResumeService {

    public static final String RUNDA = "runda", TEST = "test";
    static final Duration RUNDA_MAX_AGE = Duration.ofDays(14);
    static final int MAX_BYTES = 64 * 1024;

    private final JdbcTemplate jdbc;
    private final ObjectMapper mapper;
    private final ZoneId zone;
    private final Clock clock;

    public ResumeService(JdbcTemplate jdbc, ObjectMapper mapper, @Value("${nauka.timezone:Europe/Warsaw}") String zone) {
        this.jdbc = jdbc;
        this.mapper = mapper;
        this.zone = ZoneId.of(zone);
        this.clock = Clock.systemUTC();
    }

    /** Ważne zapisy ucznia dla celu: {"runda": …|null, "test": …|null}. Nieważne usuwa. */
    @Transactional
    public Map<String, JsonNode> get(long student, long goal) {
        Map<String, JsonNode> out = new LinkedHashMap<>();
        out.put(RUNDA, null);
        out.put(TEST, null);
        List<Object[]> rows = jdbc.query("SELECT kind, data, updated_at FROM resume_state WHERE student_id = ? AND goal_id = ?",
            (rs, i) -> new Object[]{rs.getString(1), rs.getString(2), rs.getString(3)}, student, goal);
        Instant now = clock.instant();
        for (Object[] r : rows) {
            String kind = (String) r[0];
            Instant at = Instant.parse((String) r[2]);
            boolean valid = RUNDA.equals(kind)
                ? Duration.between(at, now).compareTo(RUNDA_MAX_AGE) < 0
                : LocalDate.ofInstant(at, zone).equals(LocalDate.ofInstant(now, zone));
            if (!valid) { delete(student, goal, kind); continue; }
            try {
                out.put(kind, mapper.readTree((String) r[1]));
            } catch (JsonProcessingException e) {
                delete(student, goal, kind);
            }
        }
        return out;
    }

    /** Zapis (data == null albo JSON null → usunięcie). Zapis rundy nauki kasuje przerwany test tego celu. */
    @Transactional
    public void put(long student, long goal, String kind, JsonNode data) throws JsonProcessingException {
        if (data == null || data.isNull()) { delete(student, goal, kind); return; }
        String json = mapper.writeValueAsString(data);
        if (json.length() > MAX_BYTES) throw new IllegalArgumentException("Za duży zapis (max " + MAX_BYTES / 1024 + " KB)");
        jdbc.update("INSERT INTO resume_state (student_id, goal_id, kind, data, updated_at) VALUES (?, ?, ?, ?, ?) "
                + "ON CONFLICT(student_id, goal_id, kind) DO UPDATE SET data = excluded.data, updated_at = excluded.updated_at",
            student, goal, kind, json, clock.instant().toString());
        if (RUNDA.equals(kind)) delete(student, goal, TEST);
    }

    public void delete(long student, long goal, String kind) {
        jdbc.update("DELETE FROM resume_state WHERE student_id = ? AND goal_id = ? AND kind = ?", student, goal, kind);
    }

}
