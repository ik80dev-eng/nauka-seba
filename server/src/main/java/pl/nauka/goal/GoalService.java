package pl.nauka.goal;

import com.fasterxml.jackson.annotation.JsonIgnore;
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
     * masteredLevel: od którego poziomu (1–5) pytanie liczy się jako opanowane we wskaźniku celu (R-54, domyślnie 3).
     * learnFirst: test dopiero po poznaniu całej puli w trybie nauki (R-39); false = test od razu (R-54, domyślnie true).
     * minDifficulty/maxDifficulty (R-70): zamiast zestawów — pytania z tematów topicIds (puste = wszystkie) o trudności od–do.
     */
    public record GoalInput(String areaId, String name, List<String> setIds, Integer poolSize, Integer need, Targets targets, String dueDate,
                            Integer sayTries, Long studentId, Integer masteredLevel, Boolean learnFirst, Options options,
                            List<String> topicIds, Integer minDifficulty, Integer maxDifficulty) {}

    /** Wybór pytań wg trudności (R-70): tematy (null = wszystkie) i przedział; pula ustalona przy tworzeniu celu. */
    public record Selection(List<String> topicIds, int minDifficulty, int maxDifficulty) {}

    /**
     * Ustawienia ćwiczenia w celu (R-55, R-56); null = wartość domyślna (dotychczasowe zachowanie).
     * learnOrder: kolejno / mieszane (nowe po kolei, w rundzie losowo) / losowo; roundSize: pytań w rundzie nauki;
     * testOrder: losowo / kolejno; testLen: pytań w teście (≥ liczby pytań celu = wszystkie);
     * answerLearn: mieszane (wybór, od typeFromLevel gwiazdek wpisywanie) / wybor / wpisywanie; answerTest: mieszane / wybor / wpisywanie;
     * porównanie wpisanej odpowiedzi: ignoreCase, ignorePunct (znaki na końcu), acceptNoPolish (bez polskich liter), allowTypo (jedna literówka);
     * sounds: efekty dźwiękowe przy dobrej i złej odpowiedzi (R-69, domyślnie włączone).
     */
    public record Options(String learnOrder, Integer roundSize, String testOrder, Integer testLen, String answerLearn, Integer typeFromLevel,
                          String answerTest, Boolean ignoreCase, Boolean ignorePunct, Boolean acceptNoPolish, Boolean allowTypo,
                          Boolean sounds) {
        public static final Options DEFAULT = new Options("mieszane", 8, "losowo", 10, "mieszane", 2, "mieszane", true, true, true, false, true);

        Options withDefaults() {
            Options d = DEFAULT;
            return new Options(or(learnOrder, d.learnOrder), or(roundSize, d.roundSize), or(testOrder, d.testOrder), or(testLen, d.testLen),
                or(answerLearn, d.answerLearn), or(typeFromLevel, d.typeFromLevel), or(answerTest, d.answerTest), or(ignoreCase, d.ignoreCase),
                or(ignorePunct, d.ignorePunct), or(acceptNoPolish, d.acceptNoPolish), or(allowTypo, d.allowTypo),
                or(sounds, d.sounds));
        }

        private static <T> T or(T v, T d) {
            return v == null ? d : v;
        }
    }

    public record Goal(long id, long studentId, String areaId, String name, List<String> setIds, Integer poolSize, int need,
                       Targets targets, String dueDate, String status, String createdAt, int sayTries,
                       int masteredLevel, boolean learnFirst, Options options, Selection selection,
                       @JsonIgnore List<String> poolKeys) {}

    public static final int DEFAULT_MASTERED_LEVEL = ProgressService.MASTERED_LEVEL;

    /** Jeden wskaźnik: wartość, próg, czy osiągnięty, ułamek drogi do progu (0–1). */
    public record Metric(String id, String label, Integer value, int target, String unit, boolean met, double fraction) {}

    /** learned = pytania z puli poznane w trybie nauki; testUnlocked = cała pula poznana (R-39) albo cel bez tego wymogu (R-54). */
    public record GoalView(Goal goal, int poolSize, int progressPct, boolean achieved, List<Metric> metrics,
                           int learned, boolean testUnlocked) {}

    public record HomeCard(String areaId, String areaName, String app, GoalView goal) {}

    private static final TypeReference<List<String>> STRINGS = new TypeReference<>() {};

    private final JdbcTemplate jdbc;
    private final ObjectMapper mapper;
    private final MaterialService material;

    public GoalService(JdbcTemplate jdbc, ObjectMapper mapper, MaterialService material) {
        this.jdbc = jdbc;
        this.mapper = mapper;
        this.material = material;
    }

    /** Nowy cel staje się aktywny, a poprzedni aktywny cel w tym obszarze zostaje zakończony (R-38: jeden bieżący cel na obszar). */
    @Transactional
    public long create(long studentId, GoalInput in) {
        return create(studentId, in, in.setIds(), null, null);
    }

    /** Cel z pulą ustaloną z góry (R-70): poolKeys = „zestaw\0klucz” w kolejności od najłatwiejszych. */
    @Transactional
    public long create(long studentId, GoalInput in, List<String> setIds, Selection selection, List<String> poolKeys) {
        endActive(studentId, in.areaId());
        jdbc.update(
            "INSERT INTO goal(student_id, area_id, name, set_ids, pool_size, need, targets, due_date, status, created_at, say_tries, mastered_level, learn_first, options, selection, pool_keys) "
                + "VALUES (?, ?, ?, ?, ?, ?, ?, ?, 'aktywny', ?, ?, ?, ?, ?, ?, ?)",
            studentId, in.areaId(), in.name(), write(setIds), in.poolSize(), in.need() == null ? 3 : in.need(),
            write(in.targets() == null ? new Targets(80, null, null, null, null) : in.targets()), in.dueDate(), Instant.now().toString(),
            in.sayTries() == null ? 0 : in.sayTries(),
            in.masteredLevel() == null ? DEFAULT_MASTERED_LEVEL : in.masteredLevel(),
            in.learnFirst() == null || in.learnFirst() ? 1 : 0,
            write(in.options() == null ? Options.DEFAULT : in.options().withDefaults()),
            selection == null ? null : write(selection), poolKeys == null ? null : write(poolKeys));
        return jdbc.queryForObject("SELECT last_insert_rowid()", Long.class);
    }

    /** Zmiana celu (R-71): te same pola co przy tworzeniu; status i data utworzenia zostają. Przerwana runda i test przepadają. */
    @Transactional
    public boolean update(long id, GoalInput in, List<String> setIds, Selection selection, List<String> poolKeys) {
        int n = jdbc.update(
            "UPDATE goal SET area_id = ?, name = ?, set_ids = ?, pool_size = ?, need = ?, targets = ?, due_date = ?, say_tries = ?, "
                + "mastered_level = ?, learn_first = ?, options = ?, selection = ?, pool_keys = ? WHERE id = ?",
            in.areaId(), in.name(), write(setIds), in.poolSize(), in.need() == null ? 3 : in.need(),
            write(in.targets() == null ? new Targets(80, null, null, null, null) : in.targets()), in.dueDate(),
            in.sayTries() == null ? 0 : in.sayTries(),
            in.masteredLevel() == null ? DEFAULT_MASTERED_LEVEL : in.masteredLevel(),
            in.learnFirst() == null || in.learnFirst() ? 1 : 0,
            write(in.options() == null ? Options.DEFAULT : in.options().withDefaults()),
            selection == null ? null : write(selection), poolKeys == null ? null : write(poolKeys), id);
        jdbc.update("DELETE FROM resume_state WHERE goal_id = ?", id);
        return n > 0;
    }

    /** Usunięcie celu (R-71) razem z przerwaną rundą i testem; postęp ucznia w pytaniach zostaje. */
    @Transactional
    public boolean delete(long id) {
        jdbc.update("DELETE FROM resume_state WHERE goal_id = ?", id);
        return jdbc.update("DELETE FROM goal WHERE id = ?", id) > 0;
    }

    public java.util.Optional<Goal> find(long id) {
        return list(null, null).stream().filter(g -> g.id() == id).findFirst();
    }

    /** Pytanie z puli celu (treść ze znacznikami rysunków, odpowiedzi; pierwsza = wzorcowa). */
    public record PoolItem(String setId, String key, String question, List<String> answers, List<String> wrong, String hint, boolean reversed) {}

    /** Pytania puli celu: w kolejności zestawów, a w celu wg trudności (R-70) — w kolejności puli (od najłatwiejszych). */
    public List<PoolItem> items(Goal g) {
        List<String> order = pool(g);
        java.util.Map<String, PoolItem> byKey = new java.util.HashMap<>();
        for (String setId : g.setIds())
            for (MaterialService.ItemDto i : material.items(List.of(setId)))
                byKey.put(setId + "\u0000" + i.key(), new PoolItem(setId, i.key(), i.question(), i.answers(), i.wrong(), i.hint(), i.reversed()));
        if (g.poolKeys() != null) return order.stream().map(byKey::get).filter(java.util.Objects::nonNull).toList();
        java.util.Set<String> pool = new java.util.HashSet<>(order);
        List<PoolItem> out = new ArrayList<>();
        for (String setId : g.setIds())
            for (MaterialService.ItemDto i : material.items(List.of(setId)))
                if (pool.contains(setId + "\u0000" + i.key())) out.add(byKey.get(setId + "\u0000" + i.key()));
        return out;
    }

    @Transactional
    public boolean setStatus(long id, String status) {
        if ("aktywny".equals(status)) {
            list(null, null).stream().filter(g -> g.id() == id).findFirst()
                .ifPresent(g -> endActive(g.studentId(), g.areaId()));
        }
        return jdbc.update("UPDATE goal SET status = ? WHERE id = ?", status, id) > 0;
    }

    /** R-83: ustawienia celu do zmiany (null = bez zmian); dueDate "" usuwa termin; targets zastępują wszystkie wskaźniki. */
    public record Settings(String name, Integer need, String dueDate, Boolean learnFirst, Targets targets, Options options) {}

    /** R-83: zmiana ustawień celu bez ruszania materiału i postępu. */
    public void updateSettings(Goal g, Settings in) {
        Options o = g.options() == null ? Options.DEFAULT : g.options(), p = in.options();
        Options n = p == null ? o : new Options(or(p.learnOrder(), o.learnOrder()), or(p.roundSize(), o.roundSize()),
            or(p.testOrder(), o.testOrder()), or(p.testLen(), o.testLen()), or(p.answerLearn(), o.answerLearn()),
            or(p.typeFromLevel(), o.typeFromLevel()), or(p.answerTest(), o.answerTest()), or(p.ignoreCase(), o.ignoreCase()),
            or(p.ignorePunct(), o.ignorePunct()), or(p.acceptNoPolish(), o.acceptNoPolish()), or(p.allowTypo(), o.allowTypo()),
            or(p.sounds(), o.sounds()));
        int need = or(in.need(), g.need());
        String due = in.dueDate() == null ? g.dueDate() : in.dueDate().isBlank() ? null : in.dueDate();
        jdbc.update("UPDATE goal SET name = ?, need = ?, due_date = ?, learn_first = ?, targets = ?, options = ? WHERE id = ?",
            or(in.name(), g.name()).strip(), need, due, or(in.learnFirst(), g.learnFirst()) ? 1 : 0,
            write(or(in.targets(), g.targets())), write(n), g.id());
        // zaczęta runda ma stary kształt — przy zmianie powtórek, rundy, kolejności albo testu zaczyna się od nowa
        if (need != g.need() || !n.roundSize().equals(o.roundSize()) || !n.learnOrder().equals(o.learnOrder())
            || !n.testLen().equals(o.testLen()) || !n.testOrder().equals(o.testOrder())) {
            jdbc.update("DELETE FROM resume_state WHERE goal_id = ?", g.id());
        }
    }

    private static <T> T or(T v, T d) {
        return v == null ? d : v;
    }

    /** R-82: zmiana samego sposobu odpowiadania w istniejącym celu — bez ruszania puli i postępu. */
    public void setAnswering(Goal g, String answerLearn, String answerTest) {
        Options o = g.options() == null ? Options.DEFAULT : g.options();
        Options n = new Options(o.learnOrder(), o.roundSize(), o.testOrder(), o.testLen(),
            answerLearn == null ? o.answerLearn() : answerLearn, o.typeFromLevel(),
            answerTest == null ? o.answerTest() : answerTest, o.ignoreCase(), o.ignorePunct(), o.acceptNoPolish(), o.allowTypo(), o.sounds());
        jdbc.update("UPDATE goal SET options = ? WHERE id = ?", write(n), g.id());
    }

    public boolean setSayTries(long id, int sayTries) {
        return jdbc.update("UPDATE goal SET say_tries = ? WHERE id = ?", sayTries, id) > 0;
    }

    private void endActive(long studentId, String areaId) {
        jdbc.update("UPDATE goal SET status = 'zakończony' WHERE student_id = ? AND area_id = ? AND status = 'aktywny'", studentId, areaId);
    }

    public List<Goal> list(Long studentId, String status) {
        return jdbc.query(
            "SELECT id, student_id, area_id, name, set_ids, pool_size, need, targets, due_date, status, created_at, say_tries, mastered_level, learn_first, options, "
                + "selection, pool_keys FROM goal "
                + "WHERE (? IS NULL OR student_id = ?) AND (? IS NULL OR status = ?) ORDER BY id DESC",
            (rs, n) -> new Goal(rs.getLong(1), rs.getLong(2), rs.getString(3), rs.getString(4), read(rs.getString(5)),
                rs.getObject(6) == null ? null : Integer.valueOf(rs.getInt(6)), rs.getInt(7), readTargets(rs.getString(8)),
                rs.getString(9), rs.getString(10), rs.getString(11), rs.getInt(12), rs.getInt(13), rs.getInt(14) != 0,
                readOptions(rs.getString(15)), readSelection(rs.getString(16)), rs.getString(17) == null ? null : read(rs.getString(17))),
            studentId, studentId, status, status);
    }

    public GoalView view(Goal g) {
        List<String> pool = pool(g);
        int size = pool.size();
        Map<String, int[]> prog = new HashMap<>();
        jdbc.query("SELECT set_id, item_key, level, ok FROM progress WHERE student_id = ?",
            rs -> { prog.put(rs.getString(1) + "\u0000" + rs.getString(2), new int[]{rs.getInt(3), rs.getInt(4)}); },
            g.studentId());
        java.util.Set<String> learnedKeys = new java.util.HashSet<>();
        jdbc.query("SELECT set_id, item_key FROM learned WHERE student_id = ?",
            rs -> { learnedKeys.add(rs.getString(1) + "\u0000" + rs.getString(2)); }, g.studentId());
        int mastered = 0, practiced = 0, learned = 0;
        for (String k : pool) {
            if (learnedKeys.contains(k)) learned++;
            int[] p = prog.get(k);
            if (p == null) continue;
            if (p[0] >= g.masteredLevel()) mastered++;
            if (p[1] >= g.need()) practiced++;
        }
        Targets t = g.targets();
        List<Metric> metrics = new ArrayList<>();
        if (t.masteredPct() != null) {
            int v = pct(mastered, size);
            metrics.add(upTo("opanowane", "Opanowane pytania (" + "★".repeat(g.masteredLevel()) + " lub więcej)", v, t.masteredPct(), "%"));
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
        return new GoalView(g, size, progressPct, achieved, metrics, learned, !g.learnFirst() || (size > 0 && learned >= size));
    }

    /** R-38: tylko obszary z aktywnym celem; przy kilku celach w obszarze — najnowszy. */
    public List<HomeCard> home(long studentId) {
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

    /**
     * Pula pytań celu: wszystkie z zestawów albo stałe losowe N (ziarno = id celu). Klucz: set_id + \0 + item_key.
     * Cel wg trudności (R-70) ma pulę ustaloną przy tworzeniu; losowe N zachowuje w niej kolejność od najłatwiejszych.
     */
    public List<String> pool(Goal g) {
        if (g.poolKeys() != null) {
            List<String> keys = g.poolKeys();
            if (g.poolSize() == null || g.poolSize() <= 0 || g.poolSize() >= keys.size()) return keys;
            List<String> los = new ArrayList<>(keys);
            Collections.shuffle(los, new Random(g.id()));
            java.util.Set<String> wybrane = new java.util.HashSet<>(los.subList(0, g.poolSize()));
            return keys.stream().filter(wybrane::contains).toList();
        }
        List<String> keys = new ArrayList<>();
        for (String setId : g.setIds()) {
            for (MaterialService.ItemDto i : material.items(List.of(setId))) keys.add(setId + "\u0000" + i.key());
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

    private Targets readTargets(String json) {
        try {
            return mapper.readValue(json, Targets.class);
        } catch (JsonProcessingException e) {
            return new Targets(80, null, null, null, null);
        }
    }

    private Selection readSelection(String json) {
        try {
            return json == null || json.isBlank() ? null : mapper.readValue(json, Selection.class);
        } catch (JsonProcessingException e) {
            return null;
        }
    }

    private Options readOptions(String json) {
        try {
            return json == null || json.isBlank() ? Options.DEFAULT : mapper.readValue(json, Options.class).withDefaults();
        } catch (JsonProcessingException e) {
            return Options.DEFAULT;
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
