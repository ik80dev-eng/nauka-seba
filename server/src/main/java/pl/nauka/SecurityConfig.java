package pl.nauka;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AuthorizeHttpRequestsConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.provisioning.InMemoryUserDetailsManager;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.www.BasicAuthenticationFilter;
import org.springframework.security.web.csrf.CookieCsrfTokenRepository;
import org.springframework.security.web.csrf.CsrfTokenRequestAttributeHandler;

/**
 * R-34: logowanie administratora (rodzica).
 * Hasło podawane w zmiennej środowiskowej ADMIN_PASSWORD, w pamięci trzymane tylko jako skrót BCrypt.
 * Uczeń nie loguje się: aplikacje i odczyt ustawień są publiczne w sieci domowej, zapis tylko dla admina.
 */
@Configuration
@EnableWebSecurity
public class SecurityConfig {

    static final int MIN_PASSWORD_LENGTH = 8;

    /** Kto może co: wspólne dla panelu (sesja) i skryptów (HTTP Basic). */
    private static void rules(AuthorizeHttpRequestsConfigurer<HttpSecurity>.AuthorizationManagerRequestMatcherRegistry auth) {
        auth
            .requestMatchers("/admin", "/admin/**").hasRole("ADMIN")
            .requestMatchers(HttpMethod.PUT, "/api/settings").hasRole("ADMIN")
            // materiał i cele: odczyt publiczny, zmiany tylko rodzic
            .requestMatchers(HttpMethod.PUT, "/api/sets/**").hasRole("ADMIN")
            .requestMatchers(HttpMethod.DELETE, "/api/sets/**").hasRole("ADMIN")   // R-71
            .requestMatchers(HttpMethod.GET, "/api/goals/*/items").permitAll()
            .requestMatchers("/api/goals", "/api/goals/**").hasRole("ADMIN")
            .requestMatchers("/api/obrazy", "/api/obrazy/**").hasRole("ADMIN")
            .requestMatchers("/api/stats", "/api/stats/**").hasRole("ADMIN")
            .requestMatchers("/api/trudnosc", "/api/trudnosc/**").hasRole("ADMIN")   // R-70
            // samouczki Scratch (R-61, R-62): uczeń czyta i pobiera, rodzic zarządza
            .requestMatchers(HttpMethod.GET, "/api/samouczki", "/api/samouczki/pliki/*").permitAll()
            .requestMatchers("/api/samouczki", "/api/samouczki/**").hasRole("ADMIN")
            .requestMatchers(HttpMethod.DELETE, "/api/students/**").hasRole("ADMIN")
            .anyRequest().permitAll();
    }

    /**
     * R-71: skrypty i inne klienty z nagłówkiem „Authorization: Basic …” — osobny łańcuch: HTTP Basic, bez sesji i bez CSRF
     * (CSRF chroni ciasteczko sesji, a tu go nie ma). Złe hasło → 401. Panel i aplikacje (bez nagłówka) idą łańcuchem niżej.
     */
    @Bean
    @Order(1)
    SecurityFilterChain basicApiChain(HttpSecurity http) throws Exception {
        http
            .securityMatcher(request -> {
                String a = request.getHeader("Authorization");
                return a != null && a.regionMatches(true, 0, "Basic ", 0, 6);
            })
            .authorizeHttpRequests(SecurityConfig::rules)
            .httpBasic(Customizer.withDefaults())
            .csrf(csrf -> csrf.disable())
            .sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS));
        return http.build();
    }

    @Bean
    @Order(2)
    SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        // Token CSRF w ciasteczku XSRF-TOKEN, odsyłany przez panel w nagłówku X-XSRF-TOKEN.
        CsrfTokenRequestAttributeHandler csrfHandler = new CsrfTokenRequestAttributeHandler();
        csrfHandler.setCsrfRequestAttributeName(null);

        http
            .authorizeHttpRequests(SecurityConfig::rules)
            .formLogin(form -> form
                .defaultSuccessUrl("/admin/index.html", true)
                .permitAll())
            .logout(logout -> logout
                .logoutSuccessUrl("/")
                .permitAll())
            .csrf(csrf -> csrf
                .csrfTokenRepository(CookieCsrfTokenRepository.withHttpOnlyFalse())
                .csrfTokenRequestHandler(csrfHandler))
            .addFilterAfter(new CsrfCookieFilter(), BasicAuthenticationFilter.class);
        return http.build();
    }

    @Bean
    PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    UserDetailsService userDetailsService(
            @Value("${nauka.admin.username}") String username,
            @Value("${nauka.admin.password}") String password,
            PasswordEncoder encoder) {
        if (password == null || password.length() < MIN_PASSWORD_LENGTH) {
            throw new IllegalStateException(
                "Ustaw hasło administratora w zmiennej ADMIN_PASSWORD (co najmniej " + MIN_PASSWORD_LENGTH + " znaków).");
        }
        return new InMemoryUserDetailsManager(
            User.withUsername(username)
                .password(encoder.encode(password))
                .roles("ADMIN")
                .build());
    }
}
