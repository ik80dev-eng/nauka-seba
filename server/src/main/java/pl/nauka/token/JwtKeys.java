package pl.nauka.token;

import com.nimbusds.jose.JOSEException;
import com.nimbusds.jose.JWSAlgorithm;
import com.nimbusds.jose.jwk.Curve;
import com.nimbusds.jose.jwk.ECKey;
import com.nimbusds.jose.jwk.JWK;
import com.nimbusds.jose.jwk.JWKSet;
import com.nimbusds.jose.jwk.KeyUse;
import com.nimbusds.jose.jwk.gen.ECKeyGenerator;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.nio.file.attribute.PosixFilePermissions;
import java.text.ParseException;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;

/**
 * Klucze do podpisu tokenów (R-73): EC P-256 (ES256), w pliku JWK Set w wolumenie /data (KEYS_DIR), nie w repozytorium.
 * <p>
 * Dlaczego EC, a nie wspólny sekret (HS256): klucz publiczny można opublikować (/.well-known/jwks.json), więc token
 * sprawdzi każdy — np. inny serwis — a podpisać może tylko serwer. Przy HS256 każdy, kto weryfikuje, mógłby też podrabiać.
 * <p>
 * Rotacja: nowy klucz podpisuje, poprzedni jeszcze weryfikuje (trzymamy {@value #MAX_KEYS}), więc tokeny wydane tuż przed
 * rotacją działają do wygaśnięcia. Po drugiej rotacji najstarszy klucz znika i jego tokeny przestają działać.
 * {@code kid} = odcisk klucza (RFC 7638), więc nie trzeba wymyślać nazw i nie da się pomylić dwóch kluczy.
 * Plik wczytujemy dopiero przy pierwszym użyciu — serwer bez tokenów nie tworzy kluczy.
 */
@Component
public class JwtKeys {

    static final int MAX_KEYS = 2;
    static final String FILE = "jwt-klucze.json";

    private final Path file;
    /** Najnowszy pierwszy; null = jeszcze nie wczytane. */
    private volatile List<ECKey> keys;

    public JwtKeys(@Value("${nauka.keys.dir}") String dir) {
        this.file = Path.of(dir).toAbsolutePath().normalize().resolve(FILE);
    }

    /** Klucz, którym podpisujemy teraz (z częścią prywatną). */
    public ECKey current() {
        return keys().get(0);
    }

    /** Same klucze publiczne — do weryfikacji i do opublikowania. */
    public JWKSet publicSet() {
        return new JWKSet(new ArrayList<JWK>(keys())).toPublicJWKSet();
    }

    /** Nowy klucz do podpisu; poprzedni zostaje do weryfikacji, starsze znikają. Zwraca nowy kid. */
    public synchronized String rotate() {
        List<ECKey> next = new ArrayList<>();
        next.add(generate());
        next.addAll(keys());
        while (next.size() > MAX_KEYS) next.remove(next.size() - 1);
        save(next);
        keys = List.copyOf(next);
        return next.get(0).getKeyID();
    }

    private List<ECKey> keys() {
        List<ECKey> k = keys;
        if (k != null) return k;
        synchronized (this) {
            if (keys == null) keys = load();
            return keys;
        }
    }

    private List<ECKey> load() {
        try {
            if (Files.exists(file)) {
                List<ECKey> out = new ArrayList<>();
                for (JWK j : JWKSet.parse(Files.readString(file)).getKeys()) out.add(j.toECKey());
                if (!out.isEmpty()) return List.copyOf(out);
            }
            List<ECKey> first = List.of(generate());
            save(first);
            return first;
        } catch (IOException e) {
            throw new UncheckedIOException("Nie mogę wczytać kluczy tokenów z " + file, e);
        } catch (ParseException e) {
            throw new IllegalStateException("Zepsuty plik kluczy tokenów " + file, e);
        }
    }

    private static ECKey generate() {
        try {
            return new ECKeyGenerator(Curve.P_256)
                .keyUse(KeyUse.SIGNATURE)
                .algorithm(JWSAlgorithm.ES256)
                .keyIDFromThumbprint(true)
                .issueTime(new Date())
                .generate();
        } catch (JOSEException e) {
            throw new IllegalStateException("Nie mogę wygenerować klucza EC P-256", e);
        }
    }

    /** Zapis atomowy (plik tymczasowy + przeniesienie) i prawa tylko dla właściciela — w pliku są klucze prywatne. */
    private void save(List<ECKey> list) {
        try {
            Files.createDirectories(file.getParent());
            Path tmp = Files.createTempFile(file.getParent(), "jwt-", ".tmp");
            try {
                Files.setPosixFilePermissions(tmp, PosixFilePermissions.fromString("rw-------"));
            } catch (UnsupportedOperationException ignored) {
                // Windows: bez praw POSIX
            }
            Files.writeString(tmp, new JWKSet(new ArrayList<JWK>(list)).toString(false));
            Files.move(tmp, file, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
        } catch (IOException e) {
            throw new UncheckedIOException("Nie mogę zapisać kluczy tokenów do " + file, e);
        }
    }
}
