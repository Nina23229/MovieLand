package movieland.controller;

import movieland.service.CatalogService;
import movieland.service.ReviewService;
import java.security.Principal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

// Spring prepoznaje ovu klasu kao kontroler za prikaz stranica.
@Controller
public class HomeController {
    private final CatalogService catalog;
    private final ReviewService reviews;

    // Spring prosleđuje servise koji čitaju podatke iz baze.
    public HomeController(CatalogService catalog, ReviewService reviews) {
        this.catalog = catalog;
        this.reviews = reviews;
    }

    // Učitava listu žanrova za meni u zaglavlju.
    @ModelAttribute("catalogGenres")
    public java.util.List<java.util.Map> catalogGenres() {
        return catalog.genres();
    }

    // Početna i pretraga koriste isti šablon. Prazan parametar znači da taj filter nije izabran.
    @GetMapping({"/", "/pretraga"})
    public String home(@RequestParam(defaultValue = "") String title,
                       @RequestParam(defaultValue = "") String kategorija,
                       @RequestParam(defaultValue = "") String genre,
                       @ModelAttribute("catalogGenres") java.util.List<java.util.Map> genres, Model model) {
        // Prosleđuje filtrirane naslove šablonu za kartice.
        model.addAttribute("titles", catalog.catalog(title.trim(), kategorija, genre));
        // Pronalazi naziv žanra po ključu da bi ga prikazao iznad kartica.
        genres.stream().filter(item -> genre.equals(item.get("_key"))).findFirst()
                .ifPresent(item -> model.addAttribute("selectedGenre", item.get("name")));
        return "index";
    }

    // Ključ naslova je u putanji. Sezona i epizoda dolaze iz parametara URL-a.
    @GetMapping("/content/{key}")
    public String details(@PathVariable String key, @RequestParam(defaultValue = "") String season,
                          @RequestParam(defaultValue = "") String episode, Principal principal, Model model) {
        var data = catalog.details(key, season, episode);
        // Za nepoznat naslov vraća HTTP 404.
        if (data == null) throw new ResponseStatusException(HttpStatus.NOT_FOUND);
        // Prosleđuje podatke o naslovu, sezonama i epizodama šablonu details.html.
        model.addAllAttributes(data);
        // Recenzija prijavljenog korisnika, da bi forma bila popunjena za izmenu (gost dobija null).
        model.addAttribute("myReview", reviews.findMine(principal == null ? null : principal.getName(), key));
        return "details";
    }
}
