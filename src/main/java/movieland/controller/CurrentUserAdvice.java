package movieland.controller;

import movieland.service.WatchlistService;
import org.springframework.security.core.Authentication;
import java.security.Principal;
import java.util.Set;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ModelAttribute;

// Svakoj stranici šalje podatke o prijavljenom korisniku.
// Zaglavlje (header.html) po currentUser bira da li prikazuje "Log In / Sign Up" ili "Log Out",
// a dugmad za Watchlist po watchlistKeys znaju koji naslovi su već na listi.
@ControllerAdvice
public class CurrentUserAdvice {
    private final WatchlistService watchlist;

    public CurrentUserAdvice(WatchlistService watchlist) {
        this.watchlist = watchlist;
    }

    // Email prijavljenog korisnika ili null za gosta.
    @ModelAttribute("currentUser")
    public String currentUser(Principal principal) {
        return principal == null ? null : principal.getName();
    }

    // Da li je prijavljen korisnik admin (uloga ADMIN iz baze). Zaglavlje tada prikazuje link do admin panela,
    // a stranica naslova dugme za brisanje recenzija.
    @ModelAttribute("isAdmin")
    public boolean isAdmin(Principal principal) {
        return principal instanceof Authentication authentication
                && authentication.getAuthorities().stream()
                        .anyMatch(authority -> "ROLE_ADMIN".equals(authority.getAuthority()));
    }

    // Ključevi naslova na listi prijavljenog korisnika. Gost dobija praznu listu.
    @ModelAttribute("watchlistKeys")
    public Set<String> watchlistKeys(Principal principal) {
        return watchlist.keys(principal == null ? null : principal.getName());
    }
}
