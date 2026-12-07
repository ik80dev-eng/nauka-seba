package pl.nauka.material;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Obszary, tematy, zestawy i pytania (A-02 punkty 1–2). */
@Service
public class MaterialService {

    /** origin: „repo” — z katalogu material/ w repozytorium (tylko do odczytu w panelu), „wlasny” — zestaw rodzica. */
    public record SetInfo(String id, String topicId, String name, boolean reverse, boolean generated, int version, int items,
                          String origin, String level, List<String> tags) {
        public boolean repo() { return "repo".equals(origin); }
    }

    /** Przeniesienie postępu przy zmianie treści: pytanie zmienione (stary → nowy), usunięte, dodane. */
    public record Moved(String from, String to) {}
    public record Migration(int kept, List<Moved> moved, List<String> removed, List<String> added, int progressLost) {}

    public record TopicInfo(String id, String name, String app, List<SetInfo> sets) {}

    public record AreaInfo(String id, String name, List<TopicInfo> topics) {}

    public record ItemDto(String key, String question, List<String> answers, List<String> wrong, String hint, boolean reversed) {}

    public record SetDetail(SetInfo set, String text, List<ItemDto> items) {}

    private static final TypeReference<List<String>> STRINGS = new TypeReference<>() {};

    private final JdbcTemplate jdbc;
    private final ObjectMapper mapper;

    public MaterialService(JdbcTemplate jdbc, ObjectMapper mapper) {
        this.jdbc = jdbc;
        this.mapper = mapper;
    }

    public List<AreaInfo> tree() {
        List<SetInfo> sets = jdbc.query(
            "SELECT s.id, s.topic_id, s.name, s.reverse, s.source_text IS NULL AS gen, s.version, "
                + "(SELECT COUNT(*) FROM item i WHERE i.set_id = s.id) AS n, s.origin, s.level, s.tags FROM item_set s ORDER BY s.sort, s.id",
            (rs, n) -> new SetInfo(rs.getString(1), rs.getString(2), rs.getString(3), rs.getInt(4) == 1,
                rs.getInt(5) == 1, rs.getInt(6), rs.getInt(7), rs.getString(8), rs.getString(9), readList(rs.getString(10))));
        Map<String, List<TopicInfo>> topicsByArea = new LinkedHashMap<>();
        jdbc.query("SELECT id, area_id, name, app FROM topic ORDER BY sort, id", rs -> {
            String topicId = rs.getString(1);
            List<SetInfo> own = sets.stream().filter(s -> s.topicId().equals(topicId)).toList();
            topicsByArea.computeIfAbsent(rs.getString(2), k -> new ArrayList<>())
                .add(new TopicInfo(topicId, rs.getString(3), rs.getString(4), own));
        });
        return jdbc.query("SELECT id, name FROM area ORDER BY sort, id",
            (rs, n) -> new AreaInfo(rs.getString(1), rs.getString(2), topicsByArea.getOrDefault(rs.getString(1), List.of())));
    }

    public SetInfo setInfo(String id) {
        return tree().stream().flatMap(a -> a.topics().stream()).flatMap(t -> t.sets().stream())
            .filter(s -> s.id().equals(id)).findFirst().orElse(null);
    }

    public SetDetail detail(String id) {
        SetInfo info = setInfo(id);
        if (info == null) return null;
        String text = jdbc.queryForObject("SELECT source_text FROM item_set WHERE id = ?", String.class, id);
        return new SetDetail(info, text, items(List.of(id)));
    }

    public List<ItemDto> items(List<String> setIds) {
        List<ItemDto> out = new ArrayList<>();
        for (String setId : setIds) {
            out.addAll(jdbc.query(
                "SELECT item_key, question, answers, wrong, hint, reversed FROM item WHERE set_id = ? ORDER BY ord",
                (rs, n) -> new ItemDto(rs.getString(1), rs.getString(2), readList(rs.getString(3)),
                    readList(rs.getString(4)), rs.getString(5), rs.getInt(6) == 1),
                setId));
        }
        return out;
    }

