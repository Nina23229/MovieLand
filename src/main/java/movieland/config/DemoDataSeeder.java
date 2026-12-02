package movieland.config;

import com.arangodb.ArangoDatabase;
import com.arangodb.springframework.core.ArangoOperations;
import movieland.service.ReviewService;
import movieland.service.UserService;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import java.time.Duration;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;

// Pri pokretanju puni bazu probnim podacima: 100 korisnika i njihove recenzije sa ocenama.
// Radi samo jednom: ako u bazi već postoje probni korisnici (demo: true), ne radi ništa.
// Isključuje se u application.properties: movieland.demo-data.enabled=false
// Svi probni korisnici imaju istu lozinku (DEMO_PASSWORD), da bi mogli da se koriste za prijavu.
@Component
public class DemoDataSeeder implements CommandLineRunner {
    private static final int USER_COUNT = 100;
    private static final String DEMO_PASSWORD = "movieland123";

    private static final String[] FIRST_NAMES = {
        "Ana", "Marko", "Jelena", "Nikola", "Milica", "Stefan", "Jovana", "Luka", "Teodora", "Aleksa",
        "Katarina", "Filip", "Sara", "Nemanja", "Tamara", "Uroš", "Ivana", "Vuk", "Marija", "Lazar",
        "Andrea", "Mihajlo", "Tijana", "Dušan", "Sofija", "Petar", "Anđela", "Ognjen", "Kristina", "Đorđe"
    };
    private static final String[] LAST_NAMES = {
        "Petrović", "Jovanović", "Nikolić", "Marković", "Đorđević", "Stojanović", "Ilić", "Stanković",
        "Pavlović", "Milošević", "Popović", "Kostić", "Tomić", "Savić", "Lukić", "Mitrović",
        "Živković", "Ristić", "Vasić", "Simić", "Radović", "Kovačević", "Todorović", "Obradović"
    };

    // Komentari po oceni. Ocena 1 i 2 su kritike, 3 je mešovito, 4 i 5 su pohvale.
    private static final Map<Integer, String[]> COMMENTS = Map.of(
        1, new String[] {
            "Couldn't get into it at all. The story felt empty and the pacing was painfully slow.",
            "Not for me. I stopped caring about the characters very early.",
            "A big disappointment after all the hype. I wouldn't recommend it."
        },
        2, new String[] {
            "A few good moments, but overall it dragged and the ending fell flat.",
            "The idea is interesting, the execution not so much.",
            "Great cast, weak script. I expected a lot more.",
            "Some scenes work, but most of it felt predictable."
        },
        3, new String[] {
            "Decent and watchable, though I probably won't come back to it.",
            "Solid acting and nice visuals, but the story is pretty average.",
            "Good for a relaxed evening. Nothing special, nothing bad.",
            "It has its moments. The middle part could have been shorter.",
            "Enjoyable overall, even if a few parts didn't land for me."
        },
        4, new String[] {
            "Really enjoyed it. Strong performances and a story that keeps you interested.",
            "Very well made. A couple of slow moments, but definitely worth watching.",
            "Great atmosphere and characters I actually cared about.",
            "Smart, entertaining and well paced. I'd happily recommend it.",
            "Surprised me in a good way. The last part was excellent.",
            "Beautifully shot and well written. Almost perfect."
        },
        5, new String[] {
            "An absolute favorite. I've already recommended it to all my friends.",
            "Brilliant from start to finish. Everything just works.",
            "One of the best things I've watched in years. A must-see.",
            "Amazing writing, amazing acting. I couldn't stop watching.",
            "A masterpiece. It stayed with me long after the credits.",
            "Perfect in every way. I'd give it more stars if I could."
        }
    );

    private final ArangoDatabase db;
    private final PasswordEncoder encoder;
    private final boolean enabled;

    // UserService i ReviewService tražimo samo da bi kolekcije users i reviews (i njihovi indeksi)
    // sigurno postojale pre nego što počnemo da upisujemo.
    public DemoDataSeeder(ArangoOperations operations, ArangoConfig config, PasswordEncoder encoder,
                          UserService users, ReviewService reviews,
                          @Value("${movieland.demo-data.enabled:true}") boolean enabled) {
        this.db = operations.driver().db(config.database());
        this.encoder = encoder;
        this.enabled = enabled;
    }

