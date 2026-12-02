package movieland.controller;

import movieland.service.CatalogService;
import movieland.service.UserService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import java.security.Principal;
import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.List;
import java.util.Locale;
import java.util.Map;

// Prikazuje stranicu profila prijavljenog korisnika (GET /profil).
// SecurityConfig dozvoljava ovu stranicu samo prijavljenima, pa principal nikad nije null.
@Controller
public class ProfileController {
    // Datum registracije prikazujemo kao "December 2, 2026".
    private static final DateTimeFormatter DATE =
            DateTimeFormatter.ofPattern("MMMM d, yyyy", Locale.ENGLISH);

    private final CatalogService catalog;
    private final UserService users;

    public ProfileController(CatalogService catalog, UserService users) {
        this.catalog = catalog;
        this.users = users;
    }

    // Kao u ostalim kontrolerima: žanrovi za meni u zaglavlju.
    @ModelAttribute("catalogGenres")
    public List<Map> catalogGenres() {
        return catalog.genres();
    }

    @GetMapping("/profil")
    public String profile(Principal principal, Model model) {
        Map<String, Object> user = users.findProfile(principal.getName());
        // Ako je nalog u međuvremenu obrisan iz baze, vraćamo korisnika na početnu.
        if (user == null) {
            return "redirect:/";
        }

        String email = (String) user.get("email");
        model.addAttribute("email", email);
        model.addAttribute("initial", email.substring(0, 1).toUpperCase(Locale.ROOT));
        model.addAttribute("role", "ADMIN".equals(user.get("role")) ? "Administrator" : "Member");
        model.addAttribute("memberSince", formatDate(user.get("createdAt")));
        return "profile";
    }

    // createdAt je u bazi sačuvan kao tekst (npr. 2026-12-02T09:10:00Z).
    private String formatDate(Object value) {
        if (value == null) {
            return "Unknown";
        }
        try {
            return DATE.format(Instant.parse(value.toString()).atZone(ZoneId.systemDefault()));
        } catch (DateTimeParseException e) {
            return "Unknown";
        }
    }
}
