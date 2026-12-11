package pl.nauka.learn;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import pl.nauka.goal.GoalService;
import pl.nauka.progress.ProgressService;
import pl.nauka.resume.ResumeService;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;
import java.util.regex.Pattern;

/**
 * Silnik nauki i testu na serwerze (R-71) — te same zasady co aplikacja „Ćwicz” w przeglądarce:
 * <ul>
 *   <li>runda: najpierw pytania jeszcze niepoznane (najpierw „Poznaj” z odpowiedzią), gdy wszystko poznane — najsłabsze;</li>
 *   <li>pytanie zaliczone po {@code need} dobrych odpowiedziach z rzędu; błąd zeruje serię, pytanie wraca po kilku innych,
 *       a uczeń od razu poprawia odpowiedź (poprawka nie liczy się do postępu);</li>
 *   <li>„poznane” (R-39) i gwiazdki 0–5 (+1 / −2) zapisuje {@link ProgressService} jak przy zdarzeniach z przeglądarki;</li>
 *   <li>test: plan pytań z ustawień celu, bez podpowiedzi, wynik w procentach; zablokowany, dopóki pula nie jest poznana
 *       (gdy cel tego wymaga).</li>
 * </ul>
 * Stan rundy i testu leży w {@link ResumeService} w tym samym formacie co w przeglądarce, więc rundę zaczętą przez API
 * można dokończyć w aplikacji i odwrotnie. Wymowy (R-27) API nie sprawdza.
 */
@Service
public class LearnService {

    public static final String NAUKA = "nauka", TEST = "test";
    static final int MAX_LEVEL = ProgressService.MAX_LEVEL;
    /** Po błędzie pytanie czeka tyle innych pytań, zanim wróci. */
    static final int WAIT_AFTER_ERROR = 3;
    private static final Pattern PIC_OPTION = Pattern.compile("^\\[(ang|flaga|figura) [A-Za-z0-9-]+\\]$");
    private static final String SEP = "\u0000";

    /** Ekran dla klienta: co pokazać teraz. */
    public record Ekran(String tryb, String etap, Postep postep, Pytanie pytanie, Wynik wynik, Koniec koniec, String komunikat) {}

    /**
     * Postęp: w rundzie — zaliczone z liczby pytań rundy (need = ile razy z rzędu), nowePozniej = nowe pytania na następne rundy;
     * w teście — numer pytania; zawsze: poznane z puli celu.
     */
    public record Postep(int zaliczone, int pytan, int need, int nowePozniej, int poznane, int wszystkie) {}

    /**
     * Pytanie: tresc ze znacznikami rysunków (jak w materiale), sposob: wybor / wpisz / zegar.
     * W etapie „poznaj” jest też odpowiedz (wzorcowa) i podpowiedz; nowe = „nowe pytanie X z Y”.
     */
    public record Pytanie(String setId, String key, String tresc, String sposob, List<String> opcje, String odpowiedz, String podpowiedz,
                         Integer nowe, Integer noweZ, boolean poprawka) {}

    /** Wynik odpowiedzi: dobrze, poprawna (wzorcowa), poprawka = trzeba odpowiedzieć jeszcze raz; seria z need; uwagi. */
    public record Wynik(boolean dobrze, String odpowiedz, String poprawna, boolean poprawka, boolean zaliczone, int seria, int need,
                        String pisownia, String prawie, String podpowiedz) {}

    /** Koniec rundy lub testu. procent tylko w teście. */
    public record Koniec(int pytan, int dobrych, int pomylek, Integer procent, int poznane, int wszystkie, int nowoPoznane,
                         boolean testOdblokowany, List<Blad> doPowtorki) {}

    public record Blad(String tresc, String odpowiedz) {}

    private final GoalService goals;
    private final ProgressService progress;
    private final ResumeService resume;
    private final ObjectMapper mapper;
    private final ZoneId zone;