    @Override
    public void run(String... args) {
        if (!enabled || demoUsersExist()) {
            return;
        }

        // Fiksan "seed" znači da svako u timu dobije iste probne podatke.
        Random random = new Random(2026);
        List<String> titleKeys = db.query("FOR c IN contents RETURN c._key", String.class, Map.of(), null)
                .asListRemaining();
        if (titleKeys.isEmpty()) {
            System.out.println("Probni podaci nisu dodati: kolekcija contents je prazna.");
            return;
        }

        // Lozinku heširamo jednom, jer je ista za sve probne korisnike (BCrypt je namerno spor).
        String passwordHash = encoder.encode(DEMO_PASSWORD);
        Instant now = Instant.now().truncatedTo(ChronoUnit.SECONDS);
        Instant firstSignup = now.minus(Duration.ofDays(700));

        List<Map<String, Object>> users = new ArrayList<>();
        List<Map<String, Object>> reviews = new ArrayList<>();
        Set<String> usedEmails = new HashSet<>();

        for (int i = 0; i < USER_COUNT; i++) {
            String first = FIRST_NAMES[random.nextInt(FIRST_NAMES.length)];
            String last = LAST_NAMES[random.nextInt(LAST_NAMES.length)];
            String email = uniqueEmail(first, last, usedEmails);
            String name = first + " " + last;
            Instant signedUp = randomBetween(firstSignup, now.minus(Duration.ofDays(30)), random);

            Map<String, Object> user = new HashMap<>();
            user.put("email", email);
            user.put("passwordHash", passwordHash);
            user.put("role", "USER");
            user.put("createdAt", signedUp.toString());
            user.put("demo", true);
            users.add(user);

            // Svaki korisnik oceni između 3 i 12 različitih naslova.
            List<String> shuffled = new ArrayList<>(titleKeys);
            Collections.shuffle(shuffled, random);
            int count = Math.min(3 + random.nextInt(10), shuffled.size());
            for (String contentKey : shuffled.subList(0, count)) {
                int rating = randomRating(random);
                String[] options = COMMENTS.get(rating);

                Map<String, Object> review = new HashMap<>();
                review.put("userEmail", email);
                review.put("userName", name);
                review.put("contentKey", contentKey);
                review.put("rating", rating);
                review.put("comment", options[random.nextInt(options.length)]);
                review.put("createdAt", randomBetween(signedUp, now, random).toString());
                review.put("demo", true);
                reviews.add(review);
            }
        }

        db.collection("users").insertDocuments(users);
        db.collection("reviews").insertDocuments(reviews);
        System.out.println("Dodati probni podaci: " + users.size() + " korisnika i "
                + reviews.size() + " recenzija.");
    }

    private boolean demoUsersExist() {
        List<Boolean> result = db.query("""
            RETURN LENGTH((FOR u IN users FILTER u.demo == true LIMIT 1 RETURN 1)) > 0
            """, Boolean.class, Map.of(), null).asListRemaining();
        return !result.isEmpty() && result.get(0);
    }

    // ana.petrovic@example.com, a ako je zauzet: ana.petrovic2@example.com, ana.petrovic3@...
    // Domen example.com je rezervisan za primere, pa ovi emailovi nikad ne pripadaju stvarnim ljudima.
    private String uniqueEmail(String first, String last, Set<String> used) {
        String base = ascii(first) + "." + ascii(last);
        String email = base + "@example.com";
        for (int n = 2; used.contains(email); n++) {
            email = base + n + "@example.com";
        }
        used.add(email);
        return email;
    }

    // Slova sa kvačicama pretvara u obična za email adresu (Đorđević -> djordjevic).
    private String ascii(String text) {
        return text.toLowerCase()
                .replace("đ", "dj").replace("ž", "z").replace("š", "s")
                .replace("č", "c").replace("ć", "c");
    }

    // Više dobrih nego loših ocena, kao na pravim sajtovima: 5%, 10%, 20%, 35% i 30%.
    private int randomRating(Random random) {
        int roll = random.nextInt(100);
        if (roll < 5) return 1;
        if (roll < 15) return 2;
        if (roll < 35) return 3;
        if (roll < 70) return 4;
        return 5;
    }

    private Instant randomBetween(Instant from, Instant to, Random random) {
        long seconds = Math.max(1, Duration.between(from, to).getSeconds());
        return from.plusSeconds((long) (random.nextDouble() * seconds));
    }
}
