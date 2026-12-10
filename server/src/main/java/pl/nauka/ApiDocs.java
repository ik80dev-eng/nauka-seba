package pl.nauka;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Opis REST API (R-71): Swagger UI pod /api/docs. Cała funkcjonalność aplikacji jest dostępna przez /api.
 * Rodzic (zmiany materiału, celów, statystyki): HTTP Basic (login i hasło administratora) albo sesja z panelu.
 * Uczeń: bez logowania, nagłówek X-Student z id ucznia (bez nagłówka — pierwszy uczeń).
 */
@Configuration
public class ApiDocs {

    @Bean
    OpenAPI openApi(@Value("${nauka.version:}") String version) {
        return new OpenAPI()
            .info(new Info().title("Nauka — REST API").version(version.isBlank() ? "dev" : version)
                .description("""
                    Wszystko, co robią aplikacje i panel rodzica, jest dostępne przez /api.

                    **Rodzic** (materiał, cele, uczniowie, statystyki, obrazki, samouczki): HTTP Basic, np.
                    `curl -u rodzic:HASLO https://…/api/goals`. Bez logowania te endpointy przekierowują na /login.

                    **Token (R-73)**: `POST /api/token` (HTTP Basic) → JWT ES256 ważny 15 min; potem `Authorization: Bearer <token>`.
                    Klucze publiczne: `/.well-known/jwks.json`. Token od środka: panel rodzica → Tokeny.

                    **Uczeń** (nauka, postęp, ekran startowy): bez logowania; uczeń w nagłówku `X-Student` (id z `GET /api/students`).

                    **Nauka przez API**: `POST /api/nauka/{cel}/start` → kolejne ekrany (`poznaj`, `pytanie`, `wynik`, `koniec`);
                    `POST …/odpowiedz` z `{"odpowiedz": "…"}`, `POST …/dalej`. Zasady jak w aplikacji „Ćwicz”.
                    """))
            .components(new Components().addSecuritySchemes("rodzic", new SecurityScheme().type(SecurityScheme.Type.HTTP).scheme("basic"))
                .addSecuritySchemes("token", new SecurityScheme().type(SecurityScheme.Type.HTTP).scheme("bearer").bearerFormat("JWT")))
            .addSecurityItem(new SecurityRequirement().addList("rodzic"))
            .addSecurityItem(new SecurityRequirement().addList("token"));
    }
}
