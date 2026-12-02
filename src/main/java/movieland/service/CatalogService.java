package movieland.service;

import com.arangodb.ArangoDatabase;
import com.arangodb.springframework.core.ArangoOperations;
import movieland.config.ArangoConfig;
import org.springframework.stereotype.Service;
import java.util.List;
import java.util.Map;

@Service
public class CatalogService {
    private final ArangoDatabase db;

    // Koristimo klijenta koji već pripada Spring-u i bazu iz konfiguracije.
    public CatalogService(ArangoOperations operations, ArangoConfig config) {
        db = operations.driver().db(config.database());
    }

    public List<Map> genres() {
        return db.query("""
            FOR g IN genres SORT g.name RETURN KEEP(g, '_key', 'name')
            """, Map.class, Map.of(), null).asListRemaining();
    }

    public List<Map> catalog(String title, String category) {
        return catalog(title, category, "");
    }

    public List<Map> catalog(String title, String category, String genre) {
        return db.query("""
            FOR c IN contents
              FILTER @title == '' OR CONTAINS(LOWER(c.title), LOWER(@title))
              FILTER @category != 'filmovi' OR c.type IN ['Movie','Film']
              FILTER @category != 'serije' OR c.type == 'TV series'
              FILTER @genre == '' OR @genre IN NOT_NULL(c.genreKeys, [])
              // Prosečna ocena iz kolekcije reviews (koristi se za kategoriju Top Rated).
              LET score = AVERAGE((FOR r IN reviews FILTER r.contentKey == c._key RETURN r.rating))
              SORT (@category == 'najbolje-ocenjeno' ? score : 0) DESC, c.title
              RETURN KEEP(c, '_key', 'title', 'type', 'releaseYear', 'posterUrl')
            """, Map.class, Map.of("title", title, "category", category, "genre", genre), null).asListRemaining();
    }

    public Map details(String key, String season, String episode) {
        // Izbor epizode je ograničen na izabranu sezonu, a sezone na ovu seriju.
        var rows = db.query("""
            FOR c IN contents FILTER c._key == @key
              LET ss = (FOR s IN seasons FILTER c.type == 'TV series' AND s.seriesKey == c._key SORT s.seasonNumber RETURN s)
              LET s = FIRST(FOR item IN ss SORT (item._key == @season) DESC, item.seasonNumber RETURN item)
              LET es = (FOR e IN episodes FILTER s != null AND e.seasonKey == s._key SORT e.episodeNumber RETURN e)
              LET ep = FIRST(FOR item IN es SORT (item._key == @episode) DESC, item.episodeNumber RETURN item)
              // Recenzije iz kolekcije reviews, najnovije prve. Email autora se ne šalje šablonu.
              LET titleReviews = (
                FOR r IN reviews FILTER r.contentKey == c._key
                  SORT r.createdAt DESC
                  RETURN {
                    key: r._key,
                    userName: r.userName,
                    initial: UPPER(SUBSTRING(r.userName, 0, 1)),
                    rating: r.rating,
                    stars: SUBSTRING('★★★★★', 0, r.rating),
                    emptyStars: SUBSTRING('★★★★★', 0, 5 - r.rating),
                    comment: r.comment,
                    date: DATE_FORMAT(r.createdAt, '%mmm %d, %yyyy'),
                    edited: r.updatedAt != null
                  }
              )
              LET genreNames = (
                FOR key IN NOT_NULL(c.genreKeys, [])
                  LET genre = DOCUMENT('genres', key)
                  FILTER genre != null
                  RETURN genre.name
              )
              RETURN {c: MERGE(c, {genre: NOT_NULL(c.genre, genreNames)}), ss, s, es, ep,
                      reviews: titleReviews, average: AVERAGE(titleReviews[*].rating)}
            """, Map.class, Map.of("key", key, "season", season, "episode", episode), null).asListRemaining();
        return rows.isEmpty() ? null : rows.get(0);
    }
}