    public boolean topicExists(String topicId) {
        Integer n = jdbc.queryForObject("SELECT COUNT(*) FROM topic WHERE id = ?", Integer.class, topicId);
        return n != null && n > 0;
    }

    public void upsertArea(String id, String name, int sort) {
        jdbc.update("INSERT INTO area(id, name, sort) VALUES (?, ?, ?) ON CONFLICT(id) DO UPDATE SET name = excluded.name, sort = excluded.sort",
            id, name, sort);
    }

    public void upsertTopic(String id, String areaId, String name, String app, int sort) {
        jdbc.update("INSERT INTO topic(id, area_id, name, app, sort) VALUES (?, ?, ?, ?, ?) "
                + "ON CONFLICT(id) DO UPDATE SET area_id = excluded.area_id, name = excluded.name, app = excluded.app, sort = excluded.sort",
            id, areaId, name, app, sort);
    }

    /** Zapis zestawu z tekstu w formacie importu. Postęp ucznia przechodzi na zmienione pytania (R-69). */
    @Transactional
    public Migration saveTextSet(String id, String topicId, String name, boolean reverse, String text, int sort,
                                 String origin, String level, List<String> tags) {
        SetParser.Result parsed = SetParser.parse(text, reverse);
        upsertSet(id, topicId, name, reverse, text, sort, origin, level, tags);
        return replaceItems(id, toDtos(parsed));
    }

    /** Zapis zestawu generowanego (np. cechy podzielności) — bez tekstu źródłowego. */
    @Transactional
    public Migration saveGeneratedSet(String id, String topicId, String name, List<ItemDto> items, int sort, String origin) {
        upsertSet(id, topicId, name, false, null, sort, origin, null, List.of());
        return replaceItems(id, items);
    }

    /** Co się stanie z pytaniami i postępem, jeśli zestaw dostanie nowy tekst — bez zapisu (podgląd w panelu). */
    public Migration preview(String setId, String text, boolean reverse) {
        List<ItemDto> old = items(List.of(setId));
        List<ItemDto> neu = unique(toDtos(SetParser.parse(text, reverse)));
        return plan(setId, old, neu).migration();
    }

    public String sourceText(String id) {
        List<String> t = jdbc.queryForList("SELECT source_text FROM item_set WHERE id = ?", String.class, id);
        return t.isEmpty() ? null : t.get(0);
    }

    public void setOrigin(String id, String origin, String repoHash) {
        jdbc.update("UPDATE item_set SET origin = ?, repo_hash = ? WHERE id = ?", origin, repoHash, id);
    }

    public void deleteSet(String id) {
        jdbc.update("DELETE FROM item WHERE set_id = ?", id);
        jdbc.update("DELETE FROM item_set WHERE id = ?", id);
    }

    private static List<ItemDto> toDtos(SetParser.Result parsed) {
        return parsed.items().stream()
            .map(i -> new ItemDto(i.key(), i.question(), i.answers(), i.wrong(), i.hint(), i.reversed())).toList();
    }

    /** sort &lt; 0 — zostaw dotychczasową kolejność (nowy zestaw idzie na koniec). */
    private void upsertSet(String id, String topicId, String name, boolean reverse, String text, int sort,
                           String origin, String level, List<String> tags) {
        jdbc.update("INSERT INTO item_set(id, topic_id, name, reverse, source_text, version, sort, updated_at, origin, level, tags) "
                + "VALUES (?, ?, ?, ?, ?, 1, ?, ?, ?, ?, ?) "
                + "ON CONFLICT(id) DO UPDATE SET topic_id = excluded.topic_id, name = excluded.name, reverse = excluded.reverse, "
                + "source_text = excluded.source_text, version = item_set.version + 1, updated_at = excluded.updated_at, "
                + "sort = CASE WHEN excluded.sort < 0 THEN item_set.sort ELSE excluded.sort END, origin = excluded.origin, level = excluded.level, tags = excluded.tags",
            id, topicId, name, reverse ? 1 : 0, text, sort < 0 ? 1000 : sort, Instant.now().toString(), origin,
            level == null || level.isBlank() ? null : level.trim(), write(tags == null ? List.of() : tags));
    }

