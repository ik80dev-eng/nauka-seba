package pl.nauka.goal;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import pl.nauka.material.MaterialService;
import pl.nauka.progress.ProgressService;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

/**
 * Cele nauki i wskaźniki (R-37) oraz ekran startowy ucznia (R-38).
 * Wskaźniki nie są zapisywane — liczone na bieżąco z postępu, zdarzeń i sesji.
 */
@Service
public class GoalService {

    /** Progi wskaźników; null = wskaźnik nieużywany. */
    public record Targets(Integer masteredPct, Integer practicedPct, Integer testScore, Integer practiceDays, Integer maxErrorPct7d) {}

    /**
     * sayTries: wymóg wymowy (R-27). 0 = bez wymogu; N = uczeń musi powiedzieć zdanie tak, żeby zostało rozpoznane,
     * najwyżej N prób — potem może iść dalej (rozpoznawanie mowy bywa zawodne).
     */
    public record GoalInput(String areaId, String name, List<String> setIds, Integer poolSize, Integer need, Targets targets, String dueDate,
                            Integer sayTries, Long studentId, List<ItemRef> items, Boolean queue) {}

    /** Pytanie wskazane wprost (R-71): cel z wybranych albo najsłabszych pytań zamiast całych zestawów. */
    public record ItemRef(String setId, String key) {}

    /** items — null: całe zestawy; queuePos — miejsce w kolejce (status „zaplanowany”, R-70). */
    public record Goal(long id, long studentId, String areaId, String name, List<String> setIds, Integer poolSize, int need,
                       Targets targets, String dueDate, String status, String createdAt, int sayTries, List<ItemRef> items,
                       Integer queuePos) {}

    /**
     * Plan dzienny (R-72): ile nowych pytań dziennie, żeby zdążyć przed terminem, i obecne tempo.
     * daysLeft — dni do terminu łącznie z dzisiejszym (null bez terminu, ≤ 0 po terminie); perDay — ile nowych pytań dziennie
     * (dzień przed terminem zostaje na test, jeśli cel go wymaga); pace — poznane pytania na dzień od początku celu;
     * onTrack — czy w tym tempie zdąży (null, gdy jeszcze nic nie poznał).
     */
    public record DailyPlan(int remaining, Integer daysLeft, Integer perDay, int learnedToday, Double pace, Boolean onTrack) {}

    /** Jeden wskaźnik: wartość, próg, czy osiągnięty, ułamek drogi do progu (0–1). */
    public record Metric(String id, String label, Integer value, int target, String unit, boolean met, double fraction) {}

    /** learned = pytania z puli poznane w trybie nauki; testUnlocked = cała pula poznana (R-39). */
    public record GoalView(Goal goal, int poolSize, int progressPct, boolean achieved, List<Metric> metrics,
                           int learned, boolean testUnlocked, DailyPlan plan) {}

    public record HomeCard(String areaId, String areaName, String app, GoalView goal) {}

    private static final TypeReference<List<String>> STRINGS = new TypeReference<>() {};
    private static final TypeReference<List<ItemRef>> REFS = new TypeReference<>() {};
    static final java.time.ZoneId ZONE = java.time.ZoneId.of("Europe/Warsaw");

    private final JdbcTemplate jdbc;
    private final ObjectMapper mapper;
    private final MaterialService material;

    public GoalService(JdbcTemplate jdbc, ObjectMapper mapper, MaterialService material) {
        this.jdbc = jdbc;
        this.mapper = mapper;
        this.material = material;
    }

