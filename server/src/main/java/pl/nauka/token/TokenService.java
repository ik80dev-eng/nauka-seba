package pl.nauka.token;

import com.nimbusds.jose.JOSEException;
import com.nimbusds.jose.JOSEObjectType;
import com.nimbusds.jose.JWSAlgorithm;
import com.nimbusds.jose.JWSHeader;
import com.nimbusds.jose.crypto.ECDSASigner;
import com.nimbusds.jose.jwk.ECKey;
import com.nimbusds.jose.proc.DefaultJOSEObjectTypeVerifier;
import com.nimbusds.jose.proc.JWSVerificationKeySelector;
import com.nimbusds.jose.proc.SecurityContext;
import com.nimbusds.jwt.JWTClaimsSet;
import com.nimbusds.jwt.SignedJWT;
import com.nimbusds.jwt.proc.DefaultJWTClaimsVerifier;
import com.nimbusds.jwt.proc.DefaultJWTProcessor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtValidators;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.time.Instant;
import java.util.Date;
import java.util.Set;
import java.util.UUID;

/**
 * Tokeny dostępu rodzica (R-73): JWS ES256 w formacie JWT (RFC 7519), krótko ważne, bez odświeżania.
 * <pre>
 * nagłówek: {"alg":"ES256","typ":"JWT","kid":"&lt;odcisk klucza&gt;"}
 * claimy:   iss=nauka, aud=nauka-api, sub=&lt;login&gt;, role=ADMIN, iat, nbf, exp (iat + ttl), jti (losowe)
 * </pre>
 */
@Service
public class TokenService {

    public static final String ISSUER = "nauka";
    /** aud: token jest dla tego API — inny serwis, który ufa temu samemu kluczowi, nie przyjmie go przez pomyłkę i odwrotnie. */
    public static final String AUDIENCE = "nauka-api";
    public static final String ROLE = "role";

    public record Token(String access_token, String token_type, long expires_in) {}

    private final JwtKeys keys;
    private final Duration ttl;

    public TokenService(JwtKeys keys, @Value("${nauka.jwt.ttl:PT15M}") Duration ttl) {
        this.keys = keys;
        this.ttl = ttl;
    }

    public Token issue(String subject, String role) {
        return new Token(sign(keys.current(), claims(subject, role, Instant.now(), ttl, AUDIENCE)).serialize(), "Bearer", ttl.toSeconds());
    }

    /** Claimy tokena dostępu (wspólne dla wydawania i eksperymentów w laboratorium). */
    JWTClaimsSet claims(String subject, String role, Instant now, Duration ttl, String audience) {
        return new JWTClaimsSet.Builder()
            .issuer(ISSUER)
            .audience(audience)
            .subject(subject)
            .claim(ROLE, role)
            .issueTime(Date.from(now))
            .notBeforeTime(Date.from(now))
            .expirationTime(Date.from(now.plus(ttl)))
            // jti: unikalny identyfikator — pozwala w przyszłości unieważnić pojedynczy token (lista odwołanych)
            .jwtID(UUID.randomUUID().toString())
            .build();
    }

    /** Podpis ES256 danym kluczem; kid z klucza. */
    static SignedJWT sign(ECKey key, JWTClaimsSet claims) {
        // kid w nagłówku mówi, którym kluczem z JWKS sprawdzać — niezbędne przy rotacji
        JWSHeader header = new JWSHeader.Builder(JWSAlgorithm.ES256).type(JOSEObjectType.JWT).keyID(key.getKeyID()).build();
        SignedJWT jwt = new SignedJWT(header, claims);
        try {
            jwt.sign(new ECDSASigner(key));
        } catch (JOSEException e) {
            throw new IllegalStateException("Nie mogę podpisać tokena", e);
        }
        return jwt;
    }

    /**
     * Weryfikacja tokenów dla Spring Security (Resource Server).
     * <ul>
     *   <li><b>Algorytm przypięty na sztywno do ES256</b> ({@link JWSVerificationKeySelector}): nagłówek tokena nie decyduje,
     *       jak go sprawdzić. Bez tego klasyczne ataki: {@code alg=none} (brak podpisu) albo {@code alg=HS256}
     *       z kluczem publicznym użytym jako sekret HMAC.</li>
     *   <li>Klucze tylko z naszego JWKS (po {@code kid}); obcy klucz → brak klucza → odrzucony.</li>
     *   <li>{@code typ} musi być JWT — token innego rodzaju podpisany tym samym kluczem nie przejdzie jako dostęp.</li>
     *   <li>iss i aud dokładnie nasze; wymagane sub, exp, iat, jti, role; exp/nbf z tolerancją zegara 60 s.</li>
     * </ul>
     */
    public JwtDecoder decoder() {
        DefaultJWTProcessor<SecurityContext> p = new DefaultJWTProcessor<>();
        p.setJWSTypeVerifier(new DefaultJOSEObjectTypeVerifier<>(JOSEObjectType.JWT));
        p.setJWSKeySelector(new JWSVerificationKeySelector<>(JWSAlgorithm.ES256,
            // za każdym razem bieżący zestaw — po rotacji nowy klucz działa od razu, bez restartu
            (selector, ctx) -> selector.select(keys.publicSet())));
        p.setJWTClaimsSetVerifier(new DefaultJWTClaimsVerifier<>(AUDIENCE,
            new JWTClaimsSet.Builder().issuer(ISSUER).build(),
            Set.of("sub", "exp", "iat", "jti", ROLE)));
        NimbusJwtDecoder decoder = new NimbusJwtDecoder(p);
        decoder.setJwtValidator(JwtValidators.createDefault());
        return decoder;
    }
}
