package pl.nauka.stats;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import pl.nauka.progress.ProgressService;
import pl.nauka.review.ReviewService;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Statystyki ucznia dla całego materiału (R-50): opanowanie każdego zestawu, tematu i obszaru,
 * aktywność dzień po dniu, testy i pytania do powtórki. Liczone z danych, które aplikacje już zapisują
 * (progress, learned, answer_event, session) — nic nowego nie trzeba rejestrować po stronie ucznia.
 */
@Service
public class StatsService {

    static final ZoneId ZONE = ZoneId.of("Europe/Warsaw");
    /** Zestaw opanowany: ≥ 80% pytań na poziomie ≥ 3 i najwyżej 20% błędów w ostatnim tygodniu. */
    static final int MASTERED_PCT = 80, MAX_ERR_PCT_7D = 20;
    /** Opanowany, ale nie ćwiczony od tylu dni — warto odświeżyć. */
    static final int REFRESH_DAYS = 21;
    static final int ACTIVITY_DAYS = 30;

    public record Counts(int items, int mastered, int practiced, int learned, int ok, int bad, int answers7, int errors7, String lastAt) {
        Counts plus(Counts o) {
            return new Counts(items + o.items, mastered + o.mastered, practiced + o.practiced, learned + o.learned, ok + o.ok, bad + o.bad,
                answers7 + o.answers7, errors7 + o.errors7, max(lastAt, o.lastAt));
        }
        static final Counts ZERO = new Counts(0, 0, 0, 0, 0, 0, 0, 0, null);
    }

    /** status: opanowany | do-powtorki | odswiezyc | nierozpoczety */
    public record Node(String id, String name, String status, int masteredPct, int inProgressPct, Integer accuracyPct, Integer errorPct7d,
                       Integer daysSince, Counts counts, List<Node> children) {}

    public record Day(String date, int correct, int wrong) {}

    public record WeakItem(String setId, String setName, String question, String answer, int level, int ok, int bad, String lastAt, String key) {}

    public record TestResult(List<String> setIds, List<String> setNames, int questions, int correct, int pct, String endedAt) {}

    public record Summary(int items, int mastered, int practiced, int masteredPct, int answers7, Integer accuracy7, int activeDays30,
                          String lastAt, Map<String, Integer> setsByStatus, int streak, int bestStreak, boolean streakToday) {}

    public record Stats(long studentId, String studentName, Summary summary, List<Node> areas, List<Day> activity,
                        List<WeakItem> weak, List<TestResult> tests) {}

    private final JdbcTemplate jdbc;
    private final ObjectMapper json;
    private final ReviewService review;

    public StatsService(JdbcTemplate jdbc, ObjectMapper json, ReviewService review) {
        this.jdbc = jdbc;
        this.json = json;
        this.review = review;
    }