    /**
     * Nowy cel staje się aktywny, a poprzedni aktywny cel w tym obszarze zostaje zakończony (R-38: jeden bieżący cel na obszar).
     * Z queue = true trafia na koniec kolejki obszaru i zacznie się sam po bieżącym celu (R-70); bez bieżącego celu — od razu.
     */
    @Transactional
    public long create(long studentId, GoalInput in) {
        boolean queued = Boolean.TRUE.equals(in.queue()) && hasActive(studentId, in.areaId());
        if (!queued) endActive(studentId, in.areaId());
        Integer pos = null;
        if (queued) {
            Integer max = jdbc.queryForObject("SELECT MAX(queue_pos) FROM goal WHERE student_id = ? AND area_id = ? AND status = 'zaplanowany'",
                Integer.class, studentId, in.areaId());
            pos = max == null ? 1 : max + 1;
        }
        jdbc.update(
            "INSERT INTO goal(student_id, area_id, name, set_ids, pool_size, need, targets, due_date, status, created_at, say_tries, item_keys, queue_pos) "
                + "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)",
            studentId, in.areaId(), in.name(), write(in.setIds()), in.poolSize(), in.need() == null ? 3 : in.need(),
            write(in.targets() == null ? new Targets(80, null, null, null, null) : in.targets()), in.dueDate(),
            queued ? "zaplanowany" : "aktywny", Instant.now().toString(), in.sayTries() == null ? 0 : in.sayTries(),
            in.items() == null || in.items().isEmpty() ? null : write(in.items()), pos);
        return jdbc.queryForObject("SELECT last_insert_rowid()", Long.class);
    }

    /** Kopia celu dla innego ucznia (R-71): te same zestawy lub pytania, wskaźniki i termin; postęp liczy się osobno. */
    @Transactional
    public long copy(Goal g, long studentId, boolean queue) {
        return create(studentId, new GoalInput(g.areaId(), g.name(), g.setIds(), g.poolSize(), g.need(), g.targets(), g.dueDate(),
            g.sayTries(), studentId, g.items(), queue));
    }

    @Transactional
    public boolean setStatus(long id, String status) {
        Goal g = list(null, null).stream().filter(x -> x.id() == id).findFirst().orElse(null);
        if (g == null) return false;
        if ("aktywny".equals(status)) {
            endActive(g.studentId(), g.areaId());
            if ("zaplanowany".equals(g.status())) {
                jdbc.update("UPDATE goal SET created_at = ? WHERE id = ?", Instant.now().toString(), id);
            }
        }
        jdbc.update("UPDATE goal SET status = ?, queue_pos = CASE WHEN ? = 'zaplanowany' THEN queue_pos ELSE NULL END WHERE id = ?", status, status, id);
        if ("aktywny".equals(g.status()) && !"aktywny".equals(status)) startNext(g.studentId(), g.areaId());
        return true;
    }

    /** Zmiana kolejności w kolejce obszaru: dir = -1 wyżej, +1 niżej. */
    @Transactional
    public void move(long id, int dir) {
        Goal g = list(null, "zaplanowany").stream().filter(x -> x.id() == id).findFirst().orElse(null);
        if (g == null) return;
        List<Goal> q = queue(g.studentId(), g.areaId());
        int i = q.indexOf(g), j = i + Integer.signum(dir);
        if (i < 0 || j < 0 || j >= q.size()) return;
        java.util.Collections.swap(q, i, j);
        for (int k = 0; k < q.size(); k++) jdbc.update("UPDATE goal SET queue_pos = ? WHERE id = ?", k + 1, q.get(k).id());
    }

    private List<Goal> queue(long studentId, String areaId) {
        return new ArrayList<>(list(studentId, "zaplanowany").stream().filter(g -> g.areaId().equals(areaId))
            .sorted(java.util.Comparator.comparing((Goal g) -> g.queuePos() == null ? Integer.MAX_VALUE : g.queuePos()).thenComparing(Goal::id))
            .toList());
    }

    /** Pierwszy cel z kolejki obszaru staje się bieżący (czas celu liczy się od teraz). */
    private boolean startNext(long studentId, String areaId) {
        List<Goal> q = queue(studentId, areaId);
        if (q.isEmpty()) return false;
        jdbc.update("UPDATE goal SET status = 'aktywny', queue_pos = NULL, created_at = ? WHERE id = ?", Instant.now().toString(), q.get(0).id());
        return true;
    }

