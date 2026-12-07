package pl.nauka.review;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import pl.nauka.goal.GoalController;
import pl.nauka.goal.GoalService;
import pl.nauka.material.MaterialService;

import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;

/**
 * R-58: codzienna powtórka w odstępach i R-59: seria dni nauki.
 *
 * Pytanie wraca do powtórki po przerwie zależnej od poziomu (0–5): im lepiej opanowane, tym rzadziej.
 * Do powtórki trafiają tylko pytania już ćwiczone, z puli aktywnych celów ucznia, z zestawów tekstowych
 * (zestawy generowane — reguły podzielności, reguły gry he/she/it — ćwiczy się w ich własnych aplikacjach).
 */
@Service
public class ReviewService {

    /** Przerwa w dniach dla poziomu 0..5. */
    static final int[] INTERVAL_DAYS = {1, 1, 3, 7, 14, 30};
    public static final int LIMIT = 10;
    static final ZoneId ZONE = ZoneId.of("Europe/Warsaw");

    public record Review(int due, List<GoalController.PoolItem> items) {}
    public record Streak(int current, int best, boolean today, int days30) {}

    private final JdbcTemplate jdbc;
    private final GoalService goals;
    private final MaterialService material;

    public ReviewService(JdbcTemplate jdbc, GoalService goals, MaterialService material) {
        this.jdbc = jdbc;
        this.goals = goals;
        this.material = material;
    }

    private record Prog(int level, Instant last) {}

    public Review due(long studentId, Instant now) {
        // pula aktywnych celów, tylko zestawy tekstowe
        Set<String> textSets = new HashSet<>(jdbc.queryForList("SELECT id FROM item_set WHERE source_text IS NOT NULL", String.class));
        Set<String> pool = new LinkedHashSet<>();
        Set<String> sets = new LinkedHashSet<>();
        for (GoalService.Goal g : goals.list(studentId, "aktywny")) {
            for (String k : goals.pool(g)) {
                String setId = k.substring(0, k.indexOf('\u0000'));
                if (textSets.contains(setId)) { pool.add(k); sets.add(setId); }
            }
        }
        if (pool.isEmpty()) return new Review(0, List.of());
        Map<String, Prog> prog = new HashMap<>();
        jdbc.query("SELECT set_id, item_key, level, last_at FROM progress WHERE student_id = ? AND last_at IS NOT NULL",
            rs -> {
                String k = rs.getString(1) + "\u0000" + rs.getString(2);
                if (pool.contains(k)) {
                    try {
                        prog.put(k, new Prog(rs.getInt(3), Instant.parse(rs.getString(4))));
                    } catch (RuntimeException ignored) {
                        // zepsuta data — pomijamy pytanie
                    }
                }
            }, studentId);
        // ile dni po terminie (≥ 0 = do powtórki); najpierw najbardziej zaległe, przy remisie słabsze
        record Due(String key, double overdue, int level) {}
        List<Due> due = new ArrayList<>();
        for (Map.Entry<String, Prog> e : prog.entrySet()) {
            Prog p = e.getValue();
            int lvl = Math.max(0, Math.min(INTERVAL_DAYS.length - 1, p.level()));
            double days = Duration.between(p.last(), now).toMinutes() / 1440.0;
            // „dzień” liczymy z zapasem 2 godzin, żeby wczorajsze wieczorne pytanie wróciło jutro po południu, a nie dopiero wieczorem
            double overdue = days - INTERVAL_DAYS[lvl] + 2 / 24.0;
            if (overdue >= 0) due.add(new Due(e.getKey(), overdue, lvl));
        }
        due.sort(Comparator.comparingDouble(Due::overdue).reversed().thenComparingInt(Due::level));
        Set<String> chosen = new LinkedHashSet<>();
        for (Due d : due.subList(0, Math.min(LIMIT, due.size()))) chosen.add(d.key());
        List<GoalController.PoolItem> items = new ArrayList<>();
        for (String setId : sets) {
            for (MaterialService.ItemDto i : material.items(List.of(setId))) {
                if (chosen.contains(setId + "\u0000" + i.key())) {
                    items.add(new GoalController.PoolItem(setId, i.key(), i.question(), i.answers(), i.wrong(), i.hint(), i.reversed()));
                }
            }
        }
        return new Review(due.size(), items);
    }

    /** Seria: dni z rzędu z co najmniej jedną odpowiedzią, kończąca się dziś albo wczoraj (dziś można jeszcze ćwiczyć). */
    public Streak streak(long studentId, LocalDate today) {
        TreeSet<LocalDate> days = new TreeSet<>();
        // godziny UTC wystarczą, żeby przeliczyć na dni czasu polskiego (najwyżej 24 wiersze na dzień)
        jdbc.query("SELECT DISTINCT substr(at, 1, 13) FROM answer_event WHERE student_id = ?", rs -> {
            try {
                days.add(Instant.parse(rs.getString(1) + ":00:00Z").atZone(ZONE).toLocalDate());
            } catch (RuntimeException ignored) {
                // pomijamy zepsute daty
            }
        }, studentId);
        int best = 0, run = 0;
        LocalDate prev = null;
        for (LocalDate d : days) {
            run = prev != null && d.equals(prev.plusDays(1)) ? run + 1 : 1;
            best = Math.max(best, run);
            prev = d;
        }
        boolean doneToday = days.contains(today);
        int current = 0;
        LocalDate d = doneToday ? today : today.minusDays(1);
        while (days.contains(d)) { current++; d = d.minusDays(1); }
        int days30 = (int) days.stream().filter(x -> !x.isBefore(today.minusDays(29)) && !x.isAfter(today)).count();
        return new Streak(current, best, doneToday, days30);
    }

    public Streak streak(long studentId) {
        return streak(studentId, LocalDate.now(ZONE));
    }
}
