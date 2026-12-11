package pl.nauka.material;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import pl.nauka.difficulty.DifficultyService;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.io.ClassPathResource;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

import java.io.InputStream;
import java.util.ArrayList;
import java.util.List;

/**
 * Przy starcie wczytuje materiał startowy (seed/materials.json): angielski, he/she/it, tabliczka, podzielność,
 * zamiana jednostek, data i czas, kierunki świata — tylko obszary, tematy i zestawy, których w bazie jeszcze nie ma,
 * więc nowe tematy trafiają też do istniejącej bazy. Tworzy konto ucznia. Istniejących danych nie nadpisuje.
 */
@Component
public class SeedLoader implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(SeedLoader.class);

    private final JdbcTemplate jdbc;
    private final MaterialService material;
    private final ObjectMapper mapper;
    private final DifficultyService difficulty;

    public SeedLoader(JdbcTemplate jdbc, MaterialService material, ObjectMapper mapper, DifficultyService difficulty) {
        this.jdbc = jdbc;
        this.material = material;
        this.mapper = mapper;
        this.difficulty = difficulty;
    }

    @Override
    public void run(ApplicationArguments args) throws Exception {
        migrate();
        Integer students = jdbc.queryForObject("SELECT COUNT(*) FROM student", Integer.class);
        if (students == null || students == 0) {
            jdbc.update("INSERT INTO student(id, name) VALUES (1, 'Uczeń')");
        }
        JsonNode root;
        try (InputStream in = new ClassPathResource("seed/materials.json").getInputStream()) {
            root = mapper.readTree(in);
        }
        // Brakujące obszary, tematy i zestawy: pusta baza dostaje cały materiał, istniejąca — nowe tematy z kolejnych wersji.
        // Zestaw startowy, którego rodzic nie zmieniał, dostaje nową treść z nowej wersji aplikacji (R-75, np. diagramy
        // w wyjaśnieniach); zmian rodzica nie nadpisujemy.
        int sort = 0;
        for (JsonNode a : root.path("areas")) {
            if (!exists("area", a.path("id").asText())) material.upsertArea(a.path("id").asText(), a.path("name").asText(), sort);
            sort++;
        }
        sort = 0;
        for (JsonNode t : root.path("topics")) {
            if (!exists("topic", t.path("id").asText())) {
                material.upsertTopic(t.path("id").asText(), t.path("area").asText(), t.path("name").asText(), t.path("app").asText(), sort);
            }
            sort++;
        }
        sort = 0;
        int sets = 0, updated = 0;
        for (JsonNode s : root.path("sets")) {
            String id = s.path("id").asText();
            if (!exists("item_set", id)) {
                SetParser.Result r = material.saveTextSet(id, s.path("topic").asText(), s.path("name").asText(),
                    s.path("reverse").asBoolean(false), s.path("text").asText(), sort);
                jdbc.update("UPDATE item_set SET seed_text = source_text WHERE id = ?", id);
                if (!r.errors().isEmpty()) log.warn("Zestaw {}: {} błędnych linii", id, r.errors().size());
                sets++;
            } else if (refresh(id, s.path("topic").asText(), s.path("name").asText(), s.path("reverse").asBoolean(false), s.path("text").asText(), sort)) {
                updated++;
            }
            sort++;
        }
        for (JsonNode g : root.path("generated")) {
            String id = g.path("id").asText();
            if (!exists("item_set", id)) {
                List<MaterialService.ItemDto> items = new ArrayList<>();
                for (JsonNode i : g.path("items")) {
                    items.add(new MaterialService.ItemDto(i.path("key").asText(), i.path("question").asText(),
                        texts(i.path("answers")), texts(i.path("wrong")), i.path("hint").asText(""), false));
                }
                material.saveGeneratedSet(id, g.path("topic").asText(), g.path("name").asText(), items, sort);
                sets++;
            }
            sort++;
        }
        if (sets > 0) log.info("Wczytano materiał startowy: {} zestawów", sets);
        if (updated > 0) log.info("Materiał startowy: zaktualizowano {} zestawów (niezmienianych przez rodzica)", updated);
        // R-70: oceny trudności pytań (tylko brakujące, także w istniejącej bazie)
        try (InputStream in = new ClassPathResource("seed/trudnosc.json").getInputStream()) {
            int n = difficulty.applySeed(root.path("sets"), mapper.readTree(in));
            if (n > 0) log.info("Trudność pytań: dodano {} ocen", n);
        }
    }

    /**
     * R-75: aktualizacja zestawu startowego, gdy nowa wersja aplikacji zmieniła jego treść, a rodzic go nie zmieniał
     * (source_text == seed_text, czyli wciąż tekst wczytany z materiału startowego). Klucze pytań bez zmian → postęp zostaje.
     * @return czy zaktualizowano
     */
    public boolean refresh(String id, String topicId, String name, boolean reverse, String text, int sort) {
        List<String[]> row = jdbc.query("SELECT source_text, seed_text FROM item_set WHERE id = ?",
            (rs, n) -> new String[]{rs.getString(1), rs.getString(2)}, id);
        if (row.isEmpty()) return false;
        String source = row.get(0)[0], seed = row.get(0)[1];
        if (seed == null || source == null || !seed.equals(source) || text.equals(source)) return false;
        material.saveTextSet(id, topicId, name, reverse, text, sort);
        jdbc.update("UPDATE item_set SET seed_text = source_text WHERE id = ?", id);
        return true;
    }

    private boolean exists(String table, String id) {
        Integer n = jdbc.queryForObject("SELECT COUNT(*) FROM " + table + " WHERE id = ?", Integer.class, id);
        return n != null && n > 0;
    }

    /** Kolumny dodane po pierwszym wydaniu: schema.sql tworzy tylko nowe tabele, więc istniejącą bazę uzupełniamy tutaj. */
    private void migrate() {
        List<String> studentCols = jdbc.query("PRAGMA table_info(student)", (rs, n) -> rs.getString("name"));
        if (!studentCols.contains("theme")) {
            jdbc.execute("ALTER TABLE student ADD COLUMN theme TEXT NOT NULL DEFAULT 'zwykly'");
            // R-79: motyw klocki i bloki był dla Sebastiana — zostaje tylko u niego
            jdbc.update("UPDATE student SET theme = 'klocki' WHERE lower(name) LIKE 'seb%'");
            log.info("Baza: dodano kolumnę student.theme");
        }
        List<String> setCols = jdbc.query("PRAGMA table_info(item_set)", (rs, n) -> rs.getString("name"));
        if (!setCols.contains("seed_text")) {
            jdbc.execute("ALTER TABLE item_set ADD COLUMN seed_text TEXT");
            // zestaw nigdy nie zmieniany (wersja 1) = wciąż treść z materiału startowego
            jdbc.update("UPDATE item_set SET seed_text = source_text WHERE version = 1 AND source_text IS NOT NULL");
            log.info("Baza: dodano kolumnę item_set.seed_text");
        }
        List<String> cols = jdbc.query("PRAGMA table_info(goal)", (rs, n) -> rs.getString("name"));
        if (!cols.contains("say_tries")) {
            jdbc.execute("ALTER TABLE goal ADD COLUMN say_tries INTEGER NOT NULL DEFAULT 0");
            log.info("Baza: dodano kolumnę goal.say_tries");
        }
        if (!cols.contains("mastered_level")) {
            jdbc.execute("ALTER TABLE goal ADD COLUMN mastered_level INTEGER NOT NULL DEFAULT 3");
            log.info("Baza: dodano kolumnę goal.mastered_level");
        }
        if (!cols.contains("learn_first")) {
            jdbc.execute("ALTER TABLE goal ADD COLUMN learn_first INTEGER NOT NULL DEFAULT 1");
            log.info("Baza: dodano kolumnę goal.learn_first");
        }
        if (!cols.contains("options")) {
            jdbc.execute("ALTER TABLE goal ADD COLUMN options TEXT NOT NULL DEFAULT '{}'");
            log.info("Baza: dodano kolumnę goal.options");
        }
        for (String c : new String[]{"selection", "pool_keys"}) {   // R-70: cel wg trudności
            if (!cols.contains(c)) {
                jdbc.execute("ALTER TABLE goal ADD COLUMN " + c + " TEXT");
                log.info("Baza: dodano kolumnę goal.{}", c);
            }
        }
    }

    private static List<String> texts(JsonNode array) {
        List<String> out = new ArrayList<>();
        array.forEach(n -> out.add(n.asText()));
        return out;
    }
}
