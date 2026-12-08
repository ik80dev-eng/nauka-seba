package pl.nauka.tutorials;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Samouczki do Scratcha (R-61, R-62, R-65): kategorie, samouczki i ich pliki.
 * Opisy w bazie, pliki w katalogu TUTORIALS_DIR (w Dockerze /data/samouczki, w wolumenie obok bazy)
 * pod losową nazwą; oryginalna nazwa wraca przy pobieraniu.
 */
@Service
public class TutorialService {

    /** Rodzaj pliku samouczka. Rozwiązania uczeń nie widzi (R-61; po „zrobione” — R-63). */
    public static final String INSTRUKCJA = "instrukcja", START = "start", ROZWIAZANIE = "rozwiazanie";
    static final Set<String> KINDS = Set.of(INSTRUKCJA, START, ROZWIAZANIE);

    /** Dozwolone typy (R-65): rozszerzenie → typ MIME, limit, początek pliku. */
    record FileType(String mime, long maxBytes, boolean inline) {}

    static final long MB = 1024L * 1024;
    static final Map<String, FileType> TYPES = Map.of(
        "pdf", new FileType("application/pdf", 50 * MB, true),
        "png", new FileType("image/png", 10 * MB, true),
        "jpg", new FileType("image/jpeg", 10 * MB, true),
        "webp", new FileType("image/webp", 10 * MB, true),
        "gif", new FileType("image/gif", 10 * MB, true),
        "mp4", new FileType("video/mp4", 300 * MB, true),
        "sb3", new FileType("application/x.scratch.sb3", 50 * MB, false));

    public record TutFile(long id, long tutorialId, String kind, String name, String ext, String mime, long size, String url) {}

    public record Tutorial(long id, long categoryId, String title, String description, int level, int sort,
                           boolean hidden, boolean needsProject, String createdAt, List<TutFile> files) {}

    public record Category(long id, String name, String icon, int sort, boolean sequential, List<Tutorial> tutorials) {}

    public record CategoryInput(String name, String icon, Integer sort, Boolean sequential) {}

    public record TutorialInput(Long categoryId, String title, String description, Integer level, Integer sort,
                                Boolean hidden, Boolean needsProject) {}

    private final JdbcTemplate jdbc;
    private final Path dir;

    public TutorialService(JdbcTemplate jdbc, @Value("${nauka.tutorials.dir}") String dir) {
        this.jdbc = jdbc;
        this.dir = Path.of(dir).toAbsolutePath().normalize();
    }

    /* ---------- odczyt ---------- */

    /**
     * Wszystkie kategorie z samouczkami. forStudent: bez ukrytych samouczków, bez rozwiązań i bez pustych kategorii.
     */
    public List<Category> tree(boolean forStudent) {
        Map<Long, List<TutFile>> files = new LinkedHashMap<>();
        jdbc.query("SELECT id, tutorial_id, kind, name, ext, size FROM tut_file ORDER BY kind, id", rs -> {
            String kind = rs.getString(3);
            if (forStudent && ROZWIAZANIE.equals(kind)) return;
            TutFile f = file(rs.getLong(1), rs.getLong(2), kind, rs.getString(4), rs.getString(5), rs.getLong(6));
            files.computeIfAbsent(f.tutorialId(), k -> new ArrayList<>()).add(f);
        });
        Map<Long, List<Tutorial>> tuts = new LinkedHashMap<>();
        jdbc.query("SELECT id, category_id, title, description, level, sort, hidden, needs_project, created_at FROM tutorial "
                + "ORDER BY sort, id", rs -> {
            boolean hidden = rs.getInt(7) != 0;
            if (forStudent && hidden) return;
            long id = rs.getLong(1);
            Tutorial t = new Tutorial(id, rs.getLong(2), rs.getString(3), rs.getString(4), rs.getInt(5), rs.getInt(6),
                hidden, rs.getInt(8) != 0, rs.getString(9), files.getOrDefault(id, List.of()));
            tuts.computeIfAbsent(t.categoryId(), k -> new ArrayList<>()).add(t);
        });
        List<Category> out = new ArrayList<>();
        jdbc.query("SELECT id, name, icon, sort, sequential FROM tut_category ORDER BY sort, id", rs -> {
            List<Tutorial> list = tuts.getOrDefault(rs.getLong(1), List.of());
            if (forStudent && list.isEmpty()) return;
            out.add(new Category(rs.getLong(1), rs.getString(2), rs.getString(3), rs.getInt(4), rs.getInt(5) != 0, list));
        });
        return out;
    }

