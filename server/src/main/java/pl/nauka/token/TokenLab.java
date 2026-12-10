package pl.nauka.token;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.nimbusds.jose.JOSEException;
import com.nimbusds.jose.JWSAlgorithm;
import com.nimbusds.jose.JWSHeader;
import com.nimbusds.jose.crypto.ECDSAVerifier;
import com.nimbusds.jose.crypto.MACSigner;
import com.nimbusds.jose.jwk.Curve;
import com.nimbusds.jose.jwk.ECKey;
import com.nimbusds.jose.jwk.JWK;
import com.nimbusds.jose.jwk.gen.ECKeyGenerator;
import com.nimbusds.jose.util.Base64URL;
import com.nimbusds.jwt.SignedJWT;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtException;
import org.springframework.stereotype.Service;

import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Base64;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Laboratorium tokenów (R-73, cel edukacyjny): token rozłożony na części i sprawdzony krok po kroku, z opisem,
 * co sprawdza każdy krok i dlaczego. Oraz gotowe „ataki” — tokeny zepsute na różne sposoby — żeby zobaczyć,
 * który krok je zatrzymuje. Ostateczne słowo ma zawsze ten sam dekoder, którego używa Spring Security.
 */
@Service
public class TokenLab {

    /** status: ok, blad albo pominiety (gdy wcześniejszy krok nie pozwala sprawdzić tego). */
    public record Krok(String nazwa, String status, String opis) {}

    public record Analiza(String naglowekB64, String ladunekB64, String podpisB64, JsonNode naglowek, JsonNode ladunek,
                          List<Krok> kroki, boolean przyjety, String werdykt) {}

    public record Eksperyment(String rodzaj, String tytul, String opis, String token) {}

    static final Map<String, String[]> EKSPERYMENTY = new LinkedHashMap<>();
    static {
        EKSPERYMENTY.put("poprawny", new String[]{"Poprawny token", "Świeży token rodzica — wszystkie kroki na zielono."});
        EKSPERYMENTY.put("podmieniony", new String[]{"Podmieniona treść",
            "Ktoś zmienił w ładunku „sub” i zostawił stary podpis. Podpis obejmuje nagłówek i ładunek, więc nie pasuje."});
        EKSPERYMENTY.put("alg-none", new String[]{"alg = none",
            "Token bez podpisu z nagłówkiem „alg”: „none”. Kiedyś niektóre biblioteki go przyjmowały — dlatego algorytm wybiera serwer, nie token."});
        EKSPERYMENTY.put("hs256", new String[]{"HS256 kluczem publicznym",
            "Atakujący zna klucz publiczny (jest w JWKS) i podpisuje nim token jako sekretem HMAC (HS256). Serwer, który ufa polu „alg”, sprawdziłby go tym samym kluczem i przyjął."});
        EKSPERYMENTY.put("obcy-klucz", new String[]{"Obcy klucz",
            "Poprawny podpis ES256, ale kluczem, którego nie ma w naszym JWKS."});
        EKSPERYMENTY.put("wygasly", new String[]{"Wygasły token",
            "Podpis prawdziwy, ale „exp” minął godzinę temu. Krótka ważność ogranicza szkody, gdy token wycieknie."});
        EKSPERYMENTY.put("zle-aud", new String[]{"Token dla innego serwisu",
            "Podpis prawdziwy, ale „aud” to inny serwis. Token wydany dla innego API nie może otwierać tego."});
    }

    private final TokenService tokens;
    private final JwtKeys keys;
    private final ObjectMapper mapper;
    private final JwtDecoder decoder;

    public TokenLab(TokenService tokens, JwtKeys keys, ObjectMapper mapper) {
        this.tokens = tokens;
        this.keys = keys;
        this.mapper = mapper;
        this.decoder = tokens.decoder();
    }

    /** Gotowe tokeny do eksperymentów (te z prawdziwym podpisem może zrobić tylko serwer — ma klucz prywatny). */
    public List<Eksperyment> experiments(String subject) {
        List<Eksperyment> out = new ArrayList<>();
        Instant now = Instant.now();
        for (Map.Entry<String, String[]> e : EKSPERYMENTY.entrySet()) {
            String t = switch (e.getKey()) {
                case "poprawny" -> tokens.issue(subject, "ADMIN").access_token();
                case "podmieniony" -> tampered(tokens.issue(subject, "ADMIN").access_token());
                case "alg-none" -> part("{\"alg\":\"none\",\"typ\":\"JWT\"}") + "." + payload(subject, now, TokenService.AUDIENCE) + ".";
                case "hs256" -> hs256WithPublicKey(subject, now);
                case "obcy-klucz" -> TokenService.sign(foreignKey(), tokens.claims(subject, "ADMIN", now, Duration.ofMinutes(15), TokenService.AUDIENCE)).serialize();
                case "wygasly" -> TokenService.sign(keys.current(), tokens.claims(subject, "ADMIN", now.minus(Duration.ofMinutes(75)), Duration.ofMinutes(15), TokenService.AUDIENCE)).serialize();
                case "zle-aud" -> TokenService.sign(keys.current(), tokens.claims(subject, "ADMIN", now, Duration.ofMinutes(15), "inny-serwis")).serialize();
                default -> throw new IllegalStateException(e.getKey());
            };
            out.add(new Eksperyment(e.getKey(), e.getValue()[0], e.getValue()[1], t));
        }
        return out;
    }

