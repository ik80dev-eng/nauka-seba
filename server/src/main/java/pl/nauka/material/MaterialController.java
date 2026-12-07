package pl.nauka.material;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.jdbc.core.JdbcTemplate;

import java.util.ArrayList;
import java.util.List;

/**
 * Materiał. Odczyt publiczny w sieci domowej; zapis tylko administrator (SecurityConfig).
 * GET    /api/areas                — drzewo obszar → temat → zestaw
 * GET    /api/sets/{id}            — zestaw z pytaniami i tekstem źródłowym
 * PUT    /api/sets/{id}            — zestaw własny: dodanie lub zmiana (zestawy z repozytorium tylko do odczytu, R-68)
 * POST   /api/sets/{id}/preview    — co zmiana tekstu zrobi z pytaniami i postępem (R-69)
 * POST   /api/sets/{id}/copy       — własna kopia zestawu (np. z repozytorium) do przerobienia
 * DELETE /api/sets/{id}            — usunięcie zestawu własnego, którego nie ma w żadnym celu
 * GET    /api/material/items       — biblioteka: wszystkie pytania z opisem i problemami do poprawy (R-74, R-75)
 * GET    /api/material/export      — zestawy własne do pliku (kopia, przeniesienie do repozytorium)
 * POST   /api/material/import      — wczytanie takiego pliku
 */
@RestController
@RequestMapping("/api")
public class MaterialController {

    public record SetInput(String topicId, String name, Boolean reverse, String text, String level, List<String> tags) {}

    public record SaveResult(MaterialService.SetInfo set, List<SetParser.LineError> errors, MaterialService.Migration migration) {}

    public record PreviewInput(String text, Boolean reverse) {}

    public record Preview(int items, List<SetParser.LineError> errors, MaterialService.Migration migration) {}

    public record CopyInput(String id, String name) {}

    /** Zestaw w pliku eksportu; file — gotowy plik do katalogu material/ (z nagłówkiem). */
    public record ExportSet(String id, String area, String topic, String name, boolean reverse, String level, List<String> tags,
                            String text, String file) {}

    public record Export(String format, List<ExportSet> sets) {}

    public record ImportResult(List<String> saved, List<String> skipped) {}

    private final MaterialService material;
    private final JdbcTemplate jdbc;
    private final LibraryService library;

    public MaterialController(MaterialService material, JdbcTemplate jdbc, LibraryService library) {
        this.material = material;
        this.jdbc = jdbc;
        this.library = library;
    }

    @GetMapping("/material/items")
    public LibraryService.Library library() {
        return library.library();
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
        checkId(id);
        if (in.topicId() == null || !material.topicExists(in.topicId())) throw bad("Nieznany temat");
        if (in.name() == null || in.name().isBlank()) throw bad("Brak nazwy zestawu");
        MaterialService.SetInfo existing = material.setInfo(id);
        if (existing != null && existing.repo()) {
            throw bad("Ten zestaw pochodzi z repozytorium (katalog material/) — zrób własną kopię albo zmień plik w repozytorium");
        }
        if (existing != null && existing.generated()) throw bad("Ten zestaw jest generowany przez aplikację i nie ma tekstu do edycji");
        SetParser.Result parsed = SetParser.parse(in.text(), Boolean.TRUE.equals(in.reverse()));
        if (parsed.items().isEmpty()) throw bad("Zestaw nie ma żadnego poprawnego pytania");
        MaterialService.Migration m = material.saveTextSet(id, in.topicId(), in.name().trim(), Boolean.TRUE.equals(in.reverse()),
            in.text(), -1, "wlasny", in.level(), cleanTags(in.tags()));
        return new SaveResult(material.setInfo(id), parsed.errors(), m);
    }

    @PostMapping("/sets/{id}/preview")
    public Preview preview(@PathVariable String id, @RequestBody PreviewInput in) {
        SetParser.Result parsed = SetParser.parse(in.text(), Boolean.TRUE.equals(in.reverse()));
        return new Preview(parsed.items().size(), parsed.errors(), material.preview(id, in.text(), Boolean.TRUE.equals(in.reverse())));
    }