    /** Plik do pobrania; uczeń nie dostanie rozwiązania ani pliku ukrytego samouczka (404 — nie zdradzamy, że jest). */
    public Map.Entry<TutFile, Path> download(long fileId, boolean admin) {
        List<Object[]> rows = jdbc.query("SELECT f.id, f.tutorial_id, f.kind, f.name, f.ext, f.size, f.stored, t.hidden "
                + "FROM tut_file f JOIN tutorial t ON t.id = f.tutorial_id WHERE f.id = ?",
            (rs, i) -> new Object[]{file(rs.getLong(1), rs.getLong(2), rs.getString(3), rs.getString(4), rs.getString(5), rs.getLong(6)),
                rs.getString(7), rs.getInt(8) != 0}, fileId);
        if (rows.isEmpty()) throw notFound();
        TutFile f = (TutFile) rows.get(0)[0];
        if (!admin && ((Boolean) rows.get(0)[2] || ROZWIAZANIE.equals(f.kind()))) throw notFound();
        Path p = dir.resolve((String) rows.get(0)[1]).normalize();
        if (!p.startsWith(dir) || !Files.isRegularFile(p)) throw notFound();
        return Map.entry(f, p);
    }

    static FileType type(String ext) {
        return TYPES.get(ext);
    }

    /* ---------- kategorie ---------- */

    public long createCategory(CategoryInput in) {
        String name = required(in.name(), "Podaj nazwę kategorii");
        jdbc.update("INSERT INTO tut_category (name, icon, sort, sequential) VALUES (?, ?, ?, ?)",
            name, icon(in.icon()), in.sort() == null ? nextSort("tut_category", null) : in.sort(),
            in.sequential() == null || in.sequential() ? 1 : 0);
        return jdbc.queryForObject("SELECT last_insert_rowid()", Long.class);
    }

    public void updateCategory(long id, CategoryInput in) {
        exists("tut_category", id);
        if (in.name() != null) jdbc.update("UPDATE tut_category SET name = ? WHERE id = ?", required(in.name(), "Podaj nazwę kategorii"), id);
        if (in.icon() != null) jdbc.update("UPDATE tut_category SET icon = ? WHERE id = ?", icon(in.icon()), id);
        if (in.sort() != null) jdbc.update("UPDATE tut_category SET sort = ? WHERE id = ?", in.sort(), id);
        if (in.sequential() != null) jdbc.update("UPDATE tut_category SET sequential = ? WHERE id = ?", in.sequential() ? 1 : 0, id);
    }

    public void deleteCategory(long id) {
        exists("tut_category", id);
        Integer n = jdbc.queryForObject("SELECT COUNT(*) FROM tutorial WHERE category_id = ?", Integer.class, id);
        if (n != null && n > 0) throw bad("Kategoria ma samouczki — najpierw je usuń albo przenieś");
        jdbc.update("DELETE FROM tut_category WHERE id = ?", id);
    }

    /* ---------- samouczki ---------- */

    public long createTutorial(TutorialInput in) {
        if (in.categoryId() == null) throw bad("Wybierz kategorię");
        exists("tut_category", in.categoryId());
        jdbc.update("INSERT INTO tutorial (category_id, title, description, level, sort, hidden, needs_project, created_at) "
                + "VALUES (?, ?, ?, ?, ?, ?, ?, ?)",
            in.categoryId(), required(in.title(), "Podaj tytuł samouczka"), text(in.description()), level(in.level()),
            in.sort() == null ? nextSort("tutorial", in.categoryId()) : in.sort(),
            Boolean.TRUE.equals(in.hidden()) ? 1 : 0, Boolean.TRUE.equals(in.needsProject()) ? 1 : 0, Instant.now().toString());
        return jdbc.queryForObject("SELECT last_insert_rowid()", Long.class);
    }