    public Stats stats(long studentId) {
        Instant now = Instant.now();
        String since7 = now.minus(7, ChronoUnit.DAYS).toString();
        String name = jdbc.queryForList("SELECT name FROM student WHERE id = ?", String.class, studentId).stream().findFirst().orElse("Uczeń");

        // ostatni tydzień per zestaw
        Map<String, int[]> week = new HashMap<>();
        jdbc.query("SELECT set_id, COUNT(*), SUM(CASE WHEN correct = 0 THEN 1 ELSE 0 END) FROM answer_event WHERE student_id = ? AND at >= ? GROUP BY set_id",
            rs -> { week.put(rs.getString(1), new int[]{rs.getInt(2), rs.getInt(3)}); }, studentId, since7);

        // zestawy: tylko pytania, które są teraz w materiale
        Map<String, Counts> perSet = new HashMap<>();
        jdbc.query("SELECT s.id, COUNT(i.item_key), "
                + "SUM(CASE WHEN p.level >= " + ProgressService.MASTERED_LEVEL + " THEN 1 ELSE 0 END), "
                + "SUM(CASE WHEN p.item_key IS NOT NULL THEN 1 ELSE 0 END), SUM(CASE WHEN l.item_key IS NOT NULL THEN 1 ELSE 0 END), "
                + "SUM(COALESCE(p.ok, 0)), SUM(COALESCE(p.bad, 0)), MAX(p.last_at) "
                + "FROM item_set s JOIN item i ON i.set_id = s.id "
                + "LEFT JOIN progress p ON p.student_id = ? AND p.set_id = i.set_id AND p.item_key = i.item_key "
                + "LEFT JOIN learned l ON l.student_id = ? AND l.set_id = i.set_id AND l.item_key = i.item_key "
                + "GROUP BY s.id",
            rs -> {
                int[] w = week.getOrDefault(rs.getString(1), new int[2]);
                perSet.put(rs.getString(1), new Counts(rs.getInt(2), rs.getInt(3), rs.getInt(4), rs.getInt(5), rs.getInt(6), rs.getInt(7),
                    w[0], w[1], rs.getString(8)));
            }, studentId, studentId);

        // drzewo obszar → temat → zestaw
        Map<String, String> setNames = new HashMap<>();
        Map<String, Map<String, List<Node>>> tree = new LinkedHashMap<>();
        Map<String, String> areaNames = new HashMap<>(), topicNames = new HashMap<>();
        jdbc.query("SELECT a.id, a.name, t.id, t.name, s.id, s.name FROM area a JOIN topic t ON t.area_id = a.id JOIN item_set s ON s.topic_id = t.id "
                + "ORDER BY a.sort, a.id, t.sort, t.id, s.sort, s.id",
            rs -> {
                Counts c = perSet.get(rs.getString(5));
                setNames.put(rs.getString(5), rs.getString(6));
                if (c == null || c.items() == 0) return;
                areaNames.put(rs.getString(1), rs.getString(2));
                topicNames.put(rs.getString(3), rs.getString(4));
                tree.computeIfAbsent(rs.getString(1), k -> new LinkedHashMap<>()).computeIfAbsent(rs.getString(3), k -> new ArrayList<>())
                    .add(node(rs.getString(5), rs.getString(6), c, List.of(), now));
            });
        List<Node> areas = new ArrayList<>();
        Map<String, Integer> byStatus = new LinkedHashMap<>();
        for (String st : List.of("opanowany", "odswiezyc", "do-powtorki", "nierozpoczety")) byStatus.put(st, 0);
        Counts all = Counts.ZERO;
        for (var a : tree.entrySet()) {
            List<Node> topics = new ArrayList<>();
            Counts ac = Counts.ZERO;
            for (var t : a.getValue().entrySet()) {
                Counts tc = Counts.ZERO;
                for (Node s : t.getValue()) { tc = tc.plus(s.counts()); byStatus.merge(s.status(), 1, Integer::sum); }
                topics.add(node(t.getKey(), topicNames.get(t.getKey()), tc, t.getValue(), now));
                ac = ac.plus(tc);
            }
            areas.add(node(a.getKey(), areaNames.get(a.getKey()), ac, topics, now));
            all = all.plus(ac);
        }

        // aktywność: ostatnie 30 dni (czas polski)
        LocalDate today = LocalDate.now(ZONE);
        LocalDate first = today.minusDays(ACTIVITY_DAYS - 1);
        Map<LocalDate, int[]> days = new LinkedHashMap<>();
        for (LocalDate d = first; !d.isAfter(today); d = d.plusDays(1)) days.put(d, new int[2]);
        jdbc.query("SELECT at, correct FROM answer_event WHERE student_id = ? AND at >= ?",
            rs -> {
                try {
                    LocalDate d = Instant.parse(rs.getString(1)).atZone(ZONE).toLocalDate();
                    int[] v = days.get(d);
                    if (v != null) v[rs.getInt(2) == 1 ? 0 : 1]++;
                } catch (RuntimeException ignored) { /* zły format daty z aplikacji — pomijamy */ }
            }, studentId, first.minusDays(1).atStartOfDay(ZONE).toInstant().toString());
        List<Day> activity = days.entrySet().stream().map(e -> new Day(e.getKey().toString(), e.getValue()[0], e.getValue()[1])).toList();
        int activeDays = (int) activity.stream().filter(d -> d.correct() + d.wrong() > 0).count();

        // pytania do powtórki: niski poziom i były błędy
        List<WeakItem> weak = jdbc.query("SELECT p.set_id, i.question, i.answers, p.level, p.ok, p.bad, p.last_at, p.item_key FROM progress p "
                + "JOIN item i ON i.set_id = p.set_id AND i.item_key = p.item_key "
                + "WHERE p.student_id = ? AND p.level < " + ProgressService.MASTERED_LEVEL + " AND p.bad > 0 "
                + "ORDER BY p.level, p.bad DESC, p.last_at DESC LIMIT 40",
            (rs, n) -> new WeakItem(rs.getString(1), setNames.getOrDefault(rs.getString(1), rs.getString(1)), rs.getString(2),
                first(rs.getString(3)), rs.getInt(4), rs.getInt(5), rs.getInt(6), rs.getString(7), rs.getString(8)), studentId);

        List<TestResult> tests = jdbc.query("SELECT set_ids, questions, correct, ended_at FROM session WHERE student_id = ? AND mode = 'test' "
                + "ORDER BY ended_at DESC LIMIT 15",
            (rs, n) -> {
                List<String> ids = list(rs.getString(1));
                int q = rs.getInt(2), c = rs.getInt(3);
                return new TestResult(ids, ids.stream().map(id -> setNames.getOrDefault(id, id)).toList(), q, c, q == 0 ? 0 : Math.round(100f * c / q), rs.getString(4));
            }, studentId);

        ReviewService.Streak streak = review.streak(studentId);
        Summary summary = new Summary(all.items(), all.mastered(), all.practiced(), pct(all.mastered(), all.items()), all.answers7(),
            all.answers7() == 0 ? null : pct(all.answers7() - all.errors7(), all.answers7()), activeDays, all.lastAt(), byStatus,
            streak.current(), streak.best(), streak.today());
        return new Stats(studentId, name, summary, areas, activity, weak, tests);
    }