    public LearnService(GoalService goals, ProgressService progress, ResumeService resume, ObjectMapper mapper,
                        @Value("${nauka.timezone:Europe/Warsaw}") String zone) {
        this.goals = goals;
        this.progress = progress;
        this.resume = resume;
        this.mapper = mapper;
        this.zone = ZoneId.of(zone);
    }

    /* ---------- kontekst: cel, pula, postęp ucznia ---------- */

    private final class Ctx {
        final long student;
        final GoalService.Goal goal;
        final GoalService.Options o;
        final List<GoalService.PoolItem> items;
        final Map<String, GoalService.PoolItem> byKey = new HashMap<>();
        final Map<String, Integer> level = new HashMap<>();
        final Set<String> learned = new HashSet<>();
        final AnswerCheck check;
        final int need;

        Ctx(long student, long goalId) {
            this.student = student;
            this.goal = goals.find(goalId).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Nie ma celu " + goalId));
            if (goal.studentId() != student) throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Nie ma celu " + goalId + " dla tego ucznia");
            this.o = goal.options() == null ? GoalService.Options.DEFAULT : goal.options();
            this.items = goals.items(goal);
            if (items.isEmpty()) throw new ResponseStatusException(HttpStatus.CONFLICT, "Cel nie ma pytań");
            items.forEach(i -> byKey.put(k(i), i));
            for (ProgressService.ItemProgress p : progress.progress(student, null)) {
                level.put(p.setId() + SEP + p.itemKey(), p.level());
                if (p.learned()) learned.add(p.setId() + SEP + p.itemKey());
            }
            this.check = new AnswerCheck(o);
            this.need = Math.max(1, goal.need());
        }

        int learnedCount() {
            return (int) items.stream().filter(i -> learned.contains(k(i))).count();
        }

        boolean testUnlocked() {
            return !goal.learnFirst() || learnedCount() >= items.size();
        }
    }

    static String k(GoalService.PoolItem i) {
        return i.setId() + SEP + i.key();
    }

    /* ---------- API ---------- */

    /** Zaczyna albo wznawia rundę nauki lub test (przerwany test wznawia się tylko tego samego dnia). */
    @Transactional
    public Ekran start(long student, long goalId, String tryb) {
        if (!NAUKA.equals(tryb) && !TEST.equals(tryb)) throw bad("Tryb: nauka albo test");
        Ctx c = new Ctx(student, goalId);
        Map<String, JsonNode> saved = resume.get(student, goalId);
        if (TEST.equals(tryb)) {
            ObjectNode t = validTest(c, saved.get(ResumeService.TEST));
            if (t == null) {
                if (!c.testUnlocked())
                    throw new ResponseStatusException(HttpStatus.CONFLICT, "Test odblokuje się, gdy przejdziesz cały materiał w trybie nauki. Poznane: "
                        + c.learnedCount() + " z " + c.items.size() + ".");
                t = newTest(c);
            }
            return showTest(c, t, null);
        }
        ObjectNode r = validRound(c, saved.get(ResumeService.RUNDA));
        if (r == null) r = newRound(c);
        return showRound(c, r, null);
    }

    /** Bieżący ekran bez zmian (np. po odświeżeniu klienta); bez rozpoczętej rundy i testu — etap „brak”. */
    @Transactional
    public Ekran current(long student, long goalId) {
        Ctx c = new Ctx(student, goalId);
        Map<String, JsonNode> saved = resume.get(student, goalId);
        ObjectNode t = validTest(c, saved.get(ResumeService.TEST));
        if (t != null) return showTest(c, t, lastResult(t));
        ObjectNode r = validRound(c, saved.get(ResumeService.RUNDA));
        if (r != null) return showRound(c, r, lastResult(r));
        return new Ekran(null, "brak", new Postep(0, 0, c.need, 0, c.learnedCount(), c.items.size()), null, null, null,
            "Nie ma rozpoczętej rundy ani testu. Zacznij: POST /api/nauka/" + goalId + "/start");
    }