    /** Rozbiór i weryfikacja krok po kroku; na końcu werdykt tego samego dekodera, którego używa Spring Security. */
    public Analiza analyze(String token) {
        List<Krok> kroki = new ArrayList<>();
        String t = token == null ? "" : token.trim();
        if (t.regionMatches(true, 0, "Bearer ", 0, 7)) t = t.substring(7).trim();
        String[] parts = t.split("\\.", -1);
        if (parts.length != 3) {
            kroki.add(new Krok("Format", "blad", "JWS w zapisie kompaktowym ma 3 części oddzielone kropkami: nagłówek.ładunek.podpis (każda w Base64URL). Ten ma " + parts.length + "."));
            return new Analiza(null, null, null, null, null, kroki, false, "Odrzucony: to nie jest token JWS.");
        }
        kroki.add(new Krok("Format", "ok", "3 części oddzielone kropkami: nagłówek.ładunek.podpis, każda zakodowana Base64URL (bez paddingu „=”)."));
        JsonNode header = json(parts[0]), payload = json(parts[1]);
        if (header == null || payload == null) {
            kroki.add(new Krok("Dekodowanie", "blad", "Nagłówek i ładunek to JSON zakodowany Base64URL — tu nie udało się ich odczytać."));
            return new Analiza(parts[0], parts[1], parts[2], header, payload, kroki, false, verdict(t));
        }
        kroki.add(new Krok("Dekodowanie", "ok", "Nagłówek i ładunek to zwykły JSON — Base64URL to kodowanie, nie szyfrowanie: każdy może je przeczytać. Nie wkładaj do JWT tajemnic (do tego jest JWE)."));

        String alg = header.path("alg").asText("");
        boolean algOk = "ES256".equals(alg);
        kroki.add(new Krok("Algorytm", algOk ? "ok" : "blad", (algOk ? "ES256 — " : "W nagłówku „" + alg + "”, a serwer przyjmuje tylko ES256 — ")
            + "algorytm jest przypięty po stronie serwera. Gdyby decydował nagłówek, przeszedłby token z „alg”: „none” (bez podpisu) albo HS256 podpisany kluczem publicznym jako sekretem."));

        String typ = header.path("typ").asText("");
        boolean typOk = "JWT".equals(typ);
        kroki.add(new Krok("Typ", typOk ? "ok" : "blad", "„typ”: „" + typ + "” — oczekujemy „JWT”. Chroni przed użyciem jako tokena dostępu innego obiektu podpisanego tym samym kluczem."));

        String kid = header.path("kid").asText(null);
        JWK key = kid == null ? null : keys.publicSet().getKeyByKeyId(kid);
        kroki.add(new Krok("Klucz (kid)", key != null ? "ok" : "blad", key != null
            ? "„kid” " + kid + " jest w naszym JWKS (/.well-known/jwks.json) — tym kluczem publicznym sprawdzamy podpis. kid to odcisk klucza (RFC 7638)."
            : "Nie ma w naszym JWKS klucza o „kid” " + (kid == null ? "(brak)" : kid) + ". Podpisu nie da się sprawdzić, więc token odpada."));

        boolean sigOk = false;
        if (!algOk || key == null) {
            kroki.add(new Krok("Podpis", "pominiety", "Bez zgodnego algorytmu i znanego klucza podpisu nie sprawdzamy."));
        } else {
            try {
                sigOk = SignedJWT.parse(t).verify(new ECDSAVerifier(key.toECKey()));
            } catch (Exception e) {
                sigOk = false;
            }
            kroki.add(new Krok("Podpis", sigOk ? "ok" : "blad", (sigOk ? "Zgadza się. " : "Nie zgadza się. ")
                + "ES256 = ECDSA na krzywej P-256 z SHA-256, liczony z „nagłówek.ładunek” (dokładnie tych znaków Base64URL). Zmiana choćby jednej litery w ładunku psuje podpis."));
        }

        String ufaj = sigOk ? "" : " (Bez ważnego podpisu tych pól nie wolno brać pod uwagę — pokazujemy je tylko do nauki.)";
        long now = Instant.now().getEpochSecond();
        kroki.add(claim("Wystawca (iss)", TokenService.ISSUER.equals(payload.path("iss").asText()), "„iss” musi być „" + TokenService.ISSUER + "” — kto wystawił token." + ufaj));
        boolean audOk = payload.path("aud").isArray() ? contains(payload.path("aud"), TokenService.AUDIENCE) : TokenService.AUDIENCE.equals(payload.path("aud").asText());
        kroki.add(claim("Odbiorca (aud)", audOk, "„aud” musi zawierać „" + TokenService.AUDIENCE + "” — dla kogo jest token. Token dla innego serwisu tu nie działa." + ufaj));
        long exp = payload.path("exp").asLong(0), nbf = payload.path("nbf").asLong(0);
        kroki.add(claim("Ważność (exp, nbf)", exp > 0 && now <= exp + 60 && now >= nbf - 60,
            "Czasy to sekundy od 1970 (UTC). exp " + (exp > 0 ? Instant.ofEpochSecond(exp) : "brak") + ", nbf " + (nbf > 0 ? Instant.ofEpochSecond(nbf) : "brak")
                + ", teraz " + Instant.ofEpochSecond(now) + ". Tolerancja zegara 60 s." + ufaj));
        List<String> missing = new ArrayList<>();
        for (String c : new String[]{"sub", "exp", "iat", "jti", TokenService.ROLE}) if (!payload.has(c)) missing.add(c);
        kroki.add(claim("Wymagane pola", missing.isEmpty(), missing.isEmpty() ? "Są sub, exp, iat, jti i role." + ufaj : "Brakuje: " + String.join(", ", missing) + "." + ufaj));

        String v = verdict(t);
        return new Analiza(parts[0], parts[1], parts[2], header, payload, kroki, v.startsWith("Przyjęty"), v);
    }

