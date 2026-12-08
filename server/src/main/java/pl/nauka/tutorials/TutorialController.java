package pl.nauka.tutorials;

import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;

/**
 * Samouczki do Scratcha (R-61, R-62, R-65).
 * Uczeń (bez logowania):
 *   GET  /api/samouczki                 — kategorie z widocznymi samouczkami (bez rozwiązań)
 *   GET  /api/samouczki/pliki/{id}      — pobranie / podgląd pliku (rozwiązania i ukryte: 404)
 * Rodzic (ADMIN):
 *   GET  /api/samouczki/wszystkie       — wszystko, z ukrytymi i rozwiązaniami
 *   POST/PUT/DELETE /api/samouczki/kategorie[/{id}]
 *   POST/PUT/DELETE /api/samouczki[/{id}]
 *   POST /api/samouczki/{id}/pliki      — wgranie (pola „kind”: instrukcja|start|rozwiazanie, „file”)
 *   DELETE /api/samouczki/pliki/{id}
 */
@RestController
@RequestMapping("/api/samouczki")
public class TutorialController {

    private final TutorialService service;

    public TutorialController(TutorialService service) {
        this.service = service;
    }

    @GetMapping
    public List<TutorialService.Category> forStudent() {
        return service.tree(true);
    }

    @GetMapping("/wszystkie")
    public List<TutorialService.Category> all() {
        return service.tree(false);
    }

    @GetMapping("/pliki/{id}")
    public ResponseEntity<Resource> download(@PathVariable long id) {
        Map.Entry<TutorialService.TutFile, Path> e = service.download(id, isAdmin());
        TutorialService.TutFile f = e.getKey();
        TutorialService.FileType t = TutorialService.type(f.ext());
        ContentDisposition cd = (t != null && t.inline() ? ContentDisposition.inline() : ContentDisposition.attachment())
            .filename(f.name(), StandardCharsets.UTF_8).build();
        // Resource: Spring sam obsłuży nagłówek Range (przewijanie filmów)
        return ResponseEntity.ok()
            .contentType(MediaType.parseMediaType(f.mime()))
            .header(HttpHeaders.CONTENT_DISPOSITION, cd.toString())
            .header("X-Content-Type-Options", "nosniff")
            .header(HttpHeaders.CACHE_CONTROL, "private, max-age=300")
            .body(new FileSystemResource(e.getValue()));
    }

    @PostMapping("/kategorie")
    public Map<String, Long> createCategory(@RequestBody TutorialService.CategoryInput in) {
        return Map.of("id", service.createCategory(in));
    }

    @PutMapping("/kategorie/{id}")
    public Map<String, Boolean> updateCategory(@PathVariable long id, @RequestBody TutorialService.CategoryInput in) {
        service.updateCategory(id, in);
        return Map.of("ok", true);
    }

    @DeleteMapping("/kategorie/{id}")
    public Map<String, Boolean> deleteCategory(@PathVariable long id) {
        service.deleteCategory(id);
        return Map.of("ok", true);
    }

    @PostMapping
    public Map<String, Long> createTutorial(@RequestBody TutorialService.TutorialInput in) {
        return Map.of("id", service.createTutorial(in));
    }

    @PutMapping("/{id}")
    public Map<String, Boolean> updateTutorial(@PathVariable long id, @RequestBody TutorialService.TutorialInput in) {
        service.updateTutorial(id, in);
        return Map.of("ok", true);
    }

    @DeleteMapping("/{id}")
    public Map<String, Boolean> deleteTutorial(@PathVariable long id) throws IOException {
        service.deleteTutorial(id);
        return Map.of("ok", true);
    }

    @PostMapping("/{id}/pliki")
    public TutorialService.TutFile upload(@PathVariable long id, @RequestParam("kind") String kind,
                                          @RequestParam("file") MultipartFile file) throws IOException {
        return service.addFile(id, kind, file);
    }

    @DeleteMapping("/pliki/{id}")
    public Map<String, Boolean> deleteFile(@PathVariable long id) throws IOException {
        service.deleteFile(id);
        return Map.of("ok", true);
    }

    private static boolean isAdmin() {
        Authentication a = SecurityContextHolder.getContext().getAuthentication();
        return a != null && a.getAuthorities().stream().anyMatch(g -> "ROLE_ADMIN".equals(g.getAuthority()));
    }
}