    public void updateTutorial(long id, TutorialInput in) {
        exists("tutorial", id);
        if (in.categoryId() != null) { exists("tut_category", in.categoryId()); jdbc.update("UPDATE tutorial SET category_id = ? WHERE id = ?", in.categoryId(), id); }
        if (in.title() != null) jdbc.update("UPDATE tutorial SET title = ? WHERE id = ?", required(in.title(), "Podaj tytuł samouczka"), id);
        if (in.description() != null) jdbc.update("UPDATE tutorial SET description = ? WHERE id = ?", text(in.description()), id);
        if (in.level() != null) jdbc.update("UPDATE tutorial SET level = ? WHERE id = ?", level(in.level()), id);
        if (in.sort() != null) jdbc.update("UPDATE tutorial SET sort = ? WHERE id = ?", in.sort(), id);
        if (in.hidden() != null) jdbc.update("UPDATE tutorial SET hidden = ? WHERE id = ?", in.hidden() ? 1 : 0, id);
        if (in.needsProject() != null) jdbc.update("UPDATE tutorial SET needs_project = ? WHERE id = ?", in.needsProject() ? 1 : 0, id);
    }

    @Transactional
    public void deleteTutorial(long id) throws IOException {
        exists("tutorial", id);
        for (String stored : jdbc.queryForList("SELECT stored FROM tut_file WHERE tutorial_id = ?", String.class, id)) deleteStored(stored);
        jdbc.update("DELETE FROM tut_file WHERE tutorial_id = ?", id);
        jdbc.update("DELETE FROM tutorial WHERE id = ?", id);
    }

    /* ---------- pliki ---------- */

    public TutFile addFile(long tutorialId, String kind, MultipartFile file) throws IOException {
        exists("tutorial", tutorialId);
        if (kind == null || !KINDS.contains(kind)) throw bad("Rodzaj pliku: instrukcja, start albo rozwiazanie");
        if (file == null || file.isEmpty()) throw bad("Pusty plik");
        String original = file.getOriginalFilename() == null || file.getOriginalFilename().isBlank() ? "plik" : file.getOriginalFilename();
        original = Path.of(original.replace('\\', '/')).getFileName().toString();
        String ext = extension(original);
        if (ext.equals("jpeg")) ext = "jpg";
        FileType t = TYPES.get(ext);
        if (t == null) throw bad("Dozwolone pliki: PDF, PNG, JPG, WEBP, GIF, MP4, SB3");
        if (!kind.equals(INSTRUKCJA) && !ext.equals("sb3")) throw bad("Projekt startowy i rozwiązanie to pliki .sb3 ze Scratcha");
        if (file.getSize() > t.maxBytes()) throw bad("Plik " + ext.toUpperCase(Locale.ROOT) + " może mieć najwyżej " + (t.maxBytes() / MB) + " MB");
        byte[] head;
        try (InputStream in = file.getInputStream()) {
            head = in.readNBytes(12);
        }
        if (!looksLike(ext, head)) throw bad("To nie jest prawdziwy plik " + ext.toUpperCase(Locale.ROOT));
        Files.createDirectories(dir);
        String stored = tutorialId + "-" + UUID.randomUUID() + "." + ext;
        Path target = dir.resolve(stored).normalize();
        if (!target.startsWith(dir)) throw bad("Zła nazwa pliku");
        try (InputStream in = file.getInputStream()) {
            Files.copy(in, target);
        }
        long size = Files.size(target);
        jdbc.update("INSERT INTO tut_file (tutorial_id, kind, name, ext, size, stored, created_at) VALUES (?, ?, ?, ?, ?, ?, ?)",
            tutorialId, kind, original, ext, size, stored, Instant.now().toString());
        long id = jdbc.queryForObject("SELECT last_insert_rowid()", Long.class);
        return file(id, tutorialId, kind, original, ext, size);
    }