    /** Odpowiedź ucznia na bieżące pytanie. */
    @Transactional
    public Ekran answer(long student, long goalId, String value) {
        if (value == null || value.isBlank()) throw bad("Pusta odpowiedź");
        if (value.length() > 500) throw bad("Za długa odpowiedź");
        Ctx c = new Ctx(student, goalId);
        Map<String, JsonNode> saved = resume.get(student, goalId);
        ObjectNode t = validTest(c, saved.get(ResumeService.TEST));
        if (t != null) return answerTest(c, t, value);
        ObjectNode r = validRound(c, saved.get(ResumeService.RUNDA));
        if (r == null) throw new ResponseStatusException(HttpStatus.CONFLICT, "Nie ma rozpoczętej rundy ani testu");
        return answerRound(c, r, value);
    }

    /** Dalej: po „Poznaj”, po wyniku odpowiedzi; na końcu rundy lub testu zapisuje sesję i zwraca podsumowanie. */
    @Transactional
    public Ekran next(long student, long goalId) {
        Ctx c = new Ctx(student, goalId);
        Map<String, JsonNode> saved = resume.get(student, goalId);
        ObjectNode t = validTest(c, saved.get(ResumeService.TEST));
        if (t != null) {
            if (!t.path("answered").asBoolean()) throw new ResponseStatusException(HttpStatus.CONFLICT, "Najpierw odpowiedz na pytanie");
            t.put("answered", false);
            t.remove("result");
            return showTest(c, t, null);
        }
        ObjectNode r = validRound(c, saved.get(ResumeService.RUNDA));
        if (r == null) throw new ResponseStatusException(HttpStatus.CONFLICT, "Nie ma rozpoczętej rundy ani testu");
        if (r.path("introAt").asInt() < r.path("intro").size()) {
            r.put("introAt", r.path("introAt").asInt() + 1);
        } else if (r.path("answered").asBoolean()) {
            r.put("answered", false);
            r.putNull("cur");
            r.remove("result");
        } else {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Najpierw odpowiedz na pytanie");
        }
        return showRound(c, r, null);
    }

    /** Przerywa rundę lub test bez zapisu sesji. */
    @Transactional
    public void abandon(long student, long goalId) {
        new Ctx(student, goalId);
        resume.delete(student, goalId, ResumeService.RUNDA);
        resume.delete(student, goalId, ResumeService.TEST);
    }

    /* ---------- runda nauki ---------- */

    private ObjectNode newRound(Ctx c) {
        List<GoalService.PoolItem> fresh = new ArrayList<>(c.items.stream().filter(i -> !c.learned.contains(k(i))).toList());
        if ("losowo".equals(c.o.learnOrder())) Collections.shuffle(fresh);
        int size = c.o.roundSize() == null ? 8 : c.o.roundSize();
        List<GoalService.PoolItem> round;
        if (!fresh.isEmpty()) {
            round = fresh.subList(0, Math.min(size, fresh.size()));
        } else {
            // wszystko poznane: powtórka najsłabszych (mniej gwiazdek = większa waga, trochę losowości)
            Map<String, Double> w = new HashMap<>();
            for (GoalService.PoolItem i : c.items)
                w.put(k(i), (MAX_LEVEL + 1 - c.level.getOrDefault(k(i), 0)) + ThreadLocalRandom.current().nextDouble() * 2);
            round = c.items.stream().sorted((a, b) -> Double.compare(w.get(k(b)), w.get(k(a)))).limit(size).toList();
        }
        ObjectNode r = mapper.createObjectNode();
        r.put("v", 1);
        r.put("at", System.currentTimeMillis());
        ArrayNode keys = r.putArray("round"), streak = r.putArray("streak"), wait = r.putArray("wait"), intro = r.putArray("intro");
        for (GoalService.PoolItem i : round) {
            keys.add(k(i));
            streak.add(0);
            wait.add(0);
            if (!c.learned.contains(k(i))) intro.add(k(i));
        }
        r.put("introAt", 0);
        r.put("introTotal", intro.size());
        r.putArray("mistakes");
        r.putNull("last");
        ObjectNode n = r.putObject("n");
        for (String f : new String[]{"asked", "good", "bad", "newlyLearned", "sayAsked", "sayOk", "sayGaveUp", "sayNoMic"}) n.put(f, 0);
        r.put("startedAt", Instant.now().toString());
        r.put("later", Math.max(0, fresh.size() - round.size()));
        r.putNull("cur");
        r.put("fixing", false);
        r.put("answered", false);
        return r;
    }

