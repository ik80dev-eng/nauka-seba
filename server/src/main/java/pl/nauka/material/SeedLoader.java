package pl.nauka.material;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Przy starcie uzgadnia bazę z materiałem z repozytorium (katalog material/, R-68):
 * <ul>
 *   <li>nowe obszary, tematy i zestawy dochodzą, nazwy i kolejność idą za plikami;</li>
 *   <li>zestaw z repozytorium, którego plik się zmienił, dostaje nową treść, a postęp ucznia przechodzi na poprawione
 *       pytania (R-69); jeśli rodzic zmieniał go wcześniej w panelu, jego wersja zostaje jako zestaw własny „…-moj”;</li>
 *   <li>zestaw usunięty z repozytorium zostaje w bazie jako własny (z postępem i celami).</li>
 * </ul>
 * Tworzy też konto ucznia przy pustej bazie.
 */
@Component
public class SeedLoader implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(SeedLoader.class);

    private final JdbcTemplate jdbc;
    private final MaterialService material;
    private final MaterialFiles files;

    public SeedLoader(JdbcTemplate jdbc, MaterialService material, MaterialFiles files) {
        this.jdbc = jdbc;
        this.material = material;
        this.files = files;
    }

    @Override
    public void run(ApplicationArguments args) {
        migrate();
        Integer students = jdbc.queryForObject("SELECT COUNT(*) FROM student", Integer.class);
        if (students == null || students == 0) {
            jdbc.update("INSERT INTO student(id, name) VALUES (1, 'Uczeń')");
        }
        sync();
    }

    /** Uzgodnienie bazy z plikami. Zwraca liczbę dodanych i zmienionych zestawów. */
    public int sync() {
        Map<String, Map<String, Object>> db = new java.util.HashMap<>();
        jdbc.queryForList("SELECT id, origin, repo_hash, version, source_text, topic_id, name FROM item_set")
            .forEach(r -> db.put((String) r.get("id"), r));
        Set<String> inRepo = new HashSet<>();
        int added = 0, changed = 0, aSort = 0, tSort = 0, sSort = 0;
        for (MaterialFiles.FArea a : files.areas()) {
            material.upsertArea(a.id(), a.name(), aSort++);
            for (MaterialFiles.FTopic t : a.topics()) {
                material.upsertTopic(t.id(), a.id(), t.name(), t.app(), tSort++);
                for (MaterialFiles.FSet s : t.sets()) {
                    inRepo.add(s.id());
                    int sort = sSort++;
                    Map<String, Object> row = db.get(s.id());
                    if (row == null) {
                        save(t.id(), s, sort);
                        added++;
                        continue;
                    }
                    if (s.hash().equals(row.get("repo_hash"))) {
                        jdbc.update("UPDATE item_set SET sort = ?, topic_id = ? WHERE id = ?", sort, t.id(), s.id());
                        continue;
                    }
                    // Zmiana w repozytorium albo pierwsze uruchomienie po przejściu na pliki (brak skrótu).
                    boolean sameContent = !s.generated() && s.text().strip().equals(String.valueOf(row.get("source_text")).strip())
                        && s.name().equals(row.get("name"));
                    boolean editedHere = row.get("repo_hash") == null && !"repo".equals(row.get("origin"))
                        && ((Number) row.get("version")).intValue() > 1 && !s.generated() && !sameContent;
                    if (editedHere) keepLocalCopy(s.id(), row);
                    MaterialService.Migration m = save(t.id(), s, sort);
                    boolean differs = !m.moved().isEmpty() || !m.added().isEmpty() || !m.removed().isEmpty();
                    if (differs || (!s.generated() && !sameContent)) {
                        changed++;
                        log.info("Zestaw {} zmieniony w repozytorium: {} bez zmian, {} poprawionych, {} nowych, {} usuniętych (postęp: {} wpisów przepadło)",
                            s.id(), m.kept(), m.moved().size(), m.added().size(), m.removed().size(), m.progressLost());
                    }
                }
            }
        }
        // Zestawy, których nie ma już w repozytorium, zostają jako własne (mogą być w celach, mają postęp).
        db.forEach((id, row) -> {
            if ("repo".equals(row.get("origin")) && !inRepo.contains(id)) {
                material.setOrigin(id, "wlasny", null);
                log.info("Zestaw {} usunięty z repozytorium — zostaje jako własny", id);
            }
        });
        if (added + changed > 0) log.info("Materiał z repozytorium: {} nowych zestawów, {} zmienionych", added, changed);
        return added + changed;
    }

    private MaterialService.Migration save(String topicId, MaterialFiles.FSet s, int sort) {
        MaterialService.Migration m = s.generated()
            ? material.saveGeneratedSet(s.id(), topicId, s.name(), s.items(), sort, "repo")
            : material.saveTextSet(s.id(), topicId, s.name(), s.reverse(), s.text(), sort, "repo", s.level(), s.tags());
        material.setOrigin(s.id(), "repo", s.hash());
        return m;
    }

    /** Wersja zestawu zmieniona przez rodzica w panelu (przed R-68) — zachowujemy ją jako zestaw własny. */
    private void keepLocalCopy(String id, Map<String, Object> row) {
        String copy = id.length() > 36 ? id.substring(0, 36) + "-moj" : id + "-moj";
        if (material.setInfo(copy) != null) return;
        MaterialService.SetInfo info = material.setInfo(id);
        material.saveTextSet(copy, (String) row.get("topic_id"), row.get("name") + " (moja wersja)", info != null && info.reverse(),
            (String) row.get("source_text"), -1, "wlasny", null, List.of());
        log.info("Zestaw {} był zmieniany w panelu — ta wersja zostaje jako {}", id, copy);
    }

    /** Kolumny dodane po pierwszym wydaniu: schema.sql tworzy tylko nowe tabele, więc istniejącą bazę uzupełniamy tutaj. */
    private void migrate() {
        List<String> cols = jdbc.query("PRAGMA table_info(goal)", (rs, n) -> rs.getString("name"));
        if (!cols.contains("say_tries")) {
            jdbc.execute("ALTER TABLE goal ADD COLUMN say_tries INTEGER NOT NULL DEFAULT 0");
            log.info("Baza: dodano kolumnę goal.say_tries");
        }
        String goalSql = jdbc.queryForObject("SELECT sql FROM sqlite_master WHERE type = 'table' AND name = 'goal'", String.class);
        if (goalSql != null && !goalSql.contains("zaplanowany")) {
            // R-70, R-71: nowy stan „zaplanowany” (kolejka celów) wymaga zmiany CHECK — SQLite tego nie zmienia, więc przebudowa tabeli
            String schema;
            try (java.io.InputStream in = new org.springframework.core.io.ClassPathResource("schema.sql").getInputStream()) {
                schema = new String(in.readAllBytes(), java.nio.charset.StandardCharsets.UTF_8);
            } catch (java.io.IOException e) {
                throw new IllegalStateException(e);
            }
            String create = schema.substring(schema.indexOf("CREATE TABLE IF NOT EXISTS goal ("));
            create = create.substring(0, create.indexOf(");") + 2).replace("IF NOT EXISTS goal (", "goal_nowa (");
            String goalCols = "id, student_id, area_id, name, set_ids, pool_size, need, targets, due_date, status, created_at, say_tries";
            jdbc.execute(create);
            jdbc.execute("INSERT INTO goal_nowa(" + goalCols + ") SELECT " + goalCols + " FROM goal");
            jdbc.execute("DROP TABLE goal");
            jdbc.execute("ALTER TABLE goal_nowa RENAME TO goal");
            log.info("Baza: tabela goal przebudowana (kolejka celów, cele z wybranych pytań)");
        }
        List<String> setCols = jdbc.query("PRAGMA table_info(item_set)", (rs, n) -> rs.getString("name"));
        for (String[] c : new String[][]{
            {"origin", "TEXT NOT NULL DEFAULT 'wlasny'"}, {"repo_hash", "TEXT"}, {"level", "TEXT"}, {"tags", "TEXT NOT NULL DEFAULT '[]'"}}) {
            if (!setCols.contains(c[0])) {
                jdbc.execute("ALTER TABLE item_set ADD COLUMN " + c[0] + " " + c[1]);
                log.info("Baza: dodano kolumnę item_set.{}", c[0]);
            }
        }
    }
}
