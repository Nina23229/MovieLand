package movieland.controller;

import movieland.service.CatalogService;
import movieland.service.UserService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;

// Obrađuje poslatu formu za registraciju (POST /registracija).
// Prikaz prazne forme (GET /registracija) ostaje u AccountController-u.
@Controller
public class RegistrationController {
    private final CatalogService catalog;
    private final UserService users;

    public RegistrationController(CatalogService catalog, UserService users) {
        this.catalog = catalog;
        this.users = users;
    }

    // Kao u ostalim kontrolerima: žanrovi za meni u zaglavlju.
    @ModelAttribute("catalogGenres")
    public List<Map> catalogGenres() {
        return catalog.genres();
    }

    @PostMapping("/registracija")
    public String register(@RequestParam(defaultValue = "") String email,
                           @RequestParam(defaultValue = "") String password,
                           @RequestParam(defaultValue = "") String confirmPassword,
                           Model model, RedirectAttributes redirect) {
        // Email čuvamo bez razmaka i malim slovima, da Ana@mail.com i ana@mail.com budu isti nalog.
        email = email.trim().toLowerCase();

        // Proveravamo redom i pamtimo prvu grešku.
        String error = null;
        if (!email.matches("[^@\\s]+@[^@\\s]+\\.[^@\\s]+")) {
            error = "Enter a valid email address.";
        } else if (password.length() < 8) {
            error = "Password must be at least 8 characters long.";
        } else if (password.getBytes(StandardCharsets.UTF_8).length > 72) {
            // BCrypt prima najviše 72 bajta. Slova kao š i ž zauzimaju po 2 bajta.
            error = "Password is too long.";
        } else if (!password.equals(confirmPassword)) {
            error = "Passwords do not match.";
        } else if (users.emailExists(email)) {
            error = "An account with this email already exists.";
        }

        // Ako postoji greška, vraćamo istu formu sa porukom i već upisanim emailom.
        if (error != null) {
            model.addAttribute("registration", true);
            model.addAttribute("error", error);
            model.addAttribute("email", email);
            return "account";
        }

        // Sve je u redu: čuvamo korisnika i šaljemo ga na prijavu sa porukom o uspehu.
        users.register(email, password);
        redirect.addFlashAttribute("success", "Your account has been created. You can now log in.");
        return "redirect:/login";
    }
}
