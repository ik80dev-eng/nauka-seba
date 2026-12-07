package pl.nauka.goal;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;
import pl.nauka.app.StudentService;
import pl.nauka.material.MaterialService;

import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Cele (R-37) i ekran ucznia (R-38), osobno dla każdego ucznia (R-51; uczeń z nagłówka X-Student).
 * GET  /api/home                 — publiczne: karty aktywnych obszarów z postępem do celu
 * GET  /api/goals/{id}/items     — publiczne: pula pytań celu do ćwiczenia
 * GET  /api/goals?student=N      — admin: cele ucznia ze wskaźnikami (bez parametru: wszystkich uczniów)
 * POST /api/goals                — admin: nowy cel (staje się aktywny)
 * PUT  /api/goals/{id}/status    — admin: aktywny / osiągnięty / zakończony
 * PUT  /api/goals/{id}/move      — admin: miejsce w kolejce celów (R-70), {"dir": -1 | 1}
 * POST /api/goals/{id}/copy      — admin: kopia celu dla ucznia (R-71), {"studentId": 2, "queue": false}
 * PUT  /api/goals/{id}/say       — admin: wymóg wymowy, maks. liczba prób (0 = bez wymogu, 1–10, R-27)
 */
@RestController
@RequestMapping("/api")
public class GoalController {

    static final int MAX_SAY = 10;
    private static final Set<String> STATUSES = Set.of("aktywny", "osiągnięty", "zakończony");

    public record PoolItem(String setId, String key, String question, List<String> answers, List<String> wrong, String hint, boolean reversed) {}

    private final GoalService goals;
    private final MaterialService material;
    private final StudentService students;

    public GoalController(GoalService goals, MaterialService material, StudentService students) {
        this.goals = goals;
        this.material = material;
        this.students = students;
    }

    @GetMapping("/home")
    public List<GoalService.HomeCard> home(@RequestHeader(value = StudentService.HEADER, required = false) Long student) {
        return goals.home(students.require(student));
    }

    @GetMapping("/goals")
    public List<GoalService.GoalView> list(@RequestParam(name = "student", required = false) Long student) {
        if (student != null) goals.advance(student);
        return goals.list(student, null).stream().map(goals::view).toList();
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
    public GoalService.GoalView create(@RequestBody GoalService.GoalInput body) {
        GoalService.GoalInput in = body;
        if (in.name() == null || in.name().isBlank()) throw bad("Brak nazwy celu");
        List<MaterialService.AreaInfo> tree = material.tree();
        MaterialService.AreaInfo area = tree.stream().filter(a -> a.id().equals(body.areaId())).findFirst()
            .orElseThrow(() -> bad("Nieznany obszar"));
        Set<String> areaSets = new HashSet<>();
        area.topics().forEach(t -> t.sets().forEach(s -> areaSets.add(s.id())));
        if (in.items() != null && !in.items().isEmpty()) {
            // cel z wybranych pytań (R-71): zestawy wynikają z pytań
            List<String> sets = in.items().stream().map(GoalService.ItemRef::setId).distinct().toList();
            in = new GoalService.GoalInput(in.areaId(), in.name(), sets, in.poolSize(), in.need(), in.targets(), in.dueDate(),
                in.sayTries(), in.studentId(), in.items(), in.queue());
        }
        if (in.setIds() == null || in.setIds().isEmpty()) throw bad("Wybierz co najmniej jeden zestaw");
        for (String s : in.setIds()) if (!areaSets.contains(s)) throw bad("Zestaw " + s + " nie należy do obszaru " + area.name());
        if (in.need() != null && (in.need() < 1 || in.need() > 20)) throw bad("Liczba powtórek: 1–20");
        if (in.sayTries() != null && (in.sayTries() < 0 || in.sayTries() > MAX_SAY)) throw bad("Próby wymowy: 0–" + MAX_SAY);
        if (in.poolSize() != null && in.poolSize() < 1) throw bad("Liczba pytań musi być dodatnia");
        long id = goals.create(students.require(in.studentId()), in);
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

    @PutMapping("/goals/{id}/move")
    public List<GoalService.GoalView> move(@PathVariable long id, @RequestBody Map<String, Integer> body) {
        GoalService.Goal g = find(id);
        goals.move(id, body.getOrDefault("dir", 0));
        return list(g.studentId());
    }

    public record CopyInput(Long studentId, Boolean queue) {}

    @PostMapping("/goals/{id}/copy")
    public GoalService.GoalView copy(@PathVariable long id, @RequestBody CopyInput in) {
        GoalService.Goal g = find(id);
        long newId = goals.copy(g, students.require(in.studentId()), Boolean.TRUE.equals(in.queue()));
        return goals.view(find(newId));
    }

    @PutMapping("/goals/{id}/say")
    public GoalService.GoalView say(@PathVariable long id, @RequestBody Map<String, Integer> body) {
        Integer n = body.get("sayTries");
        if (n == null || n < 0 || n > MAX_SAY) throw bad("Próby wymowy: 0–" + MAX_SAY);
        find(id);
        goals.setSayTries(id, n);
        return goals.view(find(id));
    }

    private GoalService.Goal find(long id) {
        return goals.list(null, null).stream().filter(g -> g.id() == id).findFirst()
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Nie ma celu " + id));
    }

    private static ResponseStatusException bad(String why) {
        return new ResponseStatusException(HttpStatus.BAD_REQUEST, why);
    }
}
