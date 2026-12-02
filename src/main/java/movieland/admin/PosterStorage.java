package movieland.admin;

import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;

// Čuva postere koje admin otpremi u folder uploads/posters (u folderu projekta).
// Slike su dostupne na adresi /uploads/posters/..., što podešava WebConfig.
@Service
public class PosterStorage {
    public static final Path FOLDER = Path.of("uploads", "posters").toAbsolutePath();
    public static final long MAX_BYTES = 5 * 1024 * 1024;
    private static final String URL_PREFIX = "/uploads/posters/";

    // Dozvoljeni tipovi slika i ekstenzija pod kojom se čuvaju.
    private static final Map<String, String> TYPES = Map.of(
            "image/jpeg", "jpg",
            "image/png", "png",
            "image/webp", "webp");

    // Vraća poruku o grešci ili null ako je fajl u redu (ili nije izabran).
    public String check(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            return null;
        }
        if (!TYPES.containsKey(file.getContentType())) {
            return "The poster must be a JPG, PNG or WEBP image.";
        }
        if (file.getSize() > MAX_BYTES) {
            return "The poster can be at most 5 MB.";
        }
        return null;
    }

    // Snima sliku i vraća adresu za posterUrl. Ime fajla počinje ključem naslova.
    public String save(MultipartFile file, String titleKey) throws IOException {
        Files.createDirectories(FOLDER);
        String name = titleKey + "-" + System.currentTimeMillis() + "." + TYPES.get(file.getContentType());
        file.transferTo(FOLDER.resolve(name));
        return URL_PREFIX + name;
    }

    // Briše otpremljenu sliku. Slike koje su došle sa uvezenim podacima (/images/...) ne dira.
    public void delete(String posterUrl) {
        if (posterUrl == null || !posterUrl.startsWith(URL_PREFIX)) {
            return;
        }
        try {
            Path file = FOLDER.resolve(posterUrl.substring(URL_PREFIX.length())).normalize();
            if (file.startsWith(FOLDER)) {
                Files.deleteIfExists(file);
            }
        } catch (IOException e) {
            System.out.println("Poster nije obrisan: " + posterUrl);
        }
    }
}
