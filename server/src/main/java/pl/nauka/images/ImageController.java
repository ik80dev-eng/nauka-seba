package pl.nauka.images;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.stream.Stream;

/**
 * Obrazki do pytań (R-43). Rodzic wgrywa plik, a w treści pytania wpisuje znacznik {@code [obraz nazwa.png]}.
 * Pliki leżą w katalogu IMAGES_DIR (w Dockerze: /data/obrazy, czyli w wolumenie z bazą) i są dostępne pod /obrazy/nazwa.
 * GET    /api/obrazy         — admin: lista wgranych
 * POST   /api/obrazy         — admin: wgranie (pole „file”; PNG, JPG, GIF, WEBP do 3 MB)
 * DELETE /api/obrazy/{name}  — admin: usunięcie
 * SVG nie przyjmujemy, bo może zawierać skrypt.
 */
@RestController
@RequestMapping("/api/obrazy")
public class ImageController {

    static final long MAX_BYTES = 3L * 1024 * 1024;
    private static final Map<String, byte[][]> MAGIC = Map.of(
        "png", new byte[][]{{(byte) 0x89, 'P', 'N', 'G'}},
        "jpg", new byte[][]{{(byte) 0xFF, (byte) 0xD8, (byte) 0xFF}},
        "gif", new byte[][]{{'G', 'I', 'F', '8'}},
        "webp", new byte[][]{{'R', 'I', 'F', 'F'}});

    public record ImageInfo(String name, long size, String url, String marker) {}

    private final Path dir;

    public ImageController(@Value("${nauka.images.dir}") String dir) {
        this.dir = Path.of(dir).toAbsolutePath().normalize();
    }

    @GetMapping
    public List<ImageInfo> list() throws IOException {
        if (!Files.isDirectory(dir)) return List.of();
        try (Stream<Path> files = Files.list(dir)) {
            return files.filter(Files::isRegularFile)
                .sorted(Comparator.comparing(Path::getFileName))
                .map(p -> info(p.getFileName().toString(), size(p))).toList();
        }
    }

    @PostMapping
    public ImageInfo upload(@RequestParam("file") MultipartFile file) throws IOException {
        if (file.isEmpty()) throw bad("Pusty plik");
        if (file.getSize() > MAX_BYTES) throw bad("Plik większy niż 3 MB");
        String original = file.getOriginalFilename() == null ? "obrazek" : file.getOriginalFilename();
        String ext = extension(original);
        if (ext.equals("jpeg")) ext = "jpg";
        if (!MAGIC.containsKey(ext)) throw bad("Dozwolone pliki: PNG, JPG, GIF, WEBP");
        byte[] head;
        try (InputStream in = file.getInputStream()) {
            head = in.readNBytes(12);
        }
        if (!matches(ext, head)) throw bad("To nie jest prawdziwy plik " + ext.toUpperCase(Locale.ROOT));
        Files.createDirectories(dir);
        String name = unique(slug(original.substring(0, original.length() - extension(original).length() - 1)), ext);
        Path target = dir.resolve(name).normalize();
        if (!target.startsWith(dir)) throw bad("Zła nazwa pliku");
        try (InputStream in = file.getInputStream()) {
            Files.copy(in, target);
        }
        return info(name, size(target));
    }

    @DeleteMapping("/{name}")
    public Map<String, Boolean> delete(@PathVariable String name) throws IOException {
        if (!name.matches("[a-z0-9][a-z0-9._-]*")) throw bad("Zła nazwa pliku");
        Path target = dir.resolve(name).normalize();
        if (!target.startsWith(dir)) throw bad("Zła nazwa pliku");
        return Map.of("deleted", Files.deleteIfExists(target));
    }

    private static boolean matches(String ext, byte[] head) {
        byte[] magic = MAGIC.get(ext)[0];
        if (head.length < magic.length || !Arrays.equals(Arrays.copyOf(head, magic.length), magic)) return false;
        return !ext.equals("webp") || (head.length >= 12 && head[8] == 'W' && head[9] == 'E' && head[10] == 'B' && head[11] == 'P');
    }

    /** „Mój Kot (1).PNG” → „moj-kot-1”. */
    static String slug(String base) {
        String s = java.text.Normalizer.normalize(base.toLowerCase(Locale.ROOT).replace('ł', 'l'), java.text.Normalizer.Form.NFD)
            .replaceAll("\\p{M}", "").replaceAll("[^a-z0-9]+", "-").replaceAll("^-+|-+$", "");
        if (s.length() > 60) s = s.substring(0, 60).replaceAll("-+$", "");
        return s.isEmpty() ? "obrazek" : s;
    }

    private String unique(String base, String ext) {
        String name = base + "." + ext;
        for (int i = 2; Files.exists(dir.resolve(name)); i++) name = base + "-" + i + "." + ext;
        return name;
    }

    private static String extension(String name) {
        int dot = name.lastIndexOf('.');
        return dot < 0 ? "" : name.substring(dot + 1).toLowerCase(Locale.ROOT);
    }

    private static long size(Path p) {
        try {
            return Files.size(p);
        } catch (IOException e) {
            return 0;
        }
    }

    private static ImageInfo info(String name, long size) {
        return new ImageInfo(name, size, "/obrazy/" + name, "[obraz " + name + "]");
    }

    private static ResponseStatusException bad(String why) {
        return new ResponseStatusException(HttpStatus.BAD_REQUEST, why);
    }
}
