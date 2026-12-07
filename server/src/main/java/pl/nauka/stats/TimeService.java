package pl.nauka.stats;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import pl.nauka.goal.GoalService;

import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Czas nauki i ostatnie podejścia (R-67), liczone z godzin odpowiedzi (answer_event) — działa też dla rund przerwanych
 * i dla starszych aplikacji, które nie wysyłają sesji.
 *
 * Każda odpowiedź „kosztuje” czas od poprzedniej odpowiedzi, ale najwyżej {@link #GAP}: dłuższa przerwa (aplikacja
 * zostawiona otwarta, obiad) kończy podejście i nie liczy się do czasu. Pierwsza odpowiedź podejścia liczy się jako
 * {@link #FIRST} — tyle mniej więcej trwa przeczytanie pytania i odpowiedź (oraz „Poznaj” przed nią).
 */
@Service
public class TimeService {

    static final Duration GAP = Duration.ofMinutes(5);
    static final Duration FIRST = Duration.ofSeconds(20);
    static final ZoneId ZONE = StatsService.ZONE;
    static final int DAYS = 30, RECENT = 8;

    public record Ref(String id, String name) {}
    /** Podejście: ciąg odpowiedzi bez przerwy dłuższej niż 5 minut. finished — skończona runda albo test; live — trwa teraz. */
    public record Sitting(String start, String end, int seconds, int answers, int wrong, List<Ref> sets, List<Ref> goals,
                          boolean finished, String mode, boolean live) {}
    public record DayTime(String date, int seconds) {}
    public record Time(int todaySeconds, int weekSeconds, int monthSeconds, List<DayTime> days, List<Sitting> recent,
                       Map<Long, Integer> goalSeconds, Map<String, Integer> setSeconds) {}

    private record Ev(Instant at, String setId, boolean ok) {}

    private final JdbcTemplate jdbc;
    private final GoalService goals;
    private final ObjectMapper json;

    public TimeService(JdbcTemplate jdbc, GoalService goals, ObjectMapper json) {
        this.jdbc = jdbc;
        this.goals = goals;
        this.json = json;
    }

    public Time time(long studentId) {
        return time(studentId, Instant.now());
    }

    Time time(long studentId, Instant now) {
        List<Ev> evs = new ArrayList<>();
        jdbc.query("SELECT at, set_id, correct FROM answer_event WHERE student_id = ? ORDER BY at", rs -> {
            try {
                evs.add(new Ev(Instant.parse(rs.getString(1)), rs.getString(2), rs.getInt(3) == 1));
            } catch (RuntimeException ignored) { /* zła data z aplikacji — pomijamy */ }
        }, studentId);
        evs.sort((a, b) -> a.at().compareTo(b.at()));

        Map<String, String> setNames = new HashMap<>();
        jdbc.query("SELECT id, name FROM item_set", rs -> { setNames.put(rs.getString(1), rs.getString(2)); });
        setNames.putIfAbsent("tab", "Tabliczka mnożenia");
        List<GoalService.Goal> gl = goals.list(studentId, null);

        LocalDate today = LocalDate.now(ZONE);
        Map<LocalDate, Integer> perDay = new LinkedHashMap<>();
        for (LocalDate d = today.minusDays(DAYS - 1); !d.isAfter(today); d = d.plusDays(1)) perDay.put(d, 0);
        Map<Long, Integer> perGoal = new LinkedHashMap<>();
        Map<String, Integer> perSet = new HashMap<>();
        for (GoalService.Goal g : gl) perGoal.put(g.id(), 0);

        // podział na podejścia i czas każdej odpowiedzi
        List<List<Ev>> sittings = new ArrayList<>();
        List<int[]> secs = new ArrayList<>();   // czas odpowiedzi w podejściu, równolegle do sittings
        Instant prev = null;
        for (Ev e : evs) {
            int s;
            if (prev == null || Duration.between(prev, e.at()).compareTo(GAP) > 0) {
                sittings.add(new ArrayList<>());
                secs.add(new int[]{0});
                s = (int) FIRST.toSeconds();
            } else {
                s = (int) Duration.between(prev, e.at()).toSeconds();
            }
            prev = e.at();
            sittings.get(sittings.size() - 1).add(e);
            secs.get(secs.size() - 1)[0] += s;
            LocalDate d = e.at().atZone(ZONE).toLocalDate();
            perDay.computeIfPresent(d, (k, v) -> v + s);
            perSet.merge(e.setId(), s, Integer::sum);
            for (GoalService.Goal g : gl) {
                if (g.setIds().contains(e.setId()) && notBefore(e.at(), g.createdAt())) {
                    perGoal.merge(g.id(), s, Integer::sum);
                }
            }
        }

        // ostatnie podejścia, od najnowszego
        List<Map<String, Object>> sessions = jdbc.queryForList(
            "SELECT set_ids, mode, ended_at FROM session WHERE student_id = ? ORDER BY ended_at DESC LIMIT 200", studentId);
        List<Sitting> recent = new ArrayList<>();
        for (int i = sittings.size() - 1; i >= 0 && recent.size() < RECENT; i--) {
            List<Ev> st = sittings.get(i);
            Instant a = st.get(0).at(), b = st.get(st.size() - 1).at();
            Set<String> sets = new LinkedHashSet<>();
            st.forEach(e -> sets.add(e.setId()));
            int wrong = (int) st.stream().filter(e -> !e.ok()).count();
            // skończona runda / test: sesja zapisana w czasie podejścia (do 2 minut po ostatniej odpowiedzi), o tych zestawach
            String mode = null;
            for (Map<String, Object> s : sessions) {
                Instant end = parse(String.valueOf(s.get("ended_at")));
                if (end == null || end.isBefore(a) || end.isAfter(b.plus(Duration.ofMinutes(2)))) continue;
                List<String> ids = list(String.valueOf(s.get("set_ids")));
                if (ids.stream().anyMatch(sets::contains)) { mode = String.valueOf(s.get("mode")); break; }
            }
            List<Ref> goalRefs = gl.stream()
                .filter(g -> g.setIds().stream().anyMatch(sets::contains) && notBefore(b, g.createdAt()))
                .sorted((x, y) -> Boolean.compare(!"aktywny".equals(x.status()), !"aktywny".equals(y.status())))
                .limit(2).map(g -> new Ref(String.valueOf(g.id()), g.name())).toList();
            recent.add(new Sitting(a.toString(), b.toString(), secs.get(i)[0], st.size(), wrong,
                sets.stream().map(id -> new Ref(id, setNames.getOrDefault(id, id))).toList(), goalRefs,
                mode != null, mode, Duration.between(b, now).compareTo(GAP) <= 0));
        }

        int todayS = perDay.getOrDefault(today, 0);
        int week = perDay.entrySet().stream().filter(e -> !e.getKey().isBefore(today.minusDays(6))).mapToInt(Map.Entry::getValue).sum();
        int month = perDay.values().stream().mapToInt(Integer::intValue).sum();
        List<DayTime> days = perDay.entrySet().stream().map(e -> new DayTime(e.getKey().toString(), e.getValue())).toList();
        return new Time(todayS, week, month, days, recent, perGoal, perSet);
    }

    /** Odpowiedź liczy się do celu dopiero od jego utworzenia (wcześniej ten sam zestaw mógł być w innym celu). */
    private static boolean notBefore(Instant at, String created) {
        Instant c = created == null ? null : parse(created);
        return c == null || !at.isBefore(c);
    }

    private static Instant parse(String s) {
        try { return Instant.parse(s); } catch (RuntimeException e) { return null; }
    }

    private List<String> list(String s) {
        try { return json.readValue(s, new TypeReference<List<String>>() {}); } catch (Exception e) { return List.of(); }
    }
}
