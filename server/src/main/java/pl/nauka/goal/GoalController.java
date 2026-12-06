package pl.nauka.goal;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;
import pl.nauka.material.MaterialService;

import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Cele (R-37) i ekran ucznia (R-38). Na razie jeden uczeń (id 1).
 * GET  /api/home                 — publiczne: karty aktywnych obszarów z postępem do celu
 * GET  /api/goals/{id}/items     — publiczne: pula pytań celu do ćwiczenia
 * GET  /api/goals                — admin: wszystkie cele ze wskaźnikami
 * POST /api/goals                — admin: nowy cel (staje się aktywny)
 * PUT  /api/goals/{id}/status    — admin: aktywny / osiągnięty / zakończony
 * PUT  /api/goals/{id}/say       — admin: ile razy powiedzieć zdanie na głos (0–10, R-27)
 */
@RestController
@RequestMapping("/api")
public class GoalController {

    static final long STUDENT = 1;
    static final int MAX_SAY = 10;
    private static final Set<String> STATUSES = Set.of("aktywny", "osiągnięty", "zakończony");

    public record PoolItem(String setId, String key, String question, List<String> answers, List<String> wrong, String hint, boolean reversed) {}

    private final GoalService goals;
    private final MaterialService material;

    public GoalController(GoalService goals, MaterialService material) {
        this.goals = goals;
        this.material = material;
    }

    @GetMapping("/home")
    public List<GoalService.HomeCard> home() {
        return goals.home(STUDENT);
    }

    @GetMapping("/goals")
    public List<GoalService.GoalView> list() {
        return goals.list(STUDENT, null).stream().map(goals::view).toList();
    }

    @GetMapping("/goals/{id}/items")
    public List<PoolItem> items(@PathVariable long id) {
        GoalService.Goal g = find(id);
        Set<String> pool = new HashSet<>(goals.pool(g));
        return g.setIds().stream()
            .flatMap(setId -> material.items(List.of(setId)).stream()
                .filter(i -> pool.contains(setId + "\u0000" + i.key()))
                .map(i -> new PoolItem(setId, i.key(), i.question(), i.answers(), i.wrong(), i.hint(), i.reversed())))
            .toList();
    }

    @PostMapping("/goals")
    public GoalService.GoalView create(@RequestBody GoalService.GoalInput in) {
        if (in.name() == null || in.name().isBlank()) throw bad("Brak nazwy celu");
        List<MaterialService.AreaInfo> tree = material.tree();
        MaterialService.AreaInfo area = tree.stream().filter(a -> a.id().equals(in.areaId())).findFirst()
            .orElseThrow(() -> bad("Nieznany obszar"));
        Set<String> areaSets = new HashSet<>();
        area.topics().forEach(t -> t.sets().forEach(s -> areaSets.add(s.id())));
        if (in.setIds() == null || in.setIds().isEmpty()) throw bad("Wybierz co najmniej jeden zestaw");
        for (String s : in.setIds()) if (!areaSets.contains(s)) throw bad("Zestaw " + s + " nie należy do obszaru " + area.name());
        if (in.need() != null && (in.need() < 1 || in.need() > 20)) throw bad("Liczba powtórek: 1–20");
        if (in.sayTimes() != null && (in.sayTimes() < 0 || in.sayTimes() > MAX_SAY)) throw bad("Powtórzenia na głos: 0–" + MAX_SAY);
        if (in.poolSize() != null && in.poolSize() < 1) throw bad("Liczba pytań musi być dodatnia");
        long id = goals.create(STUDENT, in);
        return goals.view(find(id));
    }

    @PutMapping("/goals/{id}/status")
    public GoalService.GoalView status(@PathVariable long id, @RequestBody Map<String, String> body) {
        String status = body.get("status");
        if (!STATUSES.contains(status)) throw bad("Status: aktywny, osiągnięty albo zakończony");
        find(id);
        goals.setStatus(id, status);
        return goals.view(find(id));
    }

    @PutMapping("/goals/{id}/say")
    public GoalService.GoalView say(@PathVariable long id, @RequestBody Map<String, Integer> body) {
        Integer n = body.get("sayTimes");
        if (n == null || n < 0 || n > MAX_SAY) throw bad("Powtórzenia na głos: 0–" + MAX_SAY);
        find(id);
        goals.setSayTimes(id, n);
        return goals.view(find(id));
    }

    private GoalService.Goal find(long id) {
        return goals.list(STUDENT, null).stream().filter(g -> g.id() == id).findFirst()
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Nie ma celu " + id));
    }

    private static ResponseStatusException bad(String why) {
        return new ResponseStatusException(HttpStatus.BAD_REQUEST, why);
    }
}
