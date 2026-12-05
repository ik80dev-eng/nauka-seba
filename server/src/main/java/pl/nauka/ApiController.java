package pl.nauka;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import java.time.Instant;
import java.util.List;
import java.util.Map;

/**
 * Pierwsze API serwera.
 * GET /api/health       — czy serwer działa (dla aplikacji i R-36).
 * GET /api/settings     — ustawienia ucznia ustawione przez rodzica (R-34), publiczne w sieci domowej.
 * PUT /api/settings     — zapis ustawień, tylko administrator.
 */
@RestController
@RequestMapping("/api")
public class ApiController {

    private final JdbcTemplate jdbc;
    private final ObjectMapper mapper;

    public ApiController(JdbcTemplate jdbc, ObjectMapper mapper) {
        this.jdbc = jdbc;
        this.mapper = mapper;
    }

    @GetMapping("/health")
    public Map<String, String> health() {
        return Map.of("status", "ok");
    }

    @GetMapping(value = "/settings", produces = MediaType.APPLICATION_JSON_VALUE)
    public String getSettings() {
        List<String> rows = jdbc.queryForList("SELECT json FROM settings WHERE id = 1", String.class);
        return rows.isEmpty() ? "{}" : rows.get(0);
    }

    @PutMapping(value = "/settings", consumes = MediaType.APPLICATION_JSON_VALUE, produces = MediaType.APPLICATION_JSON_VALUE)
    public String putSettings(@RequestBody String body) {
        JsonNode node;
        try {
            node = mapper.readTree(body);
        } catch (JsonProcessingException e) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Niepoprawny JSON");
        }
        if (node == null || !node.isObject()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Oczekiwano obiektu JSON");
        }
        String json = node.toString();
        jdbc.update(
            "INSERT INTO settings(id, json, updated_at) VALUES (1, ?, ?) "
                + "ON CONFLICT(id) DO UPDATE SET json = excluded.json, updated_at = excluded.updated_at",
            json, Instant.now().toString());
        return json;
    }
}