    /** Zapis rundy z serwera albo przeglądarki, jeśli pasuje do bieżącej puli celu; inaczej null (i kasuje). */
    private ObjectNode validRound(Ctx c, JsonNode d) {
        if (!(d instanceof ObjectNode r) || r.path("v").asInt() != 1) return null;
        for (String f : new String[]{"round", "intro", "mistakes"}) {
            if (!r.path(f).isArray()) return dropRound(c);
            for (JsonNode x : r.path(f)) if (!c.byKey.containsKey(x.asText())) return dropRound(c);
        }
        if (r.path("round").isEmpty() || r.path("streak").size() != r.path("round").size()) return dropRound(c);
        if (!r.path("wait").isArray() || r.path("wait").size() != r.path("round").size()) {
            ArrayNode w = r.putArray("wait");
            r.path("round").forEach(x -> w.add(0));
        }
        if (!r.path("n").isObject()) r.putObject("n");
        String cur = r.path("cur").asText(null);
        if (cur != null && !c.byKey.containsKey(cur)) { r.putNull("cur"); r.put("answered", false); r.put("fixing", false); }
        r.put("introAt", Math.min(r.path("introAt").asInt(0), r.path("intro").size()));
        return r;
    }

    private ObjectNode dropRound(Ctx c) {
        resume.delete(c.student, c.goal.id(), ResumeService.RUNDA);
        return null;
    }

    private Ekran showRound(Ctx c, ObjectNode r, Wynik wynik) {
        List<String> round = strings(r.path("round"));
        int introAt = r.path("introAt").asInt();
        if (introAt < r.path("intro").size()) {
            GoalService.PoolItem it = c.byKey.get(r.path("intro").get(introAt).asText());
            save(c, ResumeService.RUNDA, r);
            return new Ekran(NAUKA, "poznaj", postepRundy(c, r),
                new Pytanie(it.setId(), it.key(), it.question(), null, null, it.answers().get(0), it.hint(), introAt + 1, r.path("introTotal").asInt(), false),
                null, null, null);
        }
        String cur = r.path("cur").asText(null);
        if (cur == null) {
            cur = pickNext(c, r, round);
            if (cur == null) return finishRound(c, r);
            r.put("cur", cur);
            r.put("last", cur);
            r.put("fixing", false);
            r.put("answered", false);
            chooseWay(c, r, c.byKey.get(cur), false);
        }
        save(c, ResumeService.RUNDA, r);
        GoalService.PoolItem it = c.byKey.get(cur);
        boolean answered = r.path("answered").asBoolean();
        return new Ekran(NAUKA, answered ? "wynik" : "pytanie", postepRundy(c, r), question(it, r, r.path("fixing").asBoolean()), wynik, null, null);
    }