    public void deleteFile(long fileId) throws IOException {
        List<String> stored = jdbc.queryForList("SELECT stored FROM tut_file WHERE id = ?", String.class, fileId);
        if (stored.isEmpty()) throw notFound();
        deleteStored(stored.get(0));
        jdbc.update("DELETE FROM tut_file WHERE id = ?", fileId);
    }

    /** Sprawdzenie początku pliku, żeby pod .pdf nie przyszło coś innego (np. strona HTML). */
    static boolean looksLike(String ext, byte[] h) {
        return switch (ext) {
            case "pdf" -> starts(h, '%', 'P', 'D', 'F');
            case "sb3" -> starts(h, 'P', 'K', 3, 4);                       // ZIP
            case "png" -> starts(h, 0x89, 'P', 'N', 'G');
            case "jpg" -> starts(h, 0xFF, 0xD8, 0xFF);
            case "gif" -> starts(h, 'G', 'I', 'F', '8');
            case "webp" -> starts(h, 'R', 'I', 'F', 'F') && h.length >= 12 && h[8] == 'W' && h[9] == 'E' && h[10] == 'B' && h[11] == 'P';
            case "mp4" -> h.length >= 8 && h[4] == 'f' && h[5] == 't' && h[6] == 'y' && h[7] == 'p';
            default -> false;
        };
    }

    private static boolean starts(byte[] h, int... magic) {
        if (h.length < magic.length) return false;
        byte[] m = new byte[magic.length];
        for (int i = 0; i < magic.length; i++) m[i] = (byte) magic[i];
        return Arrays.equals(Arrays.copyOf(h, magic.length), m);
    }

    /* ---------- pomocnicze ---------- */

    private static TutFile file(long id, long tutorialId, String kind, String name, String ext, long size) {
        FileType t = TYPES.get(ext);
        return new TutFile(id, tutorialId, kind, name, ext, t == null ? "application/octet-stream" : t.mime(), size,
            "/api/samouczki/pliki/" + id);
    }

    private void deleteStored(String stored) throws IOException {
        Path p = dir.resolve(stored).normalize();
        if (p.startsWith(dir)) Files.deleteIfExists(p);
    }

    private int nextSort(String table, Long categoryId) {
        Integer max = categoryId == null
            ? jdbc.queryForObject("SELECT MAX(sort) FROM " + table, Integer.class)
            : jdbc.queryForObject("SELECT MAX(sort) FROM " + table + " WHERE category_id = ?", Integer.class, categoryId);
        return max == null ? 1 : max + 1;
    }

    private void exists(String table, long id) {
        Integer n = jdbc.queryForObject("SELECT COUNT(*) FROM " + table + " WHERE id = ?", Integer.class, id);
        if (n == null || n == 0) throw notFound();
    }

    private static String required(String v, String why) {
        if (v == null || v.isBlank()) throw bad(why);
        if (v.length() > 120) throw bad("Najwyżej 120 znaków");
        return v.trim();
    }

    private static String text(String v) {
        if (v == null) return "";
        if (v.length() > 5000) throw bad("Opis: najwyżej 5000 znaków");
        return v.strip();
    }

    private static String icon(String v) {
        if (v == null || v.isBlank()) return "📁";
        if (v.codePointCount(0, v.length()) > 4) throw bad("Ikonka: jedno emoji");
        return v.strip();
    }

    private static int level(Integer v) {
        if (v == null) return 1;
        if (v < 1 || v > 3) throw bad("Poziom: 1–3");
        return v;
    }

    private static String extension(String name) {
        int dot = name.lastIndexOf('.');
        return dot < 0 ? "" : name.substring(dot + 1).toLowerCase(Locale.ROOT);
    }

    static ResponseStatusException bad(String why) {
        return new ResponseStatusException(HttpStatus.BAD_REQUEST, why);
    }

    static ResponseStatusException notFound() {
        return new ResponseStatusException(HttpStatus.NOT_FOUND, "Nie ma takiego samouczka albo pliku");
    }
}
