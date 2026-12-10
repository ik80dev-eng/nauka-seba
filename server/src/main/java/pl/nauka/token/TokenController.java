package pl.nauka.token;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

/**
 * R-73: token dostępu dla skryptów i innych klientów.
 * POST /api/token          — rodzic (HTTP Basic albo sesja panelu) → JWT ważny 15 min; tokenem nie da się wziąć nowego tokena
 * POST /api/token/rotacja  — rodzic: nowy klucz podpisu (poprzedni jeszcze weryfikuje)
 * GET  /.well-known/jwks.json — publiczne klucze do sprawdzania podpisu (RFC 7517)
 * POST /api/token/sprawdz, GET /api/token/eksperymenty — laboratorium (rodzic): token od środka, krok po kroku
 */
@RestController
@Tag(name = "Tokeny", description = "JWT (JWS ES256) dla skryptów i innych klientów")
public class TokenController {

    public record DoSprawdzenia(String token) {}

    private final TokenService tokens;
    private final JwtKeys keys;
    private final TokenLab lab;

    public TokenController(TokenService tokens, JwtKeys keys, TokenLab lab) {
        this.tokens = tokens;
        this.keys = keys;
        this.lab = lab;
    }

    @PostMapping("/api/token/sprawdz")
    @Operation(summary = "Laboratorium: rozbiór i weryfikacja krok po kroku",
        description = "Token rozłożony na nagłówek, ładunek i podpis, każdy krok weryfikacji z opisem; na końcu werdykt dekodera Spring Security.")
    public TokenLab.Analiza check(@RequestBody DoSprawdzenia body) {
        return lab.analyze(body == null ? null : body.token());
    }

    @GetMapping("/api/token/eksperymenty")
    @Operation(summary = "Laboratorium: gotowe tokeny do eksperymentów", description = "Poprawny i zepsute na różne sposoby (alg=none, HS256 kluczem publicznym, podmieniona treść, obcy klucz, wygasły, zły aud).")
    public java.util.List<TokenLab.Eksperyment> experiments(Authentication auth) {
        return lab.experiments(auth.getName());
    }

    @PostMapping("/api/token")
    @Operation(summary = "Token dostępu rodzica",
        description = "Zaloguj się HTTP Basic (login i hasło rodzica), dostaniesz JWT; potem nagłówek Authorization: Bearer <token>.")
    public TokenService.Token token(Authentication auth) {
        return tokens.issue(auth.getName(), "ADMIN");
    }

    @PostMapping("/api/token/rotacja")
    @Operation(summary = "Rotacja klucza podpisu", description = "Nowy klucz podpisuje; tokeny podpisane poprzednim działają do wygaśnięcia.")
    public Map<String, String> rotate() {
        return Map.of("kid", keys.rotate());
    }

    @GetMapping(value = "/.well-known/jwks.json", produces = "application/jwk-set+json")
    @Operation(summary = "Klucze publiczne (JWKS)")
    public Map<String, Object> jwks() {
        return keys.publicSet().toJSONObject();
    }
}