    /** Jak w przeglądarce: „po kolei” — na zmianę w kolejności rundy; inaczej losowo, z pominięciem czekających po błędzie i ostatniego. */
    private String pickNext(Ctx c, ObjectNode r, List<String> round) {
        ArrayNode streak = (ArrayNode) r.path("streak"), wait = (ArrayNode) r.path("wait");
        List<Integer> open = new ArrayList<>();
        for (int i = 0; i < round.size(); i++) if (streak.get(i).asInt() < c.need) open.add(i);
        if (open.isEmpty()) return null;
        String last = r.path("last").asText(null);
        if ("kolejno".equals(c.o.learnOrder())) {
            int at = last == null ? -1 : round.indexOf(last);
            for (int j = 1; j <= round.size(); j++) {
                int i = Math.floorMod(at + j, round.size());
                if (streak.get(i).asInt() < c.need) return round.get(i);
            }
        }
        for (int i = 0; i < round.size(); i++) wait.set(i, mapper.getNodeFactory().numberNode(Math.max(0, wait.get(i).asInt() - 1)));
        List<Integer> pool = open.stream().filter(i -> wait.get(i).asInt() == 0 && !round.get(i).equals(last)).toList();
        if (pool.isEmpty()) pool = open.stream().filter(i -> !round.get(i).equals(last)).toList();
        if (pool.isEmpty()) pool = open;
        return round.get(pool.get(ThreadLocalRandom.current().nextInt(pool.size())));
    }

    private Ekran answerRound(Ctx c, ObjectNode r, String value) {
        if (r.path("introAt").asInt() < r.path("intro").size()) throw new ResponseStatusException(HttpStatus.CONFLICT, "Najpierw „Poznaj” — POST …/dalej");
        String cur = r.path("cur").asText(null);
        if (cur == null || r.path("answered").asBoolean()) throw new ResponseStatusException(HttpStatus.CONFLICT, "Nie ma pytania do odpowiedzi — POST …/dalej");
        GoalService.PoolItem it = c.byKey.get(cur);
        boolean ok = c.check.isRight(it.question(), it.answers(), value);
        int idx = strings(r.path("round")).indexOf(cur);
        ArrayNode streak = (ArrayNode) r.path("streak");
        ObjectNode n = (ObjectNode) r.path("n");
        Wynik w;
        if (r.path("fixing").asBoolean()) {
            // poprawka po błędzie: nie liczy się do postępu
            if (!ok) {
                w = new Wynik(false, value, it.answers().get(0), true, false, 0, c.need, null, c.check.almost(it.answers(), value), it.hint());
            } else {
                r.put("answered", true);
                w = new Wynik(true, value, it.answers().get(0), false, false, streak.get(idx).asInt(), c.need, null, null, null);
            }
        } else {
            int s = streak.get(idx).asInt();
            boolean nowLearned = ok && s + 1 >= c.need && !c.learned.contains(cur);
            progress.record(c.student, List.of(new ProgressService.AnswerEvent(UUID.randomUUID().toString(), it.setId(), it.key(), ok,
                Instant.now().toString(), nowLearned)));
            if (nowLearned) { c.learned.add(cur); inc(n, "newlyLearned"); }
            inc(n, "asked");
            if (ok) {
                inc(n, "good");
                streak.set(idx, mapper.getNodeFactory().numberNode(s + 1));
                r.put("answered", true);
                w = new Wynik(true, value, it.answers().get(0), false, s + 1 >= c.need, s + 1, c.need,
                    c.check.spelling(it.question(), it.answers(), value), null, null);
            } else {
                inc(n, "bad");
                streak.set(idx, mapper.getNodeFactory().numberNode(0));
                ((ArrayNode) r.path("wait")).set(idx, mapper.getNodeFactory().numberNode(WAIT_AFTER_ERROR));
                if (!strings(r.path("mistakes")).contains(cur)) ((ArrayNode) r.path("mistakes")).add(cur);
                r.put("fixing", true);
                w = new Wynik(false, value, it.answers().get(0), true, false, 0, c.need, null, c.check.almost(it.answers(), value), it.hint());
            }
        }
        r.set("result", mapper.valueToTree(w));
        r.put("at", System.currentTimeMillis());
        save(c, ResumeService.RUNDA, r);
        boolean answered = r.path("answered").asBoolean();
        return new Ekran(NAUKA, answered ? "wynik" : "pytanie", postepRundy(c, r), question(it, r, r.path("fixing").asBoolean() && !answered), w, null, null);
    }