    static Node node(String id, String name, Counts c, List<Node> children, Instant now) {
        int masteredPct = pct(c.mastered(), c.items());
        Integer err7 = c.answers7() == 0 ? null : pct(c.errors7(), c.answers7());
        Integer acc = c.ok() + c.bad() == 0 ? null : pct(c.ok(), c.ok() + c.bad());
        Integer days = null;
        if (c.lastAt() != null) {
            try { days = (int) ChronoUnit.DAYS.between(Instant.parse(c.lastAt()), now); } catch (RuntimeException ignored) { }
        }
        String status;
        if (c.practiced() == 0) status = "nierozpoczety";
        else if (masteredPct >= MASTERED_PCT && (err7 == null || err7 <= MAX_ERR_PCT_7D))
            status = days != null && days >= REFRESH_DAYS ? "odswiezyc" : "opanowany";
        else status = "do-powtorki";
        return new Node(id, name, status, masteredPct, pct(c.practiced() - c.mastered(), c.items()), acc, err7, days, c, children);
    }

    static int pct(int part, int whole) {
        return whole == 0 ? 0 : Math.round(100f * part / whole);
    }

    static String max(String a, String b) {
        return a == null ? b : b == null ? a : (a.compareTo(b) >= 0 ? a : b);
    }

    private String first(String answersJson) {
        List<String> l = list(answersJson);
        return l.isEmpty() ? "" : l.get(0);
    }

    private List<String> list(String jsonArray) {
        try { return json.readValue(jsonArray, new TypeReference<List<String>>() {}); } catch (Exception e) { return List.of(); }
    }
}