    private String verdict(String t) {
        try {
            decoder.decode(t);
            return "Przyjęty przez Spring Security — z tym tokenem w nagłówku Authorization: Bearer … API wpuści jako rodzica.";
        } catch (JwtException e) {
            return "Odrzucony przez Spring Security: " + e.getMessage();
        }
    }

    private static Krok claim(String nazwa, boolean ok, String opis) {
        return new Krok(nazwa, ok ? "ok" : "blad", opis);
    }

    private static boolean contains(JsonNode arr, String v) {
        for (JsonNode x : arr) if (v.equals(x.asText())) return true;
        return false;
    }

    private JsonNode json(String b64) {
        try {
            return mapper.readTree(new String(Base64.getUrlDecoder().decode(b64), StandardCharsets.UTF_8));
        } catch (Exception e) {
            return null;
        }
    }

    private static String part(String json) {
        return Base64URL.encode(json.getBytes(StandardCharsets.UTF_8)).toString();
    }

    private String payload(String subject, Instant now, String aud) {
        return part(tokens.claims(subject, "ADMIN", now, Duration.ofMinutes(15), aud).toString());   // toString() = JSON claimów
    }

    private String tampered(String token) {
        String[] p = token.split("\\.");
        try {
            ObjectNode body = (ObjectNode) mapper.readTree(Base64.getUrlDecoder().decode(p[1]));
            body.put("sub", "ktos-inny");
            return p[0] + "." + part(mapper.writeValueAsString(body)) + "." + p[2];
        } catch (Exception e) {
            throw new IllegalStateException(e);
        }
    }

    private String hs256WithPublicKey(String subject, Instant now) {
        try {
            ECKey pub = keys.current().toPublicJWK();
            SignedJWT jwt = new SignedJWT(new JWSHeader.Builder(JWSAlgorithm.HS256).keyID(pub.getKeyID())
                .type(com.nimbusds.jose.JOSEObjectType.JWT).build(),
                tokens.claims(subject, "ADMIN", now, Duration.ofMinutes(15), TokenService.AUDIENCE));
            jwt.sign(new MACSigner(pub.toECPublicKey().getEncoded()));
            return jwt.serialize();
        } catch (JOSEException e) {
            throw new IllegalStateException(e);
        }
    }

    private static ECKey foreignKey() {
        try {
            return new ECKeyGenerator(Curve.P_256).keyIDFromThumbprint(true).generate();
        } catch (JOSEException e) {
            throw new IllegalStateException(e);
        }
    }
}