    private Ekran finishRound(Ctx c, ObjectNode r) {
        resume.delete(c.student, c.goal.id(), ResumeService.RUNDA);
        JsonNode n = r.path("n");
        int asked = n.path("asked").asInt(), good = n.path("good").asInt();
        saveSession(c, NAUKA, asked, good, r.path("startedAt").asText(null));
        int learned = c.learnedCount();
        Koniec k = new Koniec(asked, good, n.path("bad").asInt(), null, learned, c.items.size(), n.path("newlyLearned").asInt(),
            c.testUnlocked(), mistakes(c, r));
        String msg = learned >= c.items.size() ? "Cały materiał poznany! Teraz możesz zrobić test." : n.path("bad").asInt() == 0 ? "Runda bez pomyłki!" : "Runda zaliczona!";
        return new Ekran(NAUKA, "koniec", new Postep(r.path("round").size(), r.path("round").size(), c.need, 0, learned, c.items.size()), null, null, k, msg);
    }

    private Postep postepRundy(Ctx c, ObjectNode r) {
        int done = 0;
        for (JsonNode s : r.path("streak")) if (s.asInt() >= c.need) done++;
        return new Postep(done, r.path("round").size(), c.need, r.path("later").asInt(0), c.learnedCount(), c.items.size());
    }

    /* ---------- test ---------- */

    private ObjectNode newTest(Ctx c) {
        List<GoalService.PoolItem> plan = new ArrayList<>(c.items);
        if (!"kolejno".equals(c.o.testOrder())) Collections.shuffle(plan);
        int len = c.o.testLen() == null ? 10 : c.o.testLen();
        ObjectNode t = mapper.createObjectNode();
        t.put("v", 1);
        t.put("at", System.currentTimeMillis());
        t.put("day", LocalDate.now(zone).toString());
        ArrayNode p = t.putArray("plan");
        plan.stream().limit(Math.min(len, plan.size())).forEach(i -> p.add(k(i)));
        t.put("i", 0);
        t.put("good", 0);
        t.putArray("mistakes");
        t.put("startedAt", Instant.now().toString());
        t.put("answered", false);
        return t;
    }

    private ObjectNode validTest(Ctx c, JsonNode d) {
        if (!(d instanceof ObjectNode t) || t.path("v").asInt() != 1) return null;
        if (!LocalDate.now(zone).toString().equals(t.path("day").asText())) return dropTest(c);
        if (!t.path("plan").isArray() || t.path("plan").isEmpty()) return dropTest(c);
        for (String f : new String[]{"plan", "mistakes"})
            for (JsonNode x : t.path(f)) if (!c.byKey.containsKey(x.asText())) return dropTest(c);
        int i = t.path("i").asInt(-1);
        if (i < 0 || i > t.path("plan").size()) return dropTest(c);
        if (!t.path("mistakes").isArray()) t.putArray("mistakes");
        return t;
    }

    private ObjectNode dropTest(Ctx c) {
        resume.delete(c.student, c.goal.id(), ResumeService.TEST);
        return null;
    }

    private Ekran showTest(Ctx c, ObjectNode t, Wynik wynik) {
        int i = t.path("i").asInt(), total = t.path("plan").size();
        boolean answered = t.path("answered").asBoolean();
        if (!answered && i >= total) return finishTest(c, t);
        // po odpowiedzi „i” wskazuje już następne pytanie, więc na ekranie wyniku pokazujemy poprzednie
        String key = t.path("plan").get(answered ? i - 1 : i).asText();
        GoalService.PoolItem it = c.byKey.get(key);
        if (!answered && !key.equals(t.path("cur").asText(null))) {
            t.put("cur", key);
            chooseWay(c, t, it, true);
        }
        save(c, ResumeService.TEST, t);
        return new Ekran(TEST, answered ? "wynik" : "pytanie",
            new Postep(answered ? i : i + 1, total, 1, 0, c.learnedCount(), c.items.size()), question(it, t, false), wynik, null, null);
    }

