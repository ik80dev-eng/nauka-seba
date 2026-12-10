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

    public record SetInfo(String id, String topicId, String name, boolean reverse, boolean generated, int version, int items) {}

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
                + "(SELECT COUNT(*) FROM item i WHERE i.set_id = s.id) AS n FROM item_set s ORDER BY s.sort, s.id",
            (rs, n) -> new SetInfo(rs.getString(1), rs.getString(2), rs.getString(3), rs.getInt(4) == 1,
                rs.getInt(5) == 1, rs.getInt(6), rs.getInt(7)));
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

    /** Nazwy aktywnych celów, które ćwiczą ten zestaw (wtedy zestawu nie usuwamy). */
    public List<String> activeGoalsUsing(String setId) {
        return jdbc.queryForList("SELECT name FROM goal WHERE status = 'aktywny' AND set_ids LIKE ? ORDER BY id",
            String.class, "%\"" + setId + "\"%");
    }

    /** Usunięcie zestawu z pytaniami i ich trudnością (R-71). Postęp ucznia i historia odpowiedzi zostają. */
    @org.springframework.transaction.annotation.Transactional
    public boolean deleteSet(String id) {
        jdbc.update("DELETE FROM item_difficulty WHERE set_id = ?", id);
        jdbc.update("DELETE FROM item WHERE set_id = ?", id);
        return jdbc.update("DELETE FROM item_set WHERE id = ?", id) > 0;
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

    /** Zapis zestawu z tekstu w formacie importu. Pytania o tym samym kluczu zachowują postęp ucznia. */
    @Transactional
    public SetParser.Result saveTextSet(String id, String topicId, String name, boolean reverse, String text, int sort) {
        SetParser.Result parsed = SetParser.parse(text, reverse);
        upsertSet(id, topicId, name, reverse, text, sort);
        replaceItems(id, parsed.items().stream()
            .map(i -> new ItemDto(i.key(), i.question(), i.answers(), i.wrong(), i.hint(), i.reversed())).toList());
        return parsed;
    }

    /** Zapis zestawu generowanego przez aplikację (np. cechy podzielności) — bez tekstu źródłowego. */
    @Transactional
    public void saveGeneratedSet(String id, String topicId, String name, List<ItemDto> items, int sort) {
        upsertSet(id, topicId, name, false, null, sort);
        replaceItems(id, items);
    }

    private void upsertSet(String id, String topicId, String name, boolean reverse, String text, int sort) {
        jdbc.update("INSERT INTO item_set(id, topic_id, name, reverse, source_text, version, sort, updated_at) VALUES (?, ?, ?, ?, ?, 1, ?, ?) "
                + "ON CONFLICT(id) DO UPDATE SET topic_id = excluded.topic_id, name = excluded.name, reverse = excluded.reverse, "
                + "source_text = excluded.source_text, version = item_set.version + 1, updated_at = excluded.updated_at",
            id, topicId, name, reverse ? 1 : 0, text, sort, Instant.now().toString());
    }

    private void replaceItems(String setId, List<ItemDto> items) {
        jdbc.update("DELETE FROM item WHERE set_id = ?", setId);
        Map<String, ItemDto> unique = new LinkedHashMap<>();
        items.forEach(i -> unique.putIfAbsent(i.key(), i));
        int ord = 0;
        for (ItemDto i : unique.values()) {
            jdbc.update("INSERT INTO item(set_id, item_key, ord, question, answers, wrong, hint, reversed) VALUES (?, ?, ?, ?, ?, ?, ?, ?)",
                setId, i.key(), ord++, i.question(), write(i.answers()), write(i.wrong()), i.hint() == null ? "" : i.hint(), i.reversed() ? 1 : 0);
        }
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