    /**
     * Kolejka celów (R-70): bieżący cel osiągnięty (wszystkie wskaźniki spełnione), a w kolejce czeka następny — bieżący
     * dostaje stan „osiągnięty”, następny startuje. Obszar bez bieżącego celu bierze pierwszy z kolejki.
     * Wołane przy ekranie startowym ucznia i liście celów w panelu.
     */
    @Transactional
    public void advance(long studentId) {
        List<Goal> planned = list(studentId, "zaplanowany");
        if (planned.isEmpty()) return;
        java.util.Set<String> areas = new java.util.LinkedHashSet<>();
        planned.forEach(g -> areas.add(g.areaId()));
        for (String area : areas) {
            List<Goal> active = list(studentId, "aktywny").stream().filter(g -> g.areaId().equals(area)).toList();
            if (active.isEmpty()) { startNext(studentId, area); continue; }
            Goal cur = active.get(0);
            if (view(cur).achieved()) {
                jdbc.update("UPDATE goal SET status = 'osiągnięty' WHERE id = ?", cur.id());
                startNext(studentId, area);
            }
        }
    }

    public boolean setSayTries(long id, int sayTries) {
        return jdbc.update("UPDATE goal SET say_tries = ? WHERE id = ?", sayTries, id) > 0;
    }

    private boolean hasActive(long studentId, String areaId) {
        Integer n = jdbc.queryForObject("SELECT COUNT(*) FROM goal WHERE student_id = ? AND area_id = ? AND status = 'aktywny'",
            Integer.class, studentId, areaId);
        return n != null && n > 0;
    }

    private void endActive(long studentId, String areaId) {
        jdbc.update("UPDATE goal SET status = 'zakończony' WHERE student_id = ? AND area_id = ? AND status = 'aktywny'", studentId, areaId);
    }

    public List<Goal> list(Long studentId, String status) {
        return jdbc.query(
            "SELECT id, student_id, area_id, name, set_ids, pool_size, need, targets, due_date, status, created_at, say_tries, item_keys, queue_pos FROM goal "
                + "WHERE (? IS NULL OR student_id = ?) AND (? IS NULL OR status = ?) ORDER BY id DESC",
            (rs, n) -> new Goal(rs.getLong(1), rs.getLong(2), rs.getString(3), rs.getString(4), read(rs.getString(5)),
                rs.getObject(6) == null ? null : Integer.valueOf(rs.getInt(6)), rs.getInt(7), readTargets(rs.getString(8)),
                rs.getString(9), rs.getString(10), rs.getString(11), rs.getInt(12), readRefs(rs.getString(13)),
                rs.getObject(14) == null ? null : Integer.valueOf(rs.getInt(14))),
            studentId, studentId, status, status);
    }

    public GoalView view(Goal g) {
        List<String> pool = pool(g);
        int size = pool.size();
        Map<String, int[]> prog = new HashMap<>();
        jdbc.query("SELECT set_id, item_key, level, ok FROM progress WHERE student_id = ?",
            rs -> { prog.put(rs.getString(1) + "\u0000" + rs.getString(2), new int[]{rs.getInt(3), rs.getInt(4)}); },
            g.studentId());
        Map<String, String> learnedAt = new HashMap<>();
        jdbc.query("SELECT set_id, item_key, at FROM learned WHERE student_id = ?",
            rs -> { learnedAt.put(rs.getString(1) + "\u0000" + rs.getString(2), rs.getString(3)); }, g.studentId());
        int mastered = 0, practiced = 0, learned = 0, learnedSince = 0, learnedToday = 0;
        String today = java.time.LocalDate.now(ZONE).toString();
        for (String k : pool) {
            String at = learnedAt.get(k);
            if (at != null) {
                learned++;
                Instant ai = parseInstant(at);
                if (ai != null && (g.createdAt() == null || at.compareTo(g.createdAt()) >= 0)) learnedSince++;
                if (ai != null && ai.atZone(ZONE).toLocalDate().toString().equals(today)) learnedToday++;
            }
            int[] p = prog.get(k);
            if (p == null) continue;
            if (p[0] >= ProgressService.MASTERED_LEVEL) mastered++;
            if (p[1] >= g.need()) practiced++;
        }
        Targets t = g.targets();
        List<Metric> metrics = new ArrayList<>();
        if (t.masteredPct() != null) {
            int v = pct(mastered, size);
            metrics.add(upTo("opanowane", "Opanowane pytania", v, t.masteredPct(), "%"));
        }
        if (t.practicedPct() != null) {
            int v = pct(practiced, size);
            metrics.add(upTo("przecwiczone", "Przećwiczone " + g.need() + " razy", v, t.practicedPct(), "%"));
        }
        if (t.testScore() != null) {
            Integer score = lastTestScore(g);
            metrics.add(score == null
                ? new Metric("test", "Wynik testu", null, t.testScore(), "%", false, 0)
                : upTo("test", "Wynik testu", score, t.testScore(), "%"));
        }
        if (t.practiceDays() != null) {
            int days = practiceDays(g);
            metrics.add(upTo("dni", "Dni ćwiczeń", days, t.practiceDays(), ""));
        }
        if (t.maxErrorPct7d() != null) {
            int[] e = errors7d(g);
            Integer v = e[1] == 0 ? null : pct(e[0], e[1]);
            boolean met = v != null && v <= t.maxErrorPct7d();
            double fr = v == null ? 0 : met ? 1 : Math.max(0, 1 - (v - t.maxErrorPct7d()) / 100.0);
            metrics.add(new Metric("bledy", "Błędy w ostatnim tygodniu", v, t.maxErrorPct7d(), "%", met, fr));
        }
        boolean achieved = !metrics.isEmpty() && metrics.stream().allMatch(Metric::met);
        int progressPct = metrics.isEmpty() ? 0
            : (int) Math.round(100 * metrics.stream().mapToDouble(Metric::fraction).average().orElse(0));
        return new GoalView(g, size, progressPct, achieved, metrics, learned, size > 0 && learned >= size,
            plan(g, size - learned, learnedSince, learnedToday));
    }