    private Ekran answerTest(Ctx c, ObjectNode t, String value) {
        if (t.path("answered").asBoolean()) throw new ResponseStatusException(HttpStatus.CONFLICT, "Nie ma pytania do odpowiedzi — POST …/dalej");
        int i = t.path("i").asInt();
        if (i >= t.path("plan").size()) throw new ResponseStatusException(HttpStatus.CONFLICT, "Test się skończył — POST …/dalej");
        String key = t.path("plan").get(i).asText();
        GoalService.PoolItem it = c.byKey.get(key);
        boolean ok = c.check.isRight(it.question(), it.answers(), value);
        progress.record(c.student, List.of(new ProgressService.AnswerEvent(UUID.randomUUID().toString(), it.setId(), it.key(), ok,
            Instant.now().toString(), null)));
        if (ok) t.put("good", t.path("good").asInt() + 1);
        else ((ArrayNode) t.path("mistakes")).add(key);
        t.put("i", i + 1);
        t.put("answered", true);
        t.put("at", System.currentTimeMillis());
        Wynik w = new Wynik(ok, value, it.answers().get(0), false, false, 0, 1,
            ok ? c.check.spelling(it.question(), it.answers(), value) : null, ok ? null : c.check.almost(it.answers(), value), null);
        t.set("result", mapper.valueToTree(w));
        save(c, ResumeService.TEST, t);
        return new Ekran(TEST, "wynik", new Postep(i + 1, t.path("plan").size(), 1, 0, c.learnedCount(), c.items.size()),
            question(it, t, false), w, null, null);
    }

    private Ekran finishTest(Ctx c, ObjectNode t) {
        resume.delete(c.student, c.goal.id(), ResumeService.TEST);
        int total = t.path("plan").size(), good = t.path("good").asInt();
        saveSession(c, TEST, total, good, t.path("startedAt").asText(null));
        int pct = Math.round(good * 100f / total);
        Koniec k = new Koniec(total, good, total - good, pct, c.learnedCount(), c.items.size(), 0, c.testUnlocked(), mistakes(c, t));
        String msg = pct >= 90 ? "Świetny wynik!" : pct >= 70 ? "Dobrze!" : "Trzeba jeszcze poćwiczyć";
        return new Ekran(TEST, "koniec", new Postep(total, total, 1, 0, c.learnedCount(), c.items.size()), null, null, k, msg);
    }

    /* ---------- wspólne ---------- */

    /**
     * Sposób odpowiadania jak w przeglądarce (R-56, R-67): zegar dla [ustaw]; wybór dla słuchania, odpowiedzi-obrazków
     * i „wybór”; „mieszane” — w nauce wybór poniżej typeFromLevel gwiazdek, w teście losowo. Pytanie bez błędnych odpowiedzi
     * (słówka, pytania odwrotne) dostaje je z innych pytań zestawu — bledne().
     */
    private void chooseWay(Ctx c, ObjectNode s, GoalService.PoolItem it, boolean test) {
        String how = test ? c.o.answerTest() : c.o.answerLearn();
        String way;
        if (AnswerCheck.isSetClock(it.question())) way = "zegar";
        else {
            boolean listen = it.question().contains("[słuchaj"), pics = PIC_OPTION.matcher(it.answers().get(0).trim()).matches();
            int level = c.level.getOrDefault(k(it), 0);
            List<String> bledne = bledne(it, c.items);
            boolean choice = !bledne.isEmpty() && (listen || pics || "wybor".equals(how)
                || ("mieszane".equals(how) && (test ? ThreadLocalRandom.current().nextBoolean() : level < (c.o.typeFromLevel() == null ? 2 : c.o.typeFromLevel()))));
            way = choice ? "wybor" : "wpisz";
        }
        s.put("way", way);
        ArrayNode opts = s.putArray("opts");
        if ("wybor".equals(way)) {
            List<String> wrong = new ArrayList<>(bledne(it, c.items));
            Collections.shuffle(wrong);
            List<String> o = new ArrayList<>(new LinkedHashSet<>(wrong.subList(0, Math.min(3, wrong.size()))));
            o.add(it.answers().get(0));
            Collections.shuffle(o);
            o.forEach(opts::add);
        }
    }

