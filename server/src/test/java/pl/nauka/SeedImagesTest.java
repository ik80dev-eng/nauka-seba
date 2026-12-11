package pl.nauka;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import pl.nauka.material.SetParser;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Każdy rysunek, którego używa materiał startowy, jest w aplikacji (apps/obrazy) — w pytaniach, odpowiedziach i wyjaśnieniach.
 * Diagram [obraz …] nie może trafić do odpowiedzi do wyboru (wtedy uczeń widzi go jako tekst opcji, a nie jako wyjaśnienie).
 */
class SeedImagesTest {

    private static final Path OBRAZY = Path.of("../apps/obrazy");
    private static final Pattern PLIK = Pattern.compile("\\[(obraz|ang|flaga) ([^\\]]*)\\]");
    private static final Pattern EUROPA = Pattern.compile("\\[europa ([^\\]]*)\\]");
    private static final Pattern FIGURY = Pattern.compile("\\[(figura|matryca|ciag) ([^\\]]*)\\]");
    private static final Pattern KOD_FIGURY = Pattern.compile("^(?:([ostdx])([1-4])|a([NESW]))([feh])?$");
    private static final Set<String> MIEJSCA = Set.of("🏠", "🏫", "🌳", "⛪", "🏪", "⚽", "🦆", "📮", "🏥", "·");
    private static final Pattern MAPA = Pattern.compile("\\[mapa ([^\\]]*)\\]");

    private static JsonNode seed() throws Exception {
        return new ObjectMapper().readTree(Files.readString(Path.of("src/main/resources/seed/materials.json")));
    }

    @Test
    @DisplayName("[R-43, R-75] każdy obrazek z materiału startowego istnieje: [obraz …], [ang …], [flaga …], kraj na mapie Europy, kody figur, miejsca na planie")
    void allImagesExist() throws Exception {
        String europa = Files.readString(OBRAZY.resolve("europa.svg"));
        List<String> braki = new ArrayList<>();
        Set<String> pliki = new HashSet<>();
        for (JsonNode s : seed().path("sets")) {
            String id = s.path("id").asText(), text = s.path("text").asText();
            Matcher m = PLIK.matcher(text);
            while (m.find()) {
                String arg = m.group(2).trim();
                String f = switch (m.group(1)) {
                    case "ang" -> "ang/" + arg + ".svg";
                    case "flaga" -> "flagi/" + arg + ".svg";
                    default -> arg;
                };
                pliki.add(f);
                if (f.contains("..") || !Files.isRegularFile(OBRAZY.resolve(f))) braki.add(id + ": " + m.group());
            }
            m = EUROPA.matcher(text);
            while (m.find()) if (!europa.contains("data-c=\"" + m.group(1).trim() + "\"")) braki.add(id + ": " + m.group());
            m = FIGURY.matcher(text);
            while (m.find())
                for (String c : m.group(2).trim().split("[\\s/]+"))
                    if (!c.isEmpty() && !c.equals("?") && !KOD_FIGURY.matcher(c).matches()) braki.add(id + ": " + m.group() + " (" + c + ")");
            m = MAPA.matcher(text);
            while (m.find())
                for (String c : m.group(1).trim().split("[\\s/]+"))
                    if (!c.isEmpty() && !MIEJSCA.contains(c)) braki.add(id + ": " + m.group() + " (" + c + ")");
        }
        assertThat(braki).isEmpty();
        assertThat(pliki.size()).isGreaterThan(200);
    }

    @Test
    @DisplayName("[R-75] diagram jest w wyjaśnieniu (po „;”), nigdy w odpowiedzi do wyboru ani w odpowiedzi wzorcowej")
    void diagramsNotInAnswers() throws Exception {
        List<String> zle = new ArrayList<>();
        for (JsonNode s : seed().path("sets")) {
            for (SetParser.Item i : SetParser.parse(s.path("text").asText(), s.path("reverse").asBoolean()).items()) {
                if (i.reversed()) continue;
                for (String a : i.answers()) if (a.contains("[obraz ")) zle.add(s.path("id").asText() + ": odpowiedź „" + a + "”");
                for (String w : i.wrong()) if (w.contains("[obraz ")) zle.add(s.path("id").asText() + ": błędna „" + w + "”");
            }
        }
        assertThat(zle).isEmpty();
    }
}
