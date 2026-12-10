package pl.nauka.difficulty;

import com.fasterxml.jackson.databind.JsonNode;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import pl.nauka.material.MaterialService;
import pl.nauka.material.SetParser;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Trudność pytań 1–100 (R-70). Podstawa to ocena Claude (seed/trudnosc.json albo PUT /api/sets/{id}/trudnosc);
 * pytanie bez oceny ma 50. Odpowiedzi wszystkich uczniów ją korygują: odsetek błędów zamieniony na skalę 1–100
 * waży tyle, ile odpowiedzi, a ocena tyle, co {@value #WAGA_OCENY} odpowiedzi — po kilku odpowiedziach liczy się
 * głównie ocena, po kilkudziesięciu głównie wyniki.
 */
@Service
public class DifficultyService {

    public static final int BEZ_OCENY = 50;
    public static final int WAGA_OCENY = 10;
    /** Pytanie odwrotne („cat → kot”) jest łatwiejsze od pytania z linijki („kot → cat”) — rozpoznać łatwiej niż przypomnieć. */
    public static final int ODWROTNE_LATWIEJSZE = 10;

    /** Pytanie z trudnością: ocena (null = brak), liczba odpowiedzi i błędów, trudność po korekcie. */
    public record Rated(String setId, String key, String question, Integer rating, int answers, int errors, int difficulty) {}

    /** Wybór pytań wg trudności: pytania z przedziału (od najłatwiejszych) i tematy, z których można wybierać. */
    public record Pick(List<Rated> items, List<MaterialService.TopicInfo> topics) {}

    /** Aplikacja, która ćwiczy pytania z materiału; tematy innych aplikacji (np. podzielność) mają pytania generowane. */
    /** Temat z tej aplikacji ma reguły zamiast pytań (R-70: nie bierze udziału w celu wg trudności). */
    public static final String APP_BEZ_PYTAN = "podzielnosc";

    /** Czy temat ma pytania do celu wg trudności: zwykłe (niegenerowane) zestawy, nie podzielność. */
    public static boolean hasQuestions(MaterialService.TopicInfo t) {
        return !APP_BEZ_PYTAN.equals(t.app()) && t.sets().stream().anyMatch(z -> !z.generated());
    }

    private final JdbcTemplate jdbc;
    private final MaterialService material;

    public DifficultyService(JdbcTemplate jdbc, MaterialService material) {
        this.jdbc = jdbc;
        this.material = material;
    }

    /**
     * Pytania obszaru o trudności od–do (włącznie), od najłatwiejszych. topicIds puste albo null = wszystkie tematy
     * obszaru z pytaniami (bez generowanych). Nieznany obszar albo temat spoza listy → IllegalArgumentException z opisem.
     */
    public Pick pick(String areaId, List<String> topicIds, int min, int max) {
        if (min < 1 || max > 100 || min > max) throw new IllegalArgumentException("Trudność: od 1 do 100, „od” nie większe niż „do”");
        MaterialService.AreaInfo area = material.tree().stream().filter(a -> a.id().equals(areaId)).findFirst()
            .orElseThrow(() -> new IllegalArgumentException("Nieznany obszar"));
        List<MaterialService.TopicInfo> all = area.topics().stream().filter(DifficultyService::hasQuestions).toList();
        List<MaterialService.TopicInfo> chosen = all;
        if (topicIds != null && !topicIds.isEmpty()) {
            for (String t : topicIds)
                if (all.stream().noneMatch(x -> x.id().equals(t))) throw new IllegalArgumentException("Temat " + t + " nie należy do obszaru " + area.name());
            chosen = all.stream().filter(t -> topicIds.contains(t.id())).toList();
        }
        List<String> sets = chosen.stream().flatMap(t -> t.sets().stream()).filter(z -> !z.generated()).map(MaterialService.SetInfo::id).toList();
        List<Rated> items = forSets(sets).stream().filter(r -> r.difficulty() >= min && r.difficulty() <= max)
            .sorted(Comparator.comparingInt(Rated::difficulty)).toList();
        return new Pick(items, all);
    }

    /** Trudność po korekcie wynikami: średnia ważona oceny i odsetka błędów (1 = zawsze dobrze, 100 = zawsze źle). */
    public static int effective(Integer rating, int answers, int errors) {
        int base = rating == null ? BEZ_OCENY : rating;
        if (answers <= 0) return base;
        double observed = 1 + 99.0 * errors / answers;
        return (int) Math.round((base * WAGA_OCENY + observed * answers) / (WAGA_OCENY + answers));
    }

    /** Pytania zestawów w kolejności z materiału, z trudnością. */
    public List<Rated> forSets(List<String> setIds) {
        List<Rated> out = new ArrayList<>();
        for (String setId : setIds) {
            out.addAll(jdbc.query(
                "SELECT i.item_key, i.question, d.difficulty, COALESCE(e.n, 0), COALESCE(e.bad, 0) FROM item i "
                    + "LEFT JOIN item_difficulty d ON d.set_id = i.set_id AND d.item_key = i.item_key "
                    + "LEFT JOIN (SELECT item_key, COUNT(*) n, SUM(CASE WHEN correct = 0 THEN 1 ELSE 0 END) bad FROM answer_event "
                    + "WHERE set_id = ? GROUP BY item_key) e ON e.item_key = i.item_key "
                    + "WHERE i.set_id = ? ORDER BY i.ord",
                (rs, n) -> {
                    Integer r = rs.getObject(3) == null ? null : rs.getInt(3);
                    return new Rated(setId, rs.getString(1), rs.getString(2), r, rs.getInt(4), rs.getInt(5),
                        effective(r, rs.getInt(4), rs.getInt(5)));
                },
                setId, setId));
        }
        return out;
    }

    /** Ocena rodzica albo Claude dla pytań zestawu: klucz pytania → 1–100 (nadpisuje poprzednią). */
    @Transactional
    public int rate(String setId, Map<String, Integer> byKey) {
        int n = 0;
        for (Map.Entry<String, Integer> e : byKey.entrySet()) {
            n += jdbc.update("INSERT INTO item_difficulty(set_id, item_key, difficulty) SELECT set_id, item_key, ? FROM item "
                    + "WHERE set_id = ? AND item_key = ? ON CONFLICT(set_id, item_key) DO UPDATE SET difficulty = excluded.difficulty",
                e.getValue(), setId, e.getKey());
        }
        return n;
    }

    /**
     * Oceny z seed/trudnosc.json: po jednej liczbie na linijkę zestawu z materials.json. Zapisuje tylko brakujące
     * (ocen z panelu nie nadpisuje), także dla zestawów, które rodzic już zmienił — liczy się klucz pytania.
     */
    @Transactional
    public int applySeed(JsonNode sets, JsonNode ratings) {
        int n = 0;
        for (JsonNode s : sets) {
            JsonNode r = ratings.path(s.path("id").asText());
            if (!r.isArray()) continue;
            Map<String, Integer> byKey = seedRatings(s.path("text").asText(), s.path("reverse").asBoolean(false), r);
            for (Map.Entry<String, Integer> e : byKey.entrySet()) {
                n += jdbc.update("INSERT OR IGNORE INTO item_difficulty(set_id, item_key, difficulty) SELECT set_id, item_key, ? FROM item "
                    + "WHERE set_id = ? AND item_key = ?", e.getValue(), s.path("id").asText(), e.getKey());
            }
        }
        return n;
    }

    /** Klucz pytania → ocena: linijki po kolei; pytanie odwrotne o {@value #ODWROTNE_LATWIEJSZE} łatwiejsze (najmniej 1). */
    static Map<String, Integer> seedRatings(String text, boolean reverse, JsonNode ratings) {
        Map<String, Integer> out = new LinkedHashMap<>();
        Iterator<JsonNode> it = ratings.iterator();
        Integer last = null;
        for (SetParser.Item i : SetParser.parse(text, reverse).items()) {
            if (!i.reversed()) {
                if (!it.hasNext()) break;
                last = it.next().asInt();
                out.putIfAbsent(i.key(), last);
            } else if (last != null) {
                out.putIfAbsent(i.key(), Math.max(1, last - ODWROTNE_LATWIEJSZE));
            }
        }
        return out;
    }
}
