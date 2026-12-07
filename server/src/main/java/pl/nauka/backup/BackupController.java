package pl.nauka.backup;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;
import pl.nauka.app.AppInfoController;

import java.io.IOException;
import java.io.InputStream;
import java.lang.management.ManagementFactory;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.SQLException;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Kopie zapasowe i stan serwera (R-54, R-55), tylko dla rodzica (SecurityConfig: /api/admin/**).
 * GET    /api/admin/backups              — lista kopii
 * POST   /api/admin/backups              — kopia teraz
 * GET    /api/admin/backups/{name}       — pobranie pliku kopii
 * DELETE /api/admin/backups/{name}       — usunięcie kopii
 * POST   /api/admin/backups/restore      — przywrócenie z wgranego pliku (pole „file”) albo z kopii na serwerze (parametr „name”)
 * GET    /api/admin/status               — wersja, czas pracy, baza, miejsce na dysku, ostatnia kopia
 */
@RestController
public class BackupController {

    private final BackupService backups;
    private final AppInfoController app;
    private final JdbcTemplate jdbc;
    private final Path dbPath;

    public BackupController(BackupService backups, AppInfoController app, JdbcTemplate jdbc,
                            @Value("${nauka.db.path}") String dbPath) {
        this.backups = backups;
        this.app = app;
        this.jdbc = jdbc;
        this.dbPath = Path.of(dbPath).toAbsolutePath().normalize();
    }

    @GetMapping("/api/admin/backups")
    public List<BackupService.BackupInfo> list() throws IOException {
        return backups.list();
    }

    @PostMapping("/api/admin/backups")
    public BackupService.BackupInfo create() throws IOException, SQLException {
        return backups.create("reczna");
    }

    @GetMapping("/api/admin/backups/{name}")
    public ResponseEntity<Resource> download(@PathVariable String name) {
        Path p = backups.file(name);
        if (p == null) throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Nie ma takiej kopii");
        return ResponseEntity.ok()
            .contentType(MediaType.APPLICATION_OCTET_STREAM)
            .header(HttpHeaders.CONTENT_DISPOSITION, ContentDisposition.attachment().filename("nauka-" + name).build().toString())
            .body(new FileSystemResource(p));
    }

    @DeleteMapping("/api/admin/backups/{name}")
    public Map<String, Object> delete(@PathVariable String name) throws IOException {
        if (!backups.delete(name)) throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Nie ma takiej kopii");
        return Map.of("deleted", name);
    }

    @PostMapping("/api/admin/backups/restore")
    public Map<String, Object> restore(@RequestParam(value = "file", required = false) MultipartFile file,
                                       @RequestParam(value = "name", required = false) String name) throws IOException, SQLException {
        BackupService.BackupInfo safety;
        try {
            if (file != null && !file.isEmpty()) {
                try (InputStream in = file.getInputStream()) {
                    safety = backups.restore(in);
                }
            } else {
                Path p = backups.file(name);
                if (p == null) throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Nie ma takiej kopii");
                try (InputStream in = Files.newInputStream(p)) {
                    safety = backups.restore(in);
                }
            }
        } catch (IllegalArgumentException e) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, e.getMessage());
        }
        return Map.of("restored", true, "safetyBackup", safety.name());
    }

    @GetMapping("/api/admin/status")
    public Map<String, Object> status() throws IOException {
        Map<String, Object> s = new LinkedHashMap<>();
        s.put("version", app.version());
        s.put("uptimeSeconds", ManagementFactory.getRuntimeMXBean().getUptime() / 1000);
        s.put("dbSize", Files.isRegularFile(dbPath) ? Files.size(dbPath) : null);
        Path store = Files.isDirectory(backups.dir()) ? backups.dir() : dbPath.getParent();
        s.put("diskFree", store != null && Files.exists(store) ? Files.getFileStore(store).getUsableSpace() : null);
        s.put("diskTotal", store != null && Files.exists(store) ? Files.getFileStore(store).getTotalSpace() : null);
        s.put("backupDir", backups.dir().toString());
        s.put("lastBackup", backups.latest());
        s.put("backups", backups.list().size());
        s.put("students", jdbc.queryForObject("SELECT COUNT(*) FROM student", Integer.class));
        s.put("answers", jdbc.queryForObject("SELECT COUNT(*) FROM answer_event", Integer.class));
        return s;
    }
}
