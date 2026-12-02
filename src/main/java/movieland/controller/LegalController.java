package movieland.controller;

import movieland.service.CatalogService;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import java.util.List;
import java.util.Map;

// Stranice iz footera: uslovi korišćenja i politika privatnosti.
@Controller
public class LegalController {
    private final CatalogService catalog;

    public LegalController(CatalogService catalog) {
        this.catalog = catalog;
    }

    // Kao u ostalim kontrolerima: žanrovi za meni u zaglavlju.
    @ModelAttribute("catalogGenres")
    public List<Map> catalogGenres() {
        return catalog.genres();
    }

    @GetMapping("/uslovi-koriscenja")
    public String terms() {
        return "terms";
    }

    @GetMapping("/politika-privatnosti")
    public String privacy() {
        return "privacy";
    }
}
