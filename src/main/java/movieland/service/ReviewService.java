package movieland.service;

import com.arangodb.ArangoDatabase;
import com.arangodb.model.PersistentIndexOptions;
import com.arangodb.springframework.core.ArangoOperations;
import movieland.config.ArangoConfig;
import org.springframework.stereotype.Service;
import java.util.List;
import java.util.Map;

// Čuva recenzije u kolekciji reviews.
// Jedan dokument = jedna recenzija jednog korisnika za jedan naslov:
// userEmail, userName, contentKey, rating (1–5), comment, createdAt i updatedAt.
// Recenzije za stranicu naslova čita CatalogService.details().
@Service
public class ReviewService {
    private final ArangoDatabase db;

    public ReviewService(ArangoOperations operations, ArangoConfig config) {
        this.db = operations.driver().db(config.database());

        // Pri prvom pokretanju aplikacija sama pravi kolekciju reviews.
        if (!db.collection("reviews").exists()) {
            db.createCollection("reviews");
        }

        // Jedan korisnik ima najviše jednu recenziju po naslovu (drugo slanje je izmena).
        db.collection("reviews").ensurePersistentIndex(List.of("userEmail", "contentKey"),
                new PersistentIndexOptions().unique(true));
        // Ubrzava traženje svih recenzija jednog naslova.
        db.collection("reviews").ensurePersistentIndex(List.of("contentKey"), new PersistentIndexOptions());
    }

    // Da li naslov sa ovim ključem postoji.
    public boolean contentExists(String contentKey) {
        List<Boolean> result = db.query("""
            RETURN DOCUMENT('contents', @contentKey) != null
            """, Boolean.class, Map.of("contentKey", contentKey), null).asListRemaining();
        return !result.isEmpty() && result.get(0);
    }

    // Recenzija prijavljenog korisnika za ovaj naslov ili null. Forma je koristi za izmenu.
    public Map findMine(String email, String contentKey) {
        if (email == null) {
            return null;
        }
        List<Map> found = db.query("""
            FOR r IN reviews
              FILTER r.userEmail == @email AND r.contentKey == @contentKey
              LIMIT 1
              RETURN KEEP(r, 'rating', 'comment')
            """, Map.class, Map.of("email", email, "contentKey", contentKey), null).asListRemaining();
        return found.isEmpty() ? null : found.get(0);
    }

    // Upisuje novu recenziju ili menja postojeću. Vraća true ako je recenzija nova.
    public boolean save(String email, String userName, String contentKey, int rating, String comment) {
        List<Boolean> result = db.query("""
            UPSERT { userEmail: @email, contentKey: @contentKey }
              INSERT { userEmail: @email, userName: @userName, contentKey: @contentKey,
                       rating: @rating, comment: @comment, createdAt: DATE_ISO8601(DATE_NOW()) }
              UPDATE { rating: @rating, comment: @comment, updatedAt: DATE_ISO8601(DATE_NOW()) }
              IN reviews
            RETURN OLD == null
            """, Boolean.class, Map.of("email", email, "userName", userName, "contentKey", contentKey,
                        "rating", rating, "comment", comment), null).asListRemaining();
        return !result.isEmpty() && result.get(0);
    }

    // Briše recenziju prijavljenog korisnika za ovaj naslov.
    public void delete(String email, String contentKey) {
        db.query("""
            FOR r IN reviews
              FILTER r.userEmail == @email AND r.contentKey == @contentKey
              REMOVE r IN reviews
            """, Map.class, Map.of("email", email, "contentKey", contentKey), null);
    }
}