    @PostMapping("/sets/{id}/copy")
    public MaterialService.SetInfo copy(@PathVariable String id, @RequestBody(required = false) CopyInput in) {
        MaterialService.SetDetail src = set(id);
        if (src.text() == null) throw bad("Zestawu generowanego nie da się skopiować do edycji");
        String newId = in != null && in.id() != null && !in.id().isBlank() ? in.id().trim() : freeId(id);
        checkId(newId);
        if (material.setInfo(newId) != null) throw bad("Zestaw " + newId + " już jest");
        String name = in != null && in.name() != null && !in.name().isBlank() ? in.name().trim() : src.set().name() + " (moja wersja)";
        material.saveTextSet(newId, src.set().topicId(), name, src.set().reverse(), src.text(), -1, "wlasny", src.set().level(), src.set().tags());
        return material.setInfo(newId);
    }

    @DeleteMapping("/sets/{id}")
    public void delete(@PathVariable String id) {
        MaterialService.SetInfo s = material.setInfo(id);
        if (s == null) throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Nie ma zestawu " + id);
        if (s.repo()) throw bad("Zestaw z repozytorium usuwa się w repozytorium");
        Integer goals = jdbc.queryForObject("SELECT COUNT(*) FROM goal WHERE set_ids LIKE ?", Integer.class, "%\"" + id + "\"%");
        if (goals != null && goals > 0) throw bad("Zestaw jest w celu ucznia — najpierw usuń go z celów");
        material.deleteSet(id);
    }

    @GetMapping("/material/export")
    public Export export() {
        List<ExportSet> out = new ArrayList<>();
        for (MaterialService.AreaInfo a : material.tree()) {
            for (MaterialService.TopicInfo t : a.topics()) {
                for (MaterialService.SetInfo s : t.sets()) {
                    if (s.repo() || s.generated()) continue;
                    String text = material.sourceText(s.id());
                    out.add(new ExportSet(s.id(), a.id(), t.id(), s.name(), s.reverse(), s.level(), s.tags(), text,
                        MaterialFiles.withHeader(s.name(), s.reverse(), s.level(), s.tags(), text)));
                }
            }
        }
        return new Export("nauka-zestawy-1", out);
    }

    @PostMapping("/material/import")
    public ImportResult importSets(@RequestBody Export in) {
        if (in == null || in.sets() == null) throw bad("Pusty plik");
        List<String> saved = new ArrayList<>(), skipped = new ArrayList<>();
        for (ExportSet s : in.sets()) {
            String text = s.text() != null ? s.text() : s.file() != null ? MaterialFiles.header(s.file(), s.id()).body() : null;
            MaterialService.SetInfo existing = s.id() == null ? null : material.setInfo(s.id());
            if (s.id() == null || !s.id().matches("[a-z0-9-]{1,40}") || text == null || !material.topicExists(s.topic())
                || (existing != null && (existing.repo() || existing.generated())) || SetParser.parse(text, s.reverse()).items().isEmpty()) {
                skipped.add(String.valueOf(s.id()));
                continue;
            }
            material.saveTextSet(s.id(), s.topic(), s.name() == null || s.name().isBlank() ? s.id() : s.name().trim(), s.reverse(), text,
                -1, "wlasny", s.level(), cleanTags(s.tags()));
            saved.add(s.id());
        }
        return new ImportResult(saved, skipped);
    }

    private String freeId(String id) {
        String base = (id.length() > 34 ? id.substring(0, 34) : id) + "-moj";
        String c = base;
        for (int i = 2; material.setInfo(c) != null; i++) c = base + i;
        return c;
    }

    private static List<String> cleanTags(List<String> tags) {
        return tags == null ? List.of() : tags.stream().filter(t -> t != null && !t.isBlank()).map(String::trim).distinct().toList();
    }

    private static void checkId(String id) {
        if (!id.matches("[a-z0-9-]{1,40}")) throw bad("Identyfikator zestawu: małe litery, cyfry, myślnik (do 40 znaków)");
    }

    private static ResponseStatusException bad(String why) {
        return new ResponseStatusException(HttpStatus.BAD_REQUEST, why);
    }
}