    /** Plan dzienny (R-72), patrz {@link DailyPlan}. */
    DailyPlan plan(Goal g, int remaining, int learnedSince, int learnedToday) {
        java.time.LocalDate today = java.time.LocalDate.now(ZONE);
        Instant created = g.createdAt() == null ? null : parseInstant(g.createdAt());
        Double pace = null;
        if (created != null && learnedSince > 0) {
            long days = ChronoUnit.DAYS.between(created.atZone(ZONE).toLocalDate(), today) + 1;
            pace = Math.round(10.0 * learnedSince / Math.max(1, days)) / 10.0;
        }
        Integer daysLeft = null, perDay = null;
        Boolean onTrack = null;
        if (g.dueDate() != null && !g.dueDate().isBlank()) {
            try {
                daysLeft = (int) ChronoUnit.DAYS.between(today, java.time.LocalDate.parse(g.dueDate())) + 1;
            } catch (RuntimeException ignored) { /* zła data */ }
        }
        if (daysLeft != null && daysLeft > 0) {
            int learnDays = g.targets().testScore() != null && daysLeft > 1 ? daysLeft - 1 : daysLeft;
            // dzisiejsze już poznane liczą się do dzisiejszej porcji
            perDay = remaining <= 0 ? 0 : (int) Math.ceil((remaining + learnedToday) / (double) learnDays);
            if (pace != null) onTrack = remaining <= 0 || pace * learnDays >= remaining;
        } else if (daysLeft != null) {
            onTrack = remaining <= 0;
        }
        return new DailyPlan(Math.max(0, remaining), daysLeft, perDay, learnedToday, pace, onTrack);
    }

    private static Instant parseInstant(String s) {
        try { return Instant.parse(s); } catch (RuntimeException e) { return null; }
    }

    /** R-38: tylko obszary z aktywnym celem; przy kilku celach w obszarze — najnowszy. */
    public List<HomeCard> home(long studentId) {
        advance(studentId);
        Map<String, Goal> byArea = new LinkedHashMap<>();
        for (Goal g : list(studentId, "aktywny")) byArea.putIfAbsent(g.areaId(), g);
        List<HomeCard> cards = new ArrayList<>();
        for (MaterialService.AreaInfo a : material.tree()) {
            Goal g = byArea.get(a.id());
            if (g == null) continue;
            String app = a.topics().stream()
                .filter(t -> t.sets().stream().anyMatch(s -> g.setIds().contains(s.id())))
                .map(MaterialService.TopicInfo::app).findFirst().orElse(null);
            cards.add(new HomeCard(a.id(), a.name(), app, view(g)));
        }
        return cards;
    }

