package pl.nauka.material;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.ArrayList;
import java.util.HexFormat;
import java.util.List;

/**
 * Materiał z repozytorium (R-68): katalog material/ wkładany do jara jako zasób „material/”.
 * struktura.json — obszary, tematy i kolejność zestawów; każdy zestaw w osobnym pliku
 * &lt;obszar&gt;/&lt;temat&gt;/&lt;zestaw&gt;.txt (nagłówek „# nazwa: …” i pytania) albo .json (zestaw generowany).
 */
@Component
public class MaterialFiles {

    public record FArea(String id, String name, List<FTopic> topics) {}
    public record FTopic(String id, String name, String app, List<FSet> sets) {}
    /** text — treść bez nagłówka (dla zestawów tekstowych); items — gotowe pytania zestawu generowanego, inaczej null. */
    public record FSet(String id, String name, boolean reverse, String level, List<String> tags, String text,
                       List<MaterialService.ItemDto> items, String hash) {
        public boolean generated() { return items != null; }
    }
    public record Header(String name, boolean reverse, String level, List<String> tags, String body) {}

    private final ObjectMapper mapper;
    private List<FArea> cache;

    public MaterialFiles(ObjectMapper mapper) {
        this.mapper = mapper;
    }

    public synchronized List<FArea> areas() {
        if (cache == null) cache = load();
        return cache;
    }

    public FSet set(String id) {
        for (FArea a : areas()) for (FTopic t : a.topics()) for (FSet s : t.sets()) if (s.id().equals(id)) return s;
        return null;
    }

    private List<FArea> load() {
        try {
            JsonNode root;
            try (InputStream in = new ClassPathResource("material/struktura.json").getInputStream()) {
                root = mapper.readTree(in);
            }
            List<FArea> out = new ArrayList<>();
            for (JsonNode a : root.path("areas")) {
                List<FTopic> topics = new ArrayList<>();
                for (JsonNode t : a.path("topics")) {
                    List<FSet> sets = new ArrayList<>();
                    for (JsonNode s : t.path("sets")) {
                        sets.add(readSet(a.path("id").asText() + "/" + t.path("id").asText() + "/" + s.asText(), s.asText()));
                    }
                    topics.add(new FTopic(t.path("id").asText(), t.path("name").asText(), t.path("app").asText("cwicz"), sets));
                }
                out.add(new FArea(a.path("id").asText(), a.path("name").asText(), topics));
            }
            return out;
        } catch (IOException e) {
            throw new IllegalStateException("Nie mogę wczytać materiału (material/struktura.json)", e);
        }
    }

    private FSet readSet(String path, String id) throws IOException {
        ClassPathResource txt = new ClassPathResource("material/" + path + ".txt");
        if (txt.exists()) {
            String raw = read(txt);
            Header h = header(raw, id);
            return new FSet(id, h.name(), h.reverse(), h.level(), h.tags(), h.body(), null, hash(raw));
        }
        ClassPathResource js = new ClassPathResource("material/" + path + ".json");
        if (!js.exists()) throw new IllegalStateException("Brak pliku zestawu material/" + path + ".txt");
        String raw = read(js);
        JsonNode g = mapper.readTree(raw);
        List<MaterialService.ItemDto> items = new ArrayList<>();
        for (JsonNode i : g.path("items")) {
            items.add(new MaterialService.ItemDto(i.path("key").asText(), i.path("question").asText(),
                texts(i.path("answers")), texts(i.path("wrong")), i.path("hint").asText(""), false));
        }
        return new FSet(id, g.path("name").asText(id), false, null, List.of(), null, items, hash(raw));
    }

    /** Nagłówek pliku zestawu: linijki „# klucz: wartość” na samym początku; reszta to pytania. */
    public static Header header(String raw, String fallbackName) {
        String name = fallbackName, level = null;
        boolean reverse = false;
        List<String> tags = new ArrayList<>();
        String[] lines = raw.replace("\r", "").split("\n", -1);
        java.util.regex.Pattern hp = java.util.regex.Pattern.compile("^#\\s*(nazwa|w-obie-strony|poziom|tagi)\\s*:(.*)$");
        int i = 0;
        for (; i < lines.length; i++) {
            java.util.regex.Matcher m = hp.matcher(lines[i]);
            if (!m.matches()) break;
            String val = m.group(2).trim();
            switch (m.group(1)) {
                case "nazwa" -> name = val;
                case "w-obie-strony" -> reverse = val.equalsIgnoreCase("tak");
                case "poziom" -> level = val.isEmpty() ? null : val;
                default -> { for (String t : val.split(",")) if (!t.isBlank()) tags.add(t.trim()); }
            }
        }
        StringBuilder body = new StringBuilder();
        for (int j = i; j < lines.length; j++) body.append(lines[j]).append(j < lines.length - 1 ? "\n" : "");
        return new Header(name, reverse, level, tags, body.toString().strip());
    }

    /** Plik zestawu z nagłówkiem — do eksportu i podglądu (odwrotność {@link #header}). */
    public static String withHeader(String name, boolean reverse, String level, List<String> tags, String body) {
        StringBuilder s = new StringBuilder("# nazwa: ").append(name).append('\n');
        if (reverse) s.append("# w-obie-strony: tak\n");
        if (level != null && !level.isBlank()) s.append("# poziom: ").append(level).append('\n');
        if (tags != null && !tags.isEmpty()) s.append("# tagi: ").append(String.join(", ", tags)).append('\n');
        return s.append(body == null ? "" : body.strip()).append('\n').toString();
    }

    public static String hash(String s) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(s.getBytes(StandardCharsets.UTF_8))).substring(0, 16);
        } catch (Exception e) {
            throw new IllegalStateException(e);
        }
    }

    private static String read(ClassPathResource r) throws IOException {
        try (InputStream in = r.getInputStream()) {
            return new String(in.readAllBytes(), StandardCharsets.UTF_8);
        }
    }

    private static List<String> texts(JsonNode array) {
        List<String> out = new ArrayList<>();
        array.forEach(n -> out.add(n.asText()));
        return out;
    }
}
