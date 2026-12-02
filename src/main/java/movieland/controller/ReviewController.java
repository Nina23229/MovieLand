package movieland.controller;

import movieland.service.ReviewService;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import org.springframework.web.util.UriComponentsBuilder;
import java.security.Principal;

// Objavljivanje, izmena i brisanje recenzija (forma na stranici naslova, details.html).
// SecurityConfig dozvoljava ove zahteve samo prijavljenim korisnicima.
@Controller
public class ReviewController {
    private static final int MIN_COMMENT = 3;
    private static final int MAX_COMMENT = 2000;

    private final ReviewService reviews;

    public ReviewController(ReviewService reviews) {
        this.reviews = reviews;
    }

    @PostMapping("/content/{key}/reviews")
    public String save(@PathVariable String key,
                       @RequestParam(defaultValue = "0") int rating,
                       @RequestParam(defaultValue = "") String comment,
                       @RequestParam(defaultValue = "") String season,
                       @RequestParam(defaultValue = "") String episode,
                       Principal principal, RedirectAttributes redirect) {
        if (!reviews.contentExists(key)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND);
        }
        comment = comment.trim();

        // Proveravamo ocenu i tekst. Kod greške vraćamo korisnika na formu sa porukom i njegovim tekstom.
        String error = null;
        if (rating < 1 || rating > 5) {
            error = "Choose a rating from 1 to 5 stars.";
        } else if (comment.length() < MIN_COMMENT) {
            error = "Write a few words about this title.";
        } else if (comment.length() > MAX_COMMENT) {
            error = "Your review can have at most " + MAX_COMMENT + " characters.";
        }
        if (error != null) {
            redirect.addFlashAttribute("reviewError", error);
            redirect.addFlashAttribute("reviewRating", rating);
            redirect.addFlashAttribute("reviewComment", comment);
            return backToTitle(key, season, episode);
        }

        String email = principal.getName();
        boolean created = reviews.save(email, displayName(email), key, rating, comment);
        redirect.addFlashAttribute("reviewSuccess",
                created ? "Your review has been posted." : "Your review has been updated.");
        return backToTitle(key, season, episode);
    }

    @PostMapping("/content/{key}/reviews/delete")
    public String delete(@PathVariable String key,
                         @RequestParam(defaultValue = "") String season,
                         @RequestParam(defaultValue = "") String episode,
                         Principal principal, RedirectAttributes redirect) {
        if (!reviews.contentExists(key)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND);
        }
        reviews.delete(principal.getName(), key);
        redirect.addFlashAttribute("reviewSuccess", "Your review has been deleted.");
        return backToTitle(key, season, episode);
    }

    // Ime koje se prikazuje uz recenziju: deo emaila pre @ (ana.petrovic@mail.com -> ana.petrovic).
    private String displayName(String email) {
        int at = email.indexOf('@');
        return at > 0 ? email.substring(0, at) : email;
    }

    // Vraća korisnika na isti naslov, istu sezonu i epizodu, i to na deo sa recenzijama.
    private String backToTitle(String key, String season, String episode) {
        UriComponentsBuilder url = UriComponentsBuilder.fromPath("/content/{key}");
        if (!season.isBlank()) url.queryParam("season", season);
        if (!episode.isBlank()) url.queryParam("episode", episode);
        return "redirect:" + url.fragment("recenzije").buildAndExpand(key).encode().toUriString();
    }
}
