package pl.nauka.images;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.CacheControl;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

import java.nio.file.Path;
import java.time.Duration;

/**
 * /obrazy/** — najpierw obrazki wgrane przez rodzica (IMAGES_DIR), potem dołączone do aplikacji (apps/obrazy/:
 * flagi, mapa Europy, obrazki do angielskiego). Znacznik w pytaniu: [obraz flagi/pl.svg] albo [obraz kot.png].
 */
@Configuration
public class ImageResources implements WebMvcConfigurer {

    private final String imagesDir;
    private final String staticDir;

    public ImageResources(@Value("${nauka.images.dir}") String imagesDir,
                          @Value("${STATIC_DIR:file:/srv/static/}") String staticDir) {
        this.imagesDir = imagesDir;
        this.staticDir = staticDir.endsWith("/") ? staticDir : staticDir + "/";
    }

    @Override
    public void addResourceHandlers(ResourceHandlerRegistry registry) {
        registry.addResourceHandler("/obrazy/**")
            .addResourceLocations(uploadsLocation(), staticDir + "apps/obrazy/")
            .setCacheControl(CacheControl.maxAge(Duration.ofDays(1)));
    }

    /** Katalog może jeszcze nie istnieć — wtedy toUri() nie dopisuje "/", a bez niego Spring szuka piętro wyżej. */
    private String uploadsLocation() {
        String uri = Path.of(imagesDir).toAbsolutePath().normalize().toUri().toString();
        return uri.endsWith("/") ? uri : uri + "/";
    }
}
