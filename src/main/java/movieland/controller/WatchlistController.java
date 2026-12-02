package movieland.controller;

import movieland.service.CatalogService;
import movieland.service.WatchlistService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.ResponseBody;
import java.security.Principal;
import java.util.List;
import java.util.Map;

// Stranica /watchlist i dodavanje/uklanjanje naslova sa liste.
// Dugmad šalju zahteve iz watchlist.js, pa se stranica ne učitava ponovo.
@Controller
public class WatchlistController {
    private final CatalogService catalog;
    private final WatchlistService watchlist;

    public WatchlistController(CatalogService catalog, WatchlistService watchlist) {
        this.catalog = catalog;
        this.watchlist = watchlist;
    }

    // Kao u ostalim kontrolerima: žanrovi za meni u zaglavlju.
    @ModelAttribute("catalogGenres")
    public List<Map> catalogGenres() {
        return catalog.genres();
    }

    // Stranica sa listom. SecurityConfig je dozvoljava samo prijavljenima.
    @GetMapping("/watchlist")
    public String page(Principal principal, Model model) {
        model.addAttribute("titles", watchlist.titles(principal.getName()));
        return "my-watchlist";
    }

    // Dodaje naslov na listu prijavljenog korisnika.
    @PostMapping("/api/watchlist/{key}")
    @ResponseBody
    public ResponseEntity<Map<String, Object>> add(@PathVariable String key, Principal principal) {
        // Gost ne može da ima listu. watchlist.js tada prikazuje poruku da se prijavi.
        if (principal == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(Map.of("error", "login-required"));
        }
        if (!watchlist.add(principal.getName(), key)) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body(Map.of("error", "not-found"));
        }
        return ResponseEntity.ok(Map.of("inWatchlist", true, "count", watchlist.count(principal.getName())));
    }

    // Uklanja naslov sa liste prijavljenog korisnika.
    @DeleteMapping("/api/watchlist/{key}")
    @ResponseBody
    public ResponseEntity<Map<String, Object>> remove(@PathVariable String key, Principal principal) {
        if (principal == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(Map.of("error", "login-required"));
        }
        watchlist.remove(principal.getName(), key);
        return ResponseEntity.ok(Map.of("inWatchlist", false, "count", watchlist.count(principal.getName())));
    }
}
