package movieland.service;

import com.arangodb.ArangoDBException;
import com.arangodb.ArangoDatabase;
import com.arangodb.model.PersistentIndexOptions;
import com.arangodb.springframework.core.ArangoOperations;
import movieland.config.ArangoConfig;
import org.springframework.stereotype.Service;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

// Čuva Watchlist korisnika u kolekciji watchlist.
// Jedan dokument = jedan naslov na listi jednog korisnika: userEmail, contentKey i addedAt.
@Service
public class WatchlistService {
    private final ArangoDatabase db;

    // Isti način povezivanja sa bazom kao u CatalogService i UserService.
    public WatchlistService(ArangoOperations operations, ArangoConfig config) {
        this.db = operations.driver().db(config.database());

        // Pri prvom pokretanju aplikacija sama pravi kolekciju watchlist.
        if (!db.collection("watchlist").exists()) {
            db.createCollection("watchlist");
        }

        // Jedinstven indeks: isti naslov ne može dva puta da bude na listi istog korisnika.
        db.collection("watchlist").ensurePersistentIndex(List.of("userEmail", "contentKey"),
                new PersistentIndexOptions().unique(true));
    }

    // Ključevi naslova koje korisnik ima na listi. Za gosta vraća praznu listu.
    // Stranice ih koriste da znaju koje dugme treba da piše "In Watchlist".
    public Set<String> keys(String email) {
        if (email == null) {
            return Set.of();
        }
        return new HashSet<>(db.query("""
            FOR w IN watchlist FILTER w.userEmail == @email RETURN w.contentKey
            """, String.class, Map.of("email", email), null).asListRemaining());
    }

    // Naslovi sa liste za stranicu /watchlist, poslednje dodati prvi.
    public List<Map> titles(String email) {
        return db.query("""
            FOR w IN watchlist FILTER w.userEmail == @email
              SORT w.addedAt DESC
              LET c = DOCUMENT('contents', w.contentKey)
              FILTER c != null
              RETURN KEEP(c, '_key', 'title', 'type', 'releaseYear', 'posterUrl')
            """, Map.class, Map.of("email", email), null).asListRemaining();
    }

    // Broj naslova na listi, za brojač pored dugmeta Watchlist u zaglavlju.
    // AQL traži dvostruke zagrade kad je podupit argument funkcije: LENGTH((FOR ...)).
    public int count(String email) {
        List<Integer> result = db.query("""
            RETURN LENGTH((FOR w IN watchlist FILTER w.userEmail == @email RETURN 1))
            """, Integer.class, Map.of("email", email), null).asListRemaining();
        return result.isEmpty() ? 0 : result.get(0);
    }

    // Dodaje naslov na listu. Vraća false ako naslov sa tim ključem ne postoji.
    // UPSERT ne pravi duplikat ako je naslov već na listi.
    public boolean add(String email, String contentKey) {
        try {
            List<Boolean> result = db.query("""
                LET c = DOCUMENT('contents', @contentKey)
                FILTER c != null
                UPSERT { userEmail: @email, contentKey: @contentKey }
                  INSERT { userEmail: @email, contentKey: @contentKey, addedAt: DATE_ISO8601(DATE_NOW()) }
                  UPDATE {} IN watchlist
                RETURN true
                """, Boolean.class, Map.of("email", email, "contentKey", contentKey), null).asListRemaining();
            return !result.isEmpty();
        } catch (ArangoDBException e) {
            // Dva brza klika mogu da pokušaju isti upis u isto vreme.
            // Jedinstven indeks tada odbije drugi upis, a naslov je već na listi.
            if (e.getErrorNum() != null && e.getErrorNum() == 1210) {
                return true;
            }
            throw e;
        }
    }

    // Uklanja naslov sa liste. Ako ga nije bilo na listi, ništa se ne menja.
    public void remove(String email, String contentKey) {
        db.query("""
            FOR w IN watchlist
              FILTER w.userEmail == @email AND w.contentKey == @contentKey
              REMOVE w IN watchlist
            """, Map.class, Map.of("email", email, "contentKey", contentKey), null);
    }
}
