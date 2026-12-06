package pl.nauka.app;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.core.io.ClassPathResource;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.io.IOException;
import java.io.InputStream;

/**
 * GET /api/version — publiczne (R-48): bieżąca wersja, historia zmian i lista funkcji z wersje.json.
 * Nowa wersja = nowy wpis na początku „versions” (i ta sama wersja w pom.xml — pilnuje tego test).
 */
@RestController
@RequestMapping("/api")
public class AppInfoController {

    private final JsonNode info;

    public AppInfoController(ObjectMapper json) throws IOException {
        try (InputStream in = new ClassPathResource("wersje.json").getInputStream()) {
            this.info = json.readTree(in);
        }
    }

    public String version() {
        return info.path("versions").path(0).path("version").asText();
    }

    @GetMapping("/version")
    public JsonNode get() {
        return ((com.fasterxml.jackson.databind.node.ObjectNode) info.deepCopy()).put("version", version());
    }
}
