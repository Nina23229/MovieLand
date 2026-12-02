package movieland.admin;

import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;

// Postere iz foldera uploads/posters prikazuje na adresi /uploads/posters/...
@Configuration
public class WebConfig implements WebMvcConfigurer {

    @Override
    public void addResourceHandlers(ResourceHandlerRegistry registry) {
        try {
            // Folder mora da postoji, da bi adresa foldera imala "/" na kraju.
            Files.createDirectories(PosterStorage.FOLDER);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
        registry.addResourceHandler("/uploads/posters/**")
                .addResourceLocations(PosterStorage.FOLDER.toUri().toString());
    }
}