    private static List<ItemDto> unique(List<ItemDto> items) {
        Map<String, ItemDto> u = new LinkedHashMap<>();
        items.forEach(i -> u.putIfAbsent(i.key(), i));
        return new ArrayList<>(u.values());
    }

    private record Plan(Map<String, String> moves, Migration migration) {}

    /**
     * Dopasowanie starych pytań do nowych, żeby postęp nie przepadał przy poprawkach (R-69). Klucz pytania to
     * „pytanie→pierwsza odpowiedź”, więc każda poprawka literówki zmienia klucz. Kolejno: ten sam klucz; to samo pytanie
     * po ujednoliceniu (spacje, wielkość liter, interpunkcja na końcu); to samo pytanie z inną odpowiedzią; ta sama odpowiedź
     * i podobne pytanie (≥ 60% wspólnych znaków); to samo miejsce w zestawie i podobne pytanie (≥ 40%). Każde nowe pytanie
     * przejmuje postęp najwyżej jednego starego.
     */
    private Plan plan(String setId, List<ItemDto> old, List<ItemDto> neu) {
        Map<String, ItemDto> newByKey = new LinkedHashMap<>();
        neu.forEach(i -> newByKey.put(i.key(), i));
        java.util.Set<String> taken = new java.util.HashSet<>();
        Map<String, String> moves = new LinkedHashMap<>();
        List<ItemDto> rest = new ArrayList<>();
        int kept = 0;
        for (ItemDto o : old) {
            if (newByKey.containsKey(o.key())) { taken.add(o.key()); kept++; } else rest.add(o);
        }
        java.util.function.BiPredicate<ItemDto, ItemDto> sameDir = (o, n) -> o.reversed() == n.reversed();
        List<java.util.function.BiPredicate<ItemDto, ItemDto>> rules = List.of(
            (o, n) -> norm(o.question()).equals(norm(n.question())) && norm(first(o)).equals(norm(first(n))),
            (o, n) -> norm(o.question()).equals(norm(n.question())),
            (o, n) -> norm(first(o)).equals(norm(first(n))) && similar(o.question(), n.question()) >= 0.6,
            (o, n) -> old.indexOf(o) == neu.indexOf(n) && similar(o.question() + first(o), n.question() + first(n)) >= 0.4);
        for (var rule : rules) {
            for (java.util.Iterator<ItemDto> it = rest.iterator(); it.hasNext(); ) {
                ItemDto o = it.next();
                List<ItemDto> c = neu.stream().filter(n -> !taken.contains(n.key()) && sameDir.test(o, n) && rule.test(o, n)).toList();
                if (c.size() == 1) {
                    moves.put(o.key(), c.get(0).key());
                    taken.add(c.get(0).key());
                    it.remove();
                }
            }
        }
        List<Moved> moved = new ArrayList<>();
        Map<String, ItemDto> oldByKey = new LinkedHashMap<>();
        old.forEach(o -> oldByKey.put(o.key(), o));
        moves.forEach((a, b) -> moved.add(new Moved(label(oldByKey.get(a)), label(newByKey.get(b)))));
        List<String> removedKeys = rest.stream().map(ItemDto::key).toList();
        int lost = 0;
        for (String k : removedKeys) {
            Integer n = jdbc.queryForObject("SELECT COUNT(*) FROM progress WHERE set_id = ? AND item_key = ?", Integer.class, setId, k);
            lost += n == null ? 0 : n;
        }
        List<String> added = neu.stream().filter(n -> !taken.contains(n.key())).map(MaterialService::label).toList();
        return new Plan(moves, new Migration(kept, moved, rest.stream().map(MaterialService::label).toList(), added, lost));
    }