    /**
     * Błędne odpowiedzi do wyboru: zapisane w materiale, a gdy ich nie ma — odpowiedzi innych pytań z tego samego zestawu
     * i w tę samą stronę (dla „cow” → „kot”, „ryba”, „koń”), bez tych, które też byłyby dobre; gdy w zestawie nic — z całej puli.
     * Ta sama zasada w „Ćwicz” (apps/cwicz) i w apce na Androida.
     */
    public static List<String> bledne(GoalService.PoolItem it, List<GoalService.PoolItem> pula) {
        if (!it.wrong().isEmpty()) return it.wrong();
        Set<String> dobre = new HashSet<>();
        it.answers().forEach(a -> dobre.add(a.trim().toLowerCase(java.util.Locale.ROOT)));
        java.util.function.Function<java.util.stream.Stream<GoalService.PoolItem>, List<String>> z = st -> {
            Set<String> byly = new HashSet<>();
            List<String> out = new ArrayList<>();
            st.filter(x -> !(x.setId().equals(it.setId()) && x.key().equals(it.key())) && x.reversed() == it.reversed() && !x.answers().isEmpty())
                .map(x -> x.answers().get(0))
                .forEach(a -> { String n = a.trim().toLowerCase(java.util.Locale.ROOT); if (!dobre.contains(n) && byly.add(n)) out.add(a); });
            return out;
        };
        List<String> zZestawu = z.apply(pula.stream().filter(x -> x.setId().equals(it.setId())));
        return zZestawu.isEmpty() ? z.apply(pula.stream()) : zZestawu;
    }

    private static Pytanie question(GoalService.PoolItem it, ObjectNode s, boolean fixing) {
        String way = s.path("way").asText("wpisz");
        List<String> opts = "wybor".equals(way) ? strings(s.path("opts")) : null;
        return new Pytanie(it.setId(), it.key(), it.question(), way, opts, null, null, null, null, fixing);
    }

    private Wynik lastResult(ObjectNode s) {
        if (!s.path("result").isObject()) return null;
        try {
            return mapper.treeToValue(s.path("result"), Wynik.class);
        } catch (JsonProcessingException e) {
            return null;
        }
    }

    private List<Blad> mistakes(Ctx c, ObjectNode s) {
        return strings(s.path("mistakes")).stream().map(c.byKey::get).map(i -> new Blad(i.question(), i.answers().get(0))).toList();
    }

    private void saveSession(Ctx c, String mode, int questions, int correct, String startedAt) {
        List<String> setIds = c.items.stream().map(GoalService.PoolItem::setId).distinct().toList();
        try {
            progress.recordSession(c.student, new ProgressService.SessionDto(UUID.randomUUID().toString(), setIds, mode, questions,
                Math.min(correct, questions), startedAt == null ? Instant.now().toString() : startedAt, Instant.now().toString()),
                mapper.writeValueAsString(setIds));
        } catch (JsonProcessingException e) {
            throw new IllegalStateException(e);
        }
    }

    private void save(Ctx c, String kind, ObjectNode s) {
        try {
            resume.put(c.student, c.goal.id(), kind, s);
        } catch (JsonProcessingException e) {
            throw new IllegalStateException(e);
        }
    }

    private static void inc(ObjectNode n, String f) {
        n.put(f, n.path(f).asInt() + 1);
    }

    private static List<String> strings(JsonNode a) {
        List<String> out = new ArrayList<>();
        a.forEach(x -> out.add(x.asText()));
        return out;
    }

    private static ResponseStatusException bad(String why) {
        return new ResponseStatusException(HttpStatus.BAD_REQUEST, why);
    }
}
