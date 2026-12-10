package pl.nauka.difficulty;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;
import pl.nauka.material.MaterialService;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;

/**
 * Trudność pytań (R-70), tylko rodzic:
 * GET /api/trudnosc?area=angielski&topics=slowka,czasowniki&min=1&max=10 — podgląd: ile pytań pasuje, w których tematach, przykłady
 * GET /api/trudnosc/zestaw/{id} — pytania zestawu z oceną, liczbą odpowiedzi i trudnością po korekcie
 * PUT /api/sets/{id}/trudnosc — ocena pytań zestawu: {"klucz pytania": 1–100}
 */
@RestController
@RequestMapping("/api")
public class DifficultyController {

    public record Example(String question, int difficulty, String setId) {}

    public record TopicCount(String id, String name, int count) {}

    public record Preview(int count, int unrated, List<TopicCount> topics, List<Example> examples) {}

    private final DifficultyService difficulty;
    private final MaterialService material;

    public DifficultyController(DifficultyService difficulty, MaterialService material) {
        this.difficulty = difficulty;
        this.material = material;
    }

    @GetMapping("/trudnosc")
    public Preview preview(@RequestParam String area, @RequestParam(required = false) String topics,
                           @RequestParam(defaultValue = "1") int min, @RequestParam(defaultValue = "100") int max) {
        List<String> ids = topics == null || topics.isBlank() ? List.of() : Arrays.stream(topics.split(",")).map(String::trim).toList();
        DifficultyService.Pick p;
        try {
            p = difficulty.pick(area, ids, min, max);
        } catch (IllegalArgumentException e) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, e.getMessage());
        }
        List<TopicCount> counts = new ArrayList<>();
        for (MaterialService.TopicInfo t : p.topics()) {
            List<String> sets = t.sets().stream().map(MaterialService.SetInfo::id).toList();
            counts.add(new TopicCount(t.id(), t.name(), (int) p.items().stream().filter(r -> sets.contains(r.setId())).count()));
        }
        // przykłady z całego przedziału: najłatwiejsze, środkowe, najtrudniejsze
        List<Example> ex = new ArrayList<>();
        int n = p.items().size(), k = Math.min(6, n);
        for (int i = 0; i < k; i++) {
            DifficultyService.Rated r = p.items().get(k == 1 ? 0 : (int) Math.round(i * (n - 1) / (double) (k - 1)));
            ex.add(new Example(r.question(), r.difficulty(), r.setId()));
        }
        return new Preview(n, (int) p.items().stream().filter(r -> r.rating() == null).count(), counts, ex);
    }

    @GetMapping("/trudnosc/zestaw/{id}")
    public List<DifficultyService.Rated> set(@PathVariable String id) {
        if (material.setInfo(id) == null) throw new ResponseStatusException(HttpStatus.NOT_FOUND);
        return difficulty.forSets(List.of(id));
    }

    @PutMapping("/sets/{id}/trudnosc")
    public Map<String, Integer> rate(@PathVariable String id, @RequestBody Map<String, Integer> byKey) {
        if (material.setInfo(id) == null) throw new ResponseStatusException(HttpStatus.NOT_FOUND);
        for (Integer v : byKey.values())
            if (v == null || v < 1 || v > 100) throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Trudność: 1–100");
        return Map.of("updated", difficulty.rate(id, byKey));
    }
}
