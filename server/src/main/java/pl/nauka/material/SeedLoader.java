package pl.nauka.material;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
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
 * Przy pierwszym uruchomieniu (pusta baza) wczytuje materiał, który był już w aplikacjach:
 * zestawy angielskiego, he/she/it, tabliczkę mnożenia i cechy podzielności (seed/materials.json),
 * oraz tworzy konto ucznia. Istniejących danych nie nadpisuje.
 */
@Component
public class SeedLoader implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(SeedLoader.class);

    private final JdbcTemplate jdbc;
    private final MaterialService material;
    private final ObjectMapper mapper;

    public SeedLoader(JdbcTemplate jdbc, MaterialService material, ObjectMapper mapper) {
        this.jdbc = jdbc;
        this.material = material;
        this.mapper = mapper;
    }

    @Override
    public void run(ApplicationArguments args) throws Exception {
        migrate();
        Integer students = jdbc.queryForObject("SELECT COUNT(*) FROM student", Integer.class);
        if (students == null || students == 0) {
            jdbc.update("INSERT INTO student(id, name) VALUES (1, 'Uczeń')");
        }
        Integer areas = jdbc.queryForObject("SELECT COUNT(*) FROM area", Integer.class);
        if (areas != null && areas > 0) return;

        JsonNode root;
        try (InputStream in = new ClassPathResource("seed/materials.json").getInputStream()) {
            root = mapper.readTree(in);
        }
        int sort = 0;
        for (JsonNode a : root.path("areas")) material.upsertArea(a.path("id").asText(), a.path("name").asText(), sort++);
        sort = 0;
        for (JsonNode t : root.path("topics")) {
            material.upsertTopic(t.path("id").asText(), t.path("area").asText(), t.path("name").asText(), t.path("app").asText(), sort++);
        }
        sort = 0;
        int sets = 0;
        for (JsonNode s : root.path("sets")) {
            SetParser.Result r = material.saveTextSet(s.path("id").asText(), s.path("topic").asText(), s.path("name").asText(),
                s.path("reverse").asBoolean(false), s.path("text").asText(), sort++);
            if (!r.errors().isEmpty()) log.warn("Zestaw {}: {} błędnych linii", s.path("id").asText(), r.errors().size());
            sets++;
        }
        for (JsonNode g : root.path("generated")) {
            List<MaterialService.ItemDto> items = new ArrayList<>();
            for (JsonNode i : g.path("items")) {
                items.add(new MaterialService.ItemDto(i.path("key").asText(), i.path("question").asText(),
                    texts(i.path("answers")), texts(i.path("wrong")), i.path("hint").asText(""), false));
            }
            material.saveGeneratedSet(g.path("id").asText(), g.path("topic").asText(), g.path("name").asText(), items, sort++);
            sets++;
        }
        log.info("Wczytano materiał startowy: {} zestawów", sets);
    }

    /** Kolumny dodane po pierwszym wydaniu: schema.sql tworzy tylko nowe tabele, więc istniejącą bazę uzupełniamy tutaj. */
    private void migrate() {
        List<String> cols = jdbc.query("PRAGMA table_info(goal)", (rs, n) -> rs.getString("name"));
        if (!cols.contains("say_times")) {
            jdbc.execute("ALTER TABLE goal ADD COLUMN say_times INTEGER NOT NULL DEFAULT 0");
            log.info("Baza: dodano kolumnę goal.say_times");
        }
    }

    private static List<String> texts(JsonNode array) {
        List<String> out = new ArrayList<>();
        array.forEach(n -> out.add(n.asText()));
        return out;
    }
}
