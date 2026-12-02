package movieland.admin;

import com.arangodb.ArangoDatabase;
import com.arangodb.springframework.core.ArangoOperations;
import movieland.config.ArangoConfig;
import movieland.service.ReviewService;
import movieland.service.WatchlistService;
import org.springframework.stereotype.Service;
import java.text.Normalizer;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

// Upiti i izmene u bazi za admin panel: statistika, naslovi, sezone, korisnici i recenzije.
@Service
public class AdminService {
    private final ArangoDatabase db;

    // ReviewService i WatchlistService tražimo da bi kolekcije reviews i watchlist sigurno postojale.
    public AdminService(ArangoOperations operations, ArangoConfig config,
                        ReviewService reviews, WatchlistService watchlist) {
        this.db = operations.driver().db(config.database());
    }

    // Brojevi za kartice na početnoj strani admin panela.
    public Map stats() {
        return db.query("""
            RETURN {
              movies: LENGTH((FOR c IN contents FILTER c.type IN ['Movie', 'Film'] RETURN 1)),
              series: LENGTH((FOR c IN contents FILTER c.type == 'TV series' RETURN 1)),
              users: COLLECTION_COUNT('users'),
              reviews: COLLECTION_COUNT('reviews'),
              average: AVERAGE((FOR r IN reviews RETURN r.rating))
            }
            """, Map.class, Map.of(), null).asListRemaining().get(0);
    }

    // Najnovije recenzije sa nazivom naslova.
    public List<Map> latestReviews(int limit) {
        return db.query("""
            FOR r IN reviews
              SORT r.createdAt DESC
              LIMIT @limit
              LET c = DOCUMENT('contents', r.contentKey)
              RETURN {
                key: r._key, userName: r.userName, rating: r.rating, comment: r.comment,
                stars: SUBSTRING('★★★★★', 0, r.rating), emptyStars: SUBSTRING('★★★★★', 0, 5 - r.rating),
                date: DATE_FORMAT(r.createdAt, '%mmm %d, %yyyy'),
                contentKey: r.contentKey, title: c.title
              }
            """, Map.class, Map.of("limit", limit), null).asListRemaining();
    }

    // Naslovi za tabelu, sa pretragom po nazivu i filterom po tipu ('' / 'movies' / 'series').
    public List<Map> titles(String query, String type) {
        return db.query("""
            FOR c IN contents
              FILTER @query == '' OR CONTAINS(LOWER(c.title), LOWER(@query))
              FILTER @type != 'movies' OR c.type IN ['Movie', 'Film']
              FILTER @type != 'series' OR c.type == 'TV series'
              LET ratings = (FOR r IN reviews FILTER r.contentKey == c._key RETURN r.rating)
              SORT c.title
              RETURN {
                key: c._key, title: c.title, series: c.type == 'TV series',
                releaseYear: c.releaseYear, endYear: c.endYear, posterUrl: c.posterUrl,
                reviewCount: LENGTH(ratings), average: AVERAGE(ratings)
              }
            """, Map.class, Map.of("query", query, "type", type), null).asListRemaining();
    }

    // Jedan naslov za izmenu, sa brojem sezona i epizoda. Vraća null ako ne postoji.
    public Map<String, Object> title(String key) {
        List<Map> found = db.query("""
            LET c = DOCUMENT('contents', @key)
            FILTER c != null
            LET seasonKeys = (FOR s IN seasons FILTER s.seriesKey == c._key RETURN s._key)
            RETURN MERGE(c, {
              seasonCount: LENGTH(seasonKeys),
              episodeCount: LENGTH((FOR e IN episodes FILTER e.seasonKey IN seasonKeys RETURN 1))
            })
            """, Map.class, Map.of("key", key), null).asListRemaining();
        return found.isEmpty() ? null : new LinkedHashMap<String, Object>(found.get(0));
    }

    // Pravi jedinstven ključ iz naslova: "Noćna smena" -> "nocna-smena", a ako je zauzet "nocna-smena-2".
    public String newKey(String title) {
        String slug = Normalizer.normalize(title.toLowerCase().replace("đ", "dj"), Normalizer.Form.NFD)
                .replaceAll("\\p{M}", "")
                .replaceAll("[^a-z0-9]+", "-")
                .replaceAll("^-+|-+$", "");
        if (slug.isEmpty()) {
            slug = "title";
        }
        String key = slug;
        for (int n = 2; db.collection("contents").documentExists(key); n++) {
            key = slug + "-" + n;
        }
        return key;
    }

    public void createTitle(String key, Map<String, Object> doc) {
        Map<String, Object> withKey = new LinkedHashMap<>(doc);
        withKey.put("_key", key);
        db.collection("contents").insertDocument(withKey);
    }

