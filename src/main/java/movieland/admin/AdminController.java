package movieland.admin;

import jakarta.servlet.http.HttpServletRequest;
import movieland.service.CatalogService;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.WebDataBinder;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.InitBinder;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import java.io.IOException;
import java.util.Arrays;
import java.util.List;
import java.util.Map;

// Admin panel: početna sa statistikom, naslovi (dodavanje, izmena, brisanje), korisnici i brisanje recenzija.
// SecurityConfig pušta na /admin/** samo korisnike sa ulogom ADMIN.
@Controller
public class AdminController {
    private final CatalogService catalog;
    private final AdminService admin;
    private final PosterStorage posters;

    public AdminController(CatalogService catalog, AdminService admin, PosterStorage posters) {
        this.catalog = catalog;
        this.admin = admin;
        this.posters = posters;
    }

    // Žanrovi za meni u zaglavlju i za checkbox-ove u formi.
    @ModelAttribute("catalogGenres")
    public List<Map> catalogGenres() {
        return catalog.genres();
    }

    // Forma se puni direktno u javna polja TitleForm-a.
    // Sezone se ne pune automatski, nego u readSeasons (zbog zareza u nazivima epizoda).
    @InitBinder("form")
    public void initForm(WebDataBinder binder) {
        binder.initDirectFieldAccess();
        binder.setDisallowedFields("seasonYears", "seasonEpisodes");
    }

    @GetMapping("/admin")
    public String dashboard(Model model) {
        model.addAttribute("stats", admin.stats());
        model.addAttribute("latestReviews", admin.latestReviews(6));
        model.addAttribute("active", "dashboard");
        return "admin/dashboard";
    }

    @GetMapping("/admin/titles")
    public String titles(@RequestParam(defaultValue = "") String q,
                         @RequestParam(defaultValue = "") String type, Model model) {
        model.addAttribute("titles", admin.titles(q.trim(), type));
        model.addAttribute("q", q);
        model.addAttribute("type", type);
        model.addAttribute("active", "titles");
        return "admin/titles";
    }

    @GetMapping("/admin/titles/new")
    public String newTitle(@RequestParam(defaultValue = "") String type, Model model) {
        TitleForm form = new TitleForm();
        if ("series".equals(type)) {
            form.type = TitleForm.SERIES;
        }
        // Nova serija odmah dobija jedan prazan blok za prvu sezonu.
        form.seasonYears.add("");
        form.seasonEpisodes.add("");
        return showForm(model, form, Map.of(), null);
    }

    @PostMapping("/admin/titles")
    public String create(@ModelAttribute("form") TitleForm form,
                         @RequestParam(required = false) MultipartFile posterFile,
                         HttpServletRequest request, Model model, RedirectAttributes redirect) throws IOException {
        readSeasons(form, request);
        Map<String, String> errors = errors(form, posterFile);
        if (!errors.isEmpty()) {
            return showForm(model, form, errors, null);
        }

        String key = admin.newKey(form.title);
        String posterUrl = hasFile(posterFile) ? posters.save(posterFile, key) : null;
        admin.createTitle(key, form.toDocument(posterUrl));
        if (form.isSeries()) {
            admin.addSeasons(key, form);
        }
        redirect.addFlashAttribute("success", "“" + form.title.trim() + "” has been added.");
        return "redirect:/admin/titles";
    }

    @GetMapping("/admin/titles/{key}/edit")
    public String edit(@PathVariable String key, Model model) {
        Map<String, Object> existing = existing(key);
        return showForm(model, TitleForm.from(existing), Map.of(), existing);
    }

    @PostMapping("/admin/titles/{key}")
    public String update(@PathVariable String key, @ModelAttribute("form") TitleForm form,
                         @RequestParam(required = false) MultipartFile posterFile,
                         @RequestParam(defaultValue = "false") boolean removePoster,
                         HttpServletRequest request, Model model, RedirectAttributes redirect) throws IOException {
        Map<String, Object> existing = existing(key);
        readSeasons(form, request);
        Map<String, String> errors = errors(form, posterFile);
        if (!errors.isEmpty()) {
            return showForm(model, form, errors, existing);
        }

        // Poster: nova slika zamenjuje staru, "Remove poster" je briše, inače ostaje stara.
        String posterUrl = (String) existing.get("posterUrl");
        if (hasFile(posterFile)) {
            posters.delete(posterUrl);
            posterUrl = posters.save(posterFile, key);
        } else if (removePoster) {
            posters.delete(posterUrl);
            posterUrl = null;
        }

        admin.updateTitle(key, form.toDocument(posterUrl));
        if (form.isSeries()) {
            admin.addSeasons(key, form);
        }
        redirect.addFlashAttribute("success", "“" + form.title.trim() + "” has been updated.");
        return "redirect:/admin/titles";
    }

    @PostMapping("/admin/titles/{key}/delete")
    public String delete(@PathVariable String key, RedirectAttributes redirect) {
        Map<String, Object> existing = existing(key);
        admin.deleteTitle(key);
        posters.delete((String) existing.get("posterUrl"));
        redirect.addFlashAttribute("success", "“" + existing.get("title") + "” has been deleted.");
        return "redirect:/admin/titles";
    }

    @GetMapping("/admin/users")
    public String users(@RequestParam(defaultValue = "") String q, Model model) {
        model.addAttribute("users", admin.users(q.trim()));
        model.addAttribute("q", q);
        model.addAttribute("active", "users");
        return "admin/users";
    }

    // Brisanje neprikladne recenzije. Dugme je na stranici naslova i na početnoj strani admin panela.
    @PostMapping("/admin/reviews/{key}/delete")
    public String deleteReview(@PathVariable String key,
                               @RequestParam(defaultValue = "") String returnTo, RedirectAttributes redirect) {
        String contentKey = admin.deleteReview(key);
        if ("dashboard".equals(returnTo) || contentKey == null) {
            redirect.addFlashAttribute("success", "The review has been deleted.");
            return "redirect:/admin";
        }
        redirect.addFlashAttribute("reviewSuccess", "The review has been deleted.");
        return "redirect:/content/" + contentKey + "#recenzije";
    }

    private String showForm(Model model, TitleForm form, Map<String, String> errors, Map<String, Object> existing) {
        model.addAttribute("form", form);
        model.addAttribute("errors", errors);
        model.addAttribute("existing", existing);   // null = nov naslov
        model.addAttribute("active", existing == null ? "new" : "titles");
        return "admin/title-form";
    }

    private Map<String, Object> existing(String key) {
        Map<String, Object> existing = admin.title(key);
        if (existing == null) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND);
        }
        return existing;
    }

    private Map<String, String> errors(TitleForm form, MultipartFile posterFile) {
        Map<String, String> errors = form.validate();
        String posterError = posters.check(posterFile);
        if (posterError != null) {
            errors.put("posterFile", posterError);
        }
        return errors;
    }

    // Sezone čitamo direktno iz zahteva: svaki blok sezone šalje jedno polje seasonYears i jedno seasonEpisodes.
    private void readSeasons(TitleForm form, HttpServletRequest request) {
        String[] years = request.getParameterValues("seasonYears");
        String[] episodes = request.getParameterValues("seasonEpisodes");
        if (years != null && episodes != null && years.length == episodes.length) {
            form.seasonYears = Arrays.asList(years);
            form.seasonEpisodes = Arrays.asList(episodes);
        }
    }

    private boolean hasFile(MultipartFile file) {
        return file != null && !file.isEmpty();
    }
}
