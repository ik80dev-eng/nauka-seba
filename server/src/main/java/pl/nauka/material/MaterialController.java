package pl.nauka.material;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Map;

/**
 * Materiał. Odczyt publiczny w sieci domowej; zapis tylko administrator (SecurityConfig).
 * GET  /api/areas       — drzewo obszar → temat → zestaw
 * GET  /api/sets/{id}   — zestaw z pytaniami i tekstem źródłowym
 * PUT  /api/sets/{id}   — dodanie lub zmiana zestawu z tekstu w formacie importu
 * DELETE /api/sets/{id} — usunięcie zestawu (R-71)
 */
@RestController
@RequestMapping("/api")
public class MaterialController {

    public record SetInput(String topicId, String name, Boolean reverse, String text) {}

    public record SaveResult(MaterialService.SetInfo set, List<SetParser.LineError> errors) {}

    private final MaterialService material;

    public MaterialController(MaterialService material) {
        this.material = material;
    }

    @GetMapping("/areas")
    public List<MaterialService.AreaInfo> areas() {
        return material.tree();
    }

    @GetMapping("/sets/{id}")
    public MaterialService.SetDetail set(@PathVariable String id) {
        MaterialService.SetDetail d = material.detail(id);
        if (d == null) throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Nie ma zestawu " + id);
        return d;
    }

    @PutMapping("/sets/{id}")
    public SaveResult save(@PathVariable String id, @RequestBody SetInput in) {
        if (!id.matches("[a-z0-9-]{1,40}")) throw bad("Identyfikator zestawu: małe litery, cyfry, myślnik (do 40 znaków)");
        if (in.topicId() == null || !material.topicExists(in.topicId())) throw bad("Nieznany temat");
        if (in.name() == null || in.name().isBlank()) throw bad("Brak nazwy zestawu");
        MaterialService.SetInfo existing = material.setInfo(id);
        if (existing != null && existing.generated()) throw bad("Ten zestaw jest generowany przez aplikację i nie ma tekstu do edycji");
        SetParser.Result parsed = SetParser.parse(in.text(), Boolean.TRUE.equals(in.reverse()));
        if (parsed.items().isEmpty()) throw bad("Zestaw nie ma żadnego poprawnego pytania");
        int sort = existing == null ? 1000 : 0;
        material.saveTextSet(id, in.topicId(), in.name().trim(), Boolean.TRUE.equals(in.reverse()), in.text(), sort);
        return new SaveResult(material.setInfo(id), parsed.errors());
    }

    /**
     * R-71: usunięcie zestawu (tylko rodzic). Nie da się usunąć zestawu generowanego ani ćwiczonego w aktywnym celu.
     * Zestaw z materiału startowego wraca przy następnym starcie serwera (R-40).
     */
    @DeleteMapping("/sets/{id}")
    public Map<String, Boolean> delete(@PathVariable String id) {
        MaterialService.SetInfo existing = material.setInfo(id);
        if (existing == null) throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Nie ma zestawu " + id);
        if (existing.generated()) throw bad("Ten zestaw jest generowany przez aplikację i nie da się go usunąć");
        List<String> cele = material.activeGoalsUsing(id);
        if (!cele.isEmpty()) throw new ResponseStatusException(HttpStatus.CONFLICT, "Zestaw jest w aktywnym celu: " + String.join(", ", cele));
        return Map.of("deleted", material.deleteSet(id));
    }

    private static ResponseStatusException bad(String why) {
        return new ResponseStatusException(HttpStatus.BAD_REQUEST, why);
    }
}
