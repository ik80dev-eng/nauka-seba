package pl.nauka.material;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Biblioteka treści (R-74): wszystkie pytania z obszarem, tematem, poziomem i tagami do wyszukiwania w panelu oraz
 * lista pytań do poprawy (R-75): powtórzone pytania, błędna odpowiedź równa poprawnej, nieznany znacznik, kilka luk,
 * pytania, na które uczniowie bardzo często odpowiadają źle, i błędne linijki zestawów własnych.
 */
@Service
public class LibraryService {

    public record Item(String areaId, String topicId, String setId, String setName, String origin, String level, List<String> tags,
                       String key, String question, List<String> answers, List<String> wrong, String hint, boolean reversed,
                       int answered, Integer wrongPct, List<String> issues) {}

    public record SetError(String setId, String setName, int line, String text, String why) {}

    public record Library(List<Item> items, List<SetError> setErrors) {}

    static final Set<String> MARKERS = Set.of("obraz", "europa", "zegar", "zegary", "kolor", "mapa", "matryca", "ciag", "os", "warunek",
        "słuchaj", "dyktuj", "ang", "flaga", "figura");
    private static final Pattern MARKER = Pattern.compile("\\[([\\p{L}]+)[ \\]]");
    /** Trudne: co najmniej tyle odpowiedzi i taki odsetek błędów. */
    static final int HARD_MIN = 5, HARD_PCT = 60;

    private final MaterialService material;
    private final JdbcTemplate jdbc;

    public LibraryService(MaterialService material, JdbcTemplate jdbc) {
        this.material = material;
        this.jdbc = jdbc;
    }

    public Library library() {
        Map<String, int[]> answered = new HashMap<>();
        jdbc.query("SELECT set_id, item_key, COUNT(*), SUM(CASE WHEN correct = 0 THEN 1 ELSE 0 END) FROM answer_event GROUP BY set_id, item_key",
            rs -> { answered.put(rs.getString(1) + "\u0000" + rs.getString(2), new int[]{rs.getInt(3), rs.getInt(4)}); });

        List<Item> raw = new ArrayList<>();
        List<SetError> setErrors = new ArrayList<>();
        Map<String, List<Integer>> sameQA = new LinkedHashMap<>(), sameQ = new LinkedHashMap<>();
        for (MaterialService.AreaInfo a : material.tree()) {
            for (MaterialService.TopicInfo t : a.topics()) {
                for (MaterialService.SetInfo s : t.sets()) {
                    if (!s.repo() && !s.generated()) {
                        String text = material.sourceText(s.id());
                        for (SetParser.LineError e : SetParser.parse(text, s.reverse()).errors()) {
                            setErrors.add(new SetError(s.id(), s.name(), e.line(), e.text(), e.why()));
                        }
                    }
                    for (MaterialService.ItemDto i : material.items(List.of(s.id()))) {
                        int[] st = answered.getOrDefault(s.id() + "\u0000" + i.key(), new int[]{0, 0});
                        Integer wp = st[0] == 0 ? null : (int) Math.round(100.0 * st[1] / st[0]);
                        int idx = raw.size();
                        raw.add(new Item(a.id(), t.id(), s.id(), s.name(), s.origin(), s.level(), s.tags(), i.key(), i.question(),
                            i.answers(), i.wrong(), i.hint(), i.reversed(), st[0], wp, new ArrayList<>()));
                        if (!i.reversed()) {
                            String q = MaterialService.norm(i.question());
                            sameQA.computeIfAbsent(q + "\u0000" + MaterialService.norm(i.answers().isEmpty() ? "" : i.answers().get(0)), k -> new ArrayList<>()).add(idx);
                            sameQ.computeIfAbsent(s.id() + "\u0000" + q, k -> new ArrayList<>()).add(idx);
                        }
                    }
                }
            }
        }
        for (List<Integer> group : sameQA.values()) {
            if (group.size() < 2) continue;
            for (int i : group) {
                List<String> where = new ArrayList<>();
                for (int j : group) if (j != i) where.add(raw.get(j).setName());
                raw.get(i).issues().add("powtarza się w: " + String.join(", ", where.stream().distinct().toList()));
            }
        }
        for (List<Integer> group : sameQ.values()) {
            if (group.size() < 2) continue;
            for (int i : group) {
                if (raw.get(i).issues().stream().noneMatch(x -> x.startsWith("powtarza"))) {
                    raw.get(i).issues().add("to samo pytanie jest w zestawie kilka razy z różnymi odpowiedziami");
                }
            }
        }
        for (Item it : raw) {
            List<String> iss = it.issues();
            for (String w : it.wrong()) {
                if (it.answers().stream().anyMatch(x -> MaterialService.norm(x).equals(MaterialService.norm(w)))) {
                    iss.add("błędna odpowiedź „" + w + "” jest też wśród poprawnych");
                }
            }
            Matcher m = MARKER.matcher(it.question() + " " + String.join(" ", it.answers()) + " " + String.join(" ", it.wrong()));
            while (m.find()) {
                if (!MARKERS.contains(m.group(1))) iss.add("nieznany znacznik [" + m.group(1) + " …]");
            }
            int gaps = it.question().split("___", -1).length - 1;
            if (gaps > 1) iss.add("kilka luk ___ — aplikacja pokaże odpowiedź tylko w jednej");
            if (it.answered() >= HARD_MIN && it.wrongPct() != null && it.wrongPct() >= HARD_PCT) {
                iss.add("często błędnie: " + it.wrongPct() + "% z " + it.answered() + " odpowiedzi — sprawdź, czy pytanie jest jasne");
            }
        }
        return new Library(raw, setErrors);
    }
}