    /** Pula pytań celu: wszystkie z zestawów albo stałe losowe N (ziarno = id celu). Klucz: set_id + \0 + item_key. */
    public List<String> pool(Goal g) {
        List<String> keys = new ArrayList<>();
        java.util.Set<String> chosen = null;
        if (g.items() != null && !g.items().isEmpty()) {
            chosen = new java.util.HashSet<>();
            for (ItemRef r : g.items()) chosen.add(r.setId() + "\u0000" + r.key());
        }
        for (String setId : g.setIds()) {
            for (MaterialService.ItemDto i : material.items(List.of(setId))) {
                String k = setId + "\u0000" + i.key();
                if (chosen == null || chosen.contains(k)) keys.add(k);
            }
        }
        if (g.poolSize() != null && g.poolSize() > 0 && g.poolSize() < keys.size()) {
            Collections.shuffle(keys, new Random(g.id()));
            keys = new ArrayList<>(keys.subList(0, g.poolSize()));
        }
        return keys;
    }

    private Integer lastTestScore(Goal g) {
        List<int[]> rows = jdbc.query(
            "SELECT questions, correct, set_ids FROM session WHERE student_id = ? AND mode = 'test' AND ended_at >= ? ORDER BY ended_at DESC",
            (rs, n) -> overlaps(read(rs.getString(3)), g.setIds()) ? new int[]{rs.getInt(1), rs.getInt(2)} : null,
            g.studentId(), g.createdAt());
        return rows.stream().filter(r -> r != null && r[0] > 0).findFirst().map(r -> pct(r[1], r[0])).orElse(null);
    }

    private int practiceDays(Goal g) {
        String in = placeholders(g.setIds().size());
        List<Object> args = new ArrayList<>(List.of(g.studentId(), g.createdAt()));
        args.addAll(g.setIds());
        Integer n = jdbc.queryForObject(
            "SELECT COUNT(DISTINCT substr(at, 1, 10)) FROM answer_event WHERE student_id = ? AND at >= ? AND set_id IN (" + in + ")",
            Integer.class, args.toArray());
        return n == null ? 0 : n;
    }

    private int[] errors7d(Goal g) {
        String in = placeholders(g.setIds().size());
        List<Object> args = new ArrayList<>(List.of(g.studentId(), Instant.now().minus(7, ChronoUnit.DAYS).toString()));
        args.addAll(g.setIds());
        return jdbc.queryForObject(
            "SELECT COALESCE(SUM(1 - correct), 0), COUNT(*) FROM answer_event WHERE student_id = ? AND at >= ? AND set_id IN (" + in + ")",
            (rs, n) -> new int[]{rs.getInt(1), rs.getInt(2)}, args.toArray());
    }

    private static Metric upTo(String id, String label, int value, int target, String unit) {
        boolean met = value >= target;
        double fraction = target <= 0 ? 1 : Math.min(1.0, value / (double) target);
        return new Metric(id, label, value, target, unit, met, fraction);
    }

    private static int pct(int part, int whole) {
        return whole == 0 ? 0 : (int) Math.round(100.0 * part / whole);
    }

    private static boolean overlaps(List<String> a, List<String> b) {
        return a.stream().anyMatch(b::contains);
    }

    private static String placeholders(int n) {
        return n == 0 ? "NULL" : String.join(",", Collections.nCopies(n, "?"));
    }

    private List<String> read(String json) {
        try {
            return json == null ? List.of() : mapper.readValue(json, STRINGS);
        } catch (JsonProcessingException e) {
            return List.of();
        }
    }

    private List<ItemRef> readRefs(String json) {
        try {
            return json == null ? null : mapper.readValue(json, REFS);
        } catch (JsonProcessingException e) {
            return null;
        }
    }

    private Targets readTargets(String json) {
        try {
            return mapper.readValue(json, Targets.class);
        } catch (JsonProcessingException e) {
            return new Targets(80, null, null, null, null);
        }
    }

    private String write(Object v) {
        try {
            return mapper.writeValueAsString(v);
        } catch (JsonProcessingException e) {
            throw new IllegalStateException(e);
        }
    }
}
