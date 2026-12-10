package pl.nauka.images;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.ResourceLoader;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Obrazki, do których odwołują się pytania, a których nie ma ani wśród wgranych przez rodzica, ani w aplikacji (R-43).
 * GET /api/obrazy/brakujace — admin: [{setId, setName, file, marker}], żeby rodzic mógł je wgrać albo poprawić znacznik.
 */
@RestController
public class MissingImages {

    /** [obraz plik], [ang kod] → ang/kod.svg, [flaga kod] → flagi/kod.svg (jak w apps/cwicz). */
    static final Pattern MARKER = Pattern.compile("\\[(obraz|ang|flaga) ([A-Za-z0-9][A-Za-z0-9._/-]*)\\]");

    public record Missing(String setId, String setName, String file, String marker) {}

    private final JdbcTemplate jdbc;
    private final ResourceLoader resources;
    private final Path uploads;
    private final String staticImages;

    public MissingImages(JdbcTemplate jdbc, ResourceLoader resources,
                         @Value("${nauka.images.dir}") String imagesDir,
                         @Value("${STATIC_DIR:file:/srv/static/}") String staticDir) {
        this.jdbc = jdbc;
        this.resources = resources;
        this.uploads = Path.of(imagesDir).toAbsolutePath().normalize();
        this.staticImages = (staticDir.endsWith("/") ? staticDir : staticDir + "/") + "apps/obrazy/";
    }

    /** Ścieżka pliku pod /obrazy/ dla znacznika. */
    static String file(String kind, String arg) {
        return switch (kind) {
            case "ang" -> "ang/" + arg + ".svg";
            case "flaga" -> "flagi/" + arg + ".svg";
            default -> arg;
        };
    }

    boolean exists(String file) {
        if (file.contains("..")) return false;
        Path p = uploads.resolve(file).normalize();
        if (p.startsWith(uploads) && Files.isRegularFile(p)) return true;
        return resources.getResource(staticImages + file).exists();
    }

    @GetMapping("/api/obrazy/brakujace")
    public List<Missing> missing() {
        List<Missing> out = new ArrayList<>();
        jdbc.query("SELECT id, name, source_text FROM item_set WHERE source_text IS NOT NULL ORDER BY id", rs -> {
            Set<String> seen = new LinkedHashSet<>();
            Matcher m = MARKER.matcher(rs.getString(3));
            while (m.find()) {
                String f = file(m.group(1), m.group(2));
                if (seen.add(f) && !exists(f)) out.add(new Missing(rs.getString(1), rs.getString(2), f, m.group()));
            }
        });
        return out;
    }
}
