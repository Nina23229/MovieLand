package movieland.controller;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
public class AccountController {
    private final movieland.service.CatalogService catalog;

    public AccountController(movieland.service.CatalogService catalog) {
        this.catalog = catalog;
    }

    @org.springframework.web.bind.annotation.ModelAttribute("catalogGenres")
    public java.util.List<java.util.Map> catalogGenres() {
        return catalog.genres();
    }


    @GetMapping("/login")
    public String login(Model model) {
        model.addAttribute("registration", false);
        return "account";
    }

    @GetMapping("/registracija")
    public String register(Model model) {
        model.addAttribute("registration", true);
        return "account";
    }
}