    // Zamenjuje ceo dokument novim podacima iz forme (ključ ostaje isti).
    public void updateTitle(String key, Map<String, Object> doc) {
        db.collection("contents").replaceDocument(key, doc);
    }

    // Dodaje nove sezone i epizode seriji, posle sezona koje već postoje.
    // Sezona bez ijednog naziva epizode se preskače.
    public int addSeasons(String seriesKey, TitleForm form) {
        List<Integer> last = db.query("""
            RETURN MAX((FOR s IN seasons FILTER s.seriesKey == @key RETURN s.seasonNumber)) || 0
            """, Integer.class, Map.of("key", seriesKey), null).asListRemaining();
        int number = last.isEmpty() || last.get(0) == null ? 0 : last.get(0);
        Integer defaultYear = TitleForm.number(form.releaseYear);
        Integer minutes = TitleForm.number(form.episodeMinutes);

        List<Map<String, Object>> seasons = new ArrayList<>();
        List<Map<String, Object>> episodes = new ArrayList<>();
        for (int i = 0; i < form.seasonEpisodes.size(); i++) {
            List<String> titles = form.episodeTitles(i);
            if (titles.isEmpty()) {
                continue;
            }
            number++;
            String seasonKey = seriesKey + "-s" + String.format("%02d", number);
            Integer year = TitleForm.number(form.seasonYears.get(i));

            Map<String, Object> season = new LinkedHashMap<>();
            season.put("_key", seasonKey);
            season.put("seriesKey", seriesKey);
            season.put("seasonNumber", number);
            season.put("releaseYear", year != null ? year : defaultYear);
            seasons.add(season);

            for (int e = 0; e < titles.size(); e++) {
                Map<String, Object> episode = new LinkedHashMap<>();
                episode.put("_key", seasonKey + "e" + String.format("%02d", e + 1));
                episode.put("seasonKey", seasonKey);
                episode.put("episodeNumber", e + 1);
                episode.put("title", titles.get(e));
                episode.put("durationMinutes", minutes);
                episodes.add(episode);
            }
        }
        if (!seasons.isEmpty()) {
            db.collection("seasons").insertDocuments(seasons);
            db.collection("episodes").insertDocuments(episodes);
        }
        return seasons.size();
    }

    // Briše naslov i sve što je vezano za njega: epizode, sezone, recenzije i stavke na Watchlist-ama.
    public void deleteTitle(String key) {
        Map<String, Object> bind = Map.of("key", key);
        db.query("""
            LET seasonKeys = (FOR s IN seasons FILTER s.seriesKey == @key RETURN s._key)
            FOR e IN episodes FILTER e.seasonKey IN seasonKeys REMOVE e IN episodes
            """, Map.class, bind, null);
        db.query("FOR s IN seasons FILTER s.seriesKey == @key REMOVE s IN seasons", Map.class, bind, null);
        db.query("FOR r IN reviews FILTER r.contentKey == @key REMOVE r IN reviews", Map.class, bind, null);
        db.query("FOR w IN watchlist FILTER w.contentKey == @key REMOVE w IN watchlist", Map.class, bind, null);
        db.collection("contents").deleteDocument(key);
    }

    // Korisnici za tabelu, sa brojem recenzija i naslova na Watchlist-i. Admini su prvi.
    public List<Map> users(String query) {
        return db.query("""
            FOR u IN users
              FILTER @query == '' OR CONTAINS(LOWER(u.email), LOWER(@query))
              SORT u.role == 'ADMIN' DESC, u.createdAt DESC
              RETURN {
                email: u.email, initial: UPPER(SUBSTRING(u.email, 0, 1)),
                admin: u.role == 'ADMIN', demo: u.demo == true,
                joined: u.createdAt ? DATE_FORMAT(u.createdAt, '%mmm %d, %yyyy') : '—',
                reviews: LENGTH((FOR r IN reviews FILTER r.userEmail == u.email RETURN 1)),
                watchlist: LENGTH((FOR w IN watchlist FILTER w.userEmail == u.email RETURN 1))
              }
            """, Map.class, Map.of("query", query), null).asListRemaining();
    }

    // Briše recenziju po ključu. Vraća ključ naslova kome je pripadala (ili null ako je nema).
    public String deleteReview(String reviewKey) {
        List<String> removed = db.query("""
            FOR r IN reviews FILTER r._key == @key REMOVE r IN reviews RETURN OLD.contentKey
            """, String.class, Map.of("key", reviewKey), null).asListRemaining();
        return removed.isEmpty() ? null : removed.get(0);
    }
}
