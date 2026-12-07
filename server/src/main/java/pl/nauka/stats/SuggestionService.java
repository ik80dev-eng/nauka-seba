package pl.nauka.stats;

import org.springframework.stereotype.Service;
import pl.nauka.goal.GoalService;
import pl.nauka.review.ReviewService;

import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Podpowiedzi dla rodzica z danych ucznia (R-73): przerwa w nauce, zaległe powtórki, cel gotowy do testu,
 * zagrożony termin, osiągnięty cel bez następnego, najsłabsze pytania (z gotowym celem), zestawy do odświeżenia.
 */
@Service
public class SuggestionService {

    /** kind — rodzaj (do ikony i testów); action — co panel może zrobić jednym kliknięciem (np. „weakGoal”), albo null. */
    public record Suggestion(String kind, String icon, String text, Action action) {}
    public record Action(String type, String label, String areaId, String name, List<GoalService.ItemRef> items) {}

    static final int WEAK_MIN = 5, WEAK_MAX = 20, REVIEW_MIN = 10, PAUSE_DAYS = 2;

    private final GoalService goals;
    private final ReviewService review;
    private final StatsService stats;

    public SuggestionService(GoalService goals, ReviewService review, StatsService stats) {
        this.goals = goals;
        this.review = review;
        this.stats = stats;
    }

    public List<Suggestion> suggestions(long studentId) {
        List<Suggestion> out = new ArrayList<>();
        StatsService.Stats st = stats.stats(studentId);
        String who = st.studentName();

        // przerwa w nauce
        if (st.summary().lastAt() != null) {
            try {
                long days = Duration.between(Instant.parse(st.summary().lastAt()), Instant.now()).toDays();
                if (days >= PAUSE_DAYS) {
                    out.add(new Suggestion("przerwa", "⏸️", who + " nie ćwiczył(a) od " + days + " dni. Na powrót dobra jest krótka powtórka — 10 pytań na ekranie startowym.", null));
                }
            } catch (RuntimeException ignored) { /* zła data */ }
        }

        // cele: gotowe do testu, zagrożony termin, osiągnięte bez następnego
        goals.advance(studentId);
        List<GoalService.Goal> all = goals.list(studentId, null);
        for (GoalService.Goal g : all) {
            if (!"aktywny".equals(g.status())) continue;
            GoalService.GoalView v = goals.view(g);
            boolean queued = all.stream().anyMatch(x -> "zaplanowany".equals(x.status()) && x.areaId().equals(g.areaId()));
            GoalService.DailyPlan p = v.plan();
            if (v.achieved()) {
                if (!queued) out.add(new Suggestion("osiagniety", "🏁", "Cel „" + g.name() + "” osiągnięty. Ustaw następny albo dodaj kilka celów do kolejki — będą startować same.", null));
                continue;
            }
            boolean testPending = v.testUnlocked() && v.metrics().stream().anyMatch(m -> m.id().equals("test") && m.value() == null);
            if (testPending) out.add(new Suggestion("test", "📝", "Cel „" + g.name() + "”: cały materiał poznany — czas na test.", null));
            if (p.daysLeft() != null && p.daysLeft() <= 0) {
                out.add(new Suggestion("termin", "⏰", "Termin celu „" + g.name() + "” minął (" + g.dueDate() + "), a cel nie jest osiągnięty. Przesuń termin albo zakończ cel.", null));
            } else if (Boolean.FALSE.equals(p.onTrack())) {
                out.add(new Suggestion("tempo", "⚠️", "Cel „" + g.name() + "”: w obecnym tempie (" + fmt(p.pace()) + " nowych pytań dziennie) nie zdąży do " + g.dueDate()
                    + ". Potrzeba " + p.perDay() + " dziennie — dłuższa nauka, późniejszy termin albo mniej pytań.", null));
            }
        }

        // zaległe powtórki
        int due = review.due(studentId, Instant.now()).due();
        if (due >= REVIEW_MIN) out.add(new Suggestion("powtorka", "🔁", due + " pytań czeka na powtórkę (odstępy 1–30 dni). Codzienna powtórka na ekranie startowym bierze po 10.", null));

        // najsłabsze pytania → cel z nich (z jednego obszaru, tego z największą liczbą)
        Map<String, String> setArea = new LinkedHashMap<>();
        Map<String, String> areaNames = new LinkedHashMap<>();
        for (StatsService.Node a : st.areas()) {
            areaNames.put(a.id(), a.name());
            for (StatsService.Node t : a.children()) for (StatsService.Node s : t.children()) setArea.put(s.id(), a.id());
        }
        Map<String, List<GoalService.ItemRef>> weakByArea = new LinkedHashMap<>();
        for (StatsService.WeakItem w : st.weak()) {
            String area = setArea.get(w.setId());
            if (area != null) weakByArea.computeIfAbsent(area, k -> new ArrayList<>()).add(new GoalService.ItemRef(w.setId(), w.key()));
        }
        weakByArea.entrySet().stream().filter(e -> e.getValue().size() >= WEAK_MIN)
            .max((a, b) -> Integer.compare(a.getValue().size(), b.getValue().size()))
            .ifPresent(e -> {
                List<GoalService.ItemRef> items = e.getValue().subList(0, Math.min(WEAK_MAX, e.getValue().size()));
                String area = areaNames.getOrDefault(e.getKey(), e.getKey());
                out.add(new Suggestion("slabe", "🎯", items.size() + " pytań z obszaru " + area + " sprawia kłopot (błędy, niski poziom). Można z nich zrobić osobny, krótki cel.",
                    new Action("weakGoal", "Utwórz cel z tych pytań", e.getKey(), area + ": poprawa błędów", items)));
            });

        // opanowane dawno temu → odświeżyć
        List<String> refresh = new ArrayList<>();
        for (StatsService.Node a : st.areas()) for (StatsService.Node t : a.children()) for (StatsService.Node s : t.children()) {
            if ("odswiezyc".equals(s.status())) refresh.add(s.name());
        }
        if (!refresh.isEmpty()) {
            out.add(new Suggestion("odswiez", "🔄", "Warto odświeżyć (opanowane, ale nie ćwiczone od " + StatsService.REFRESH_DAYS + " dni): "
                + String.join(", ", refresh.subList(0, Math.min(5, refresh.size()))) + (refresh.size() > 5 ? " i " + (refresh.size() - 5) + " więcej" : "") + ".", null));
        }
        return out;
    }

    private static String fmt(Double d) {
        return d == null ? "0" : (d == Math.floor(d) ? String.valueOf(d.intValue()) : String.valueOf(d).replace('.', ','));
    }
}
