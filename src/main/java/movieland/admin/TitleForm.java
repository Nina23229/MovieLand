package movieland.admin;

import java.time.Year;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

// Podaci iz admin forme za film ili seriju.
// Polja su javna i tekstualna: tako forma posle greške prikazuje tačno ono što je admin upisao.
// AdminController ih popunjava iz forme (initDirectFieldAccess), a toDocument() pravi dokument za bazu.
public class TitleForm {
    public static final String MOVIE = "Film";
    public static final String SERIES = "TV series";

    public String type = MOVIE;
    public String title = "";
    public String releaseYear = "";
    public String endYear = "";
    public String durationMinutes = "";
    public List<String> genreKeys = new ArrayList<>();
    public String description = "";
    public String director = "";
    public String actors = "";
    public String producers = "";
    public String production = "";
    public String sourceUrl = "";

    // Nove sezone serije: godina i nazivi epizoda (jedan naziv po redu) za svaku sezonu.
    // Ne popunjava ih Spring, nego AdminController (vidi readSeasons), da se zarez u nazivu ne bi tumačio kao separator.
    public String episodeMinutes = "";
    public List<String> seasonYears = new ArrayList<>();
    public List<String> seasonEpisodes = new ArrayList<>();

    public boolean isSeries() {
        return SERIES.equals(type);
    }

    // Popunjava formu iz postojećeg dokumenta (za izmenu naslova).
    @SuppressWarnings("unchecked")
    public static TitleForm from(Map<String, Object> doc) {
        TitleForm form = new TitleForm();
        form.type = SERIES.equals(doc.get("type")) ? SERIES : MOVIE;
        form.title = text(doc.get("title"));
        form.releaseYear = text(doc.get("releaseYear"));
        form.endYear = text(doc.get("endYear"));
        form.durationMinutes = text(doc.get("durationMinutes"));
        if (doc.get("genreKeys") instanceof List<?> keys) {
            keys.forEach(key -> form.genreKeys.add(String.valueOf(key)));
        }
        form.description = text(doc.get("description"));
        form.director = text(doc.get("director"));
        form.actors = joined(doc.get("actors"));
        form.producers = joined(doc.get("producers"));
        form.production = joined(doc.get("production"));
        form.sourceUrl = text(doc.get("sourceUrl"));
        return form;
    }

    // Proverava polja. Vraća grešku za svako polje koje nije dobro (prazno = sve je u redu).
    public Map<String, String> validate() {
        Map<String, String> errors = new LinkedHashMap<>();
        int maxYear = Year.now().getValue() + 5;

        if (!MOVIE.equals(type) && !SERIES.equals(type)) {
            errors.put("type", "Choose a movie or a TV series.");
        }
        if (title.isBlank()) {
            errors.put("title", "Enter a title.");
        } else if (title.trim().length() > 200) {
            errors.put("title", "The title can have at most 200 characters.");
        }

        Integer start = number(releaseYear);
        if (start == null || start < 1888 || start > maxYear) {
            errors.put("releaseYear", "Enter a year between 1888 and " + maxYear + ".");
        }
        if (isSeries() && !endYear.isBlank()) {
            Integer end = number(endYear);
            if (end == null || end > maxYear || (start != null && end < start)) {
                errors.put("endYear", "The end year must be a year after the first one. Leave empty if the series is still running.");
            }
        }
        if (!isSeries() && !durationMinutes.isBlank()) {
            Integer minutes = number(durationMinutes);
            if (minutes == null || minutes < 1 || minutes > 1000) {
                errors.put("durationMinutes", "Enter the length in minutes (1–1000).");
            }
        }
        if (description.trim().length() > 3000) {
            errors.put("description", "The description can have at most 3000 characters.");
        }
        if (!sourceUrl.isBlank() && !sourceUrl.trim().matches("https?://\\S+")) {
            errors.put("sourceUrl", "The link must start with http:// or https://.");
        }
        if (isSeries()) {
            if (!episodeMinutes.isBlank()) {
                Integer minutes = number(episodeMinutes);
                if (minutes == null || minutes < 1 || minutes > 600) {
                    errors.put("episodeMinutes", "Enter the episode length in minutes (1–600).");
                }
            }
            for (int i = 0; i < seasonYears.size(); i++) {
                String year = seasonYears.get(i);
                Integer value = number(year);
                if (!year.isBlank() && (value == null || value < 1888 || value > maxYear)) {
                    errors.put("seasons", "Season years must be between 1888 and " + maxYear + ".");
                }
            }
        }
        return errors;
    }

    // Pravi dokument za kolekciju contents, u istom obliku kao uvezeni podaci.
    public Map<String, Object> toDocument(String posterUrl) {
        Map<String, Object> doc = new LinkedHashMap<>();
        doc.put("title", title.trim());
        doc.put("type", type);
        doc.put("releaseYear", number(releaseYear));
        if (isSeries()) {
            doc.put("endYear", number(endYear));          // null = serija još traje
        } else {
            doc.put("durationMinutes", number(durationMinutes));
        }
        doc.put("genreKeys", genreKeys);
        doc.put("description", description.trim());
        doc.put("director", blankToNull(director));
        doc.put("actors", list(actors));
        doc.put("producers", list(producers));
        doc.put("production", list(production));
        doc.put("sourceUrl", blankToNull(sourceUrl));
        doc.put("posterUrl", posterUrl);
        return doc;
    }

    // Nazivi epizoda jedne nove sezone, bez praznih redova.
    public List<String> episodeTitles(int season) {
        return Arrays.stream(seasonEpisodes.get(season).split("\\R"))
                .map(String::trim).filter(line -> !line.isEmpty()).toList();
    }

    public static Integer number(String text) {
        try {
            return text == null || text.isBlank() ? null : Integer.valueOf(text.trim());
        } catch (NumberFormatException e) {
            return null;
        }
    }

    // "Ana, Marko , " -> ["Ana", "Marko"]
    private static List<String> list(String text) {
        return Arrays.stream(text.split(",")).map(String::trim).filter(item -> !item.isEmpty()).toList();
    }

    private static String blankToNull(String text) {
        return text == null || text.isBlank() ? null : text.trim();
    }

    private static String text(Object value) {
        return value == null ? "" : String.valueOf(value);
    }

    private static String joined(Object value) {
        return value instanceof List<?> items
                ? String.join(", ", items.stream().map(String::valueOf).toList())
                : text(value);
    }
}