    private Migration replaceItems(String setId, List<ItemDto> items) {
        List<ItemDto> neu = unique(items);
        Plan plan = plan(setId, items(List.of(setId)), neu);
        jdbc.update("DELETE FROM item WHERE set_id = ?", setId);
        int ord = 0;
        for (ItemDto i : neu) {
            jdbc.update("INSERT INTO item(set_id, item_key, ord, question, answers, wrong, hint, reversed) VALUES (?, ?, ?, ?, ?, ?, ?, ?)",
                setId, i.key(), ord++, i.question(), write(i.answers()), write(i.wrong()), i.hint() == null ? "" : i.hint(), i.reversed() ? 1 : 0);
        }
        plan.moves().forEach((from, to) -> {
            for (String table : List.of("progress", "learned")) {
                jdbc.update("UPDATE OR IGNORE " + table + " SET item_key = ? WHERE set_id = ? AND item_key = ?", to, setId, from);
                jdbc.update("DELETE FROM " + table + " WHERE set_id = ? AND item_key = ?", setId, from);
            }
            jdbc.update("UPDATE answer_event SET item_key = ? WHERE set_id = ? AND item_key = ?", to, setId, from);
        });
        if (!plan.moves().isEmpty()) moveGoalItems(setId, plan.moves());
        return plan.migration();
    }

    /** Cele z wybranych pytań (R-71) trzymają klucze pytań — też idą za poprawką. */
    private void moveGoalItems(String setId, Map<String, String> moves) {
        TypeReference<List<Map<String, String>>> refs = new TypeReference<>() {};
        jdbc.query("SELECT id, item_keys FROM goal WHERE item_keys IS NOT NULL", rs -> {
            try {
                List<Map<String, String>> items = mapper.readValue(rs.getString(2), refs);
                boolean changed = false;
                for (Map<String, String> r : items) {
                    String to = setId.equals(r.get("setId")) ? moves.get(r.get("key")) : null;
                    if (to != null) { r.put("key", to); changed = true; }
                }
                if (changed) jdbc.update("UPDATE goal SET item_keys = ? WHERE id = ?", write(items), rs.getLong(1));
            } catch (JsonProcessingException ignored) { /* uszkodzony wpis — zostawiamy */ }
        });
    }

    private static String first(ItemDto i) {
        return i.answers().isEmpty() ? "" : i.answers().get(0);
    }

    private static String label(ItemDto i) {
        return i.question() + " → " + first(i);
    }

    static String norm(String s) {
        return s.toLowerCase(java.util.Locale.ROOT).replaceAll("\\s+", " ").replaceAll("[\\s.!?…]+$", "").trim();
    }

    /** Podobieństwo napisów 0…1 (1 − odległość edycyjna / dłuższy). */
    static double similar(String a, String b) {
        a = norm(a);
        b = norm(b);
        int max = Math.max(a.length(), b.length());
        if (max == 0) return 1;
        int[] prev = new int[b.length() + 1], cur = new int[b.length() + 1];
        for (int j = 0; j <= b.length(); j++) prev[j] = j;
        for (int i = 1; i <= a.length(); i++) {
            cur[0] = i;
            for (int j = 1; j <= b.length(); j++) {
                cur[j] = Math.min(Math.min(cur[j - 1] + 1, prev[j] + 1), prev[j - 1] + (a.charAt(i - 1) == b.charAt(j - 1) ? 0 : 1));
            }
            int[] t = prev; prev = cur; cur = t;
        }
        return 1.0 - (double) prev[b.length()] / max;
    }

    List<String> readList(String json) {
        try {
            return json == null ? List.of() : mapper.readValue(json, STRINGS);
        } catch (JsonProcessingException e) {
            return List.of();
        }
    }

    String write(Object value) {
        try {
            return mapper.writeValueAsString(value);
        } catch (JsonProcessingException e) {
            throw new IllegalStateException(e);
        }
    }
}
