package movieland.service;

import com.arangodb.ArangoDatabase;
import com.arangodb.model.PersistentIndexOptions;
import com.arangodb.springframework.core.ArangoOperations;
import movieland.config.ArangoConfig;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import java.time.Instant;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

// Čuva korisnike u kolekciji users. Polja su ista kao u klasi entity.User: email, passwordHash i role.
// Implementira UserDetailsService, pa Spring Security preko ove klase pronalazi korisnika pri prijavi.
@Service
public class UserService implements UserDetailsService {
    private final ArangoDatabase db;
    private final PasswordEncoder encoder;

    // Isti način povezivanja sa bazom kao u CatalogService.
    public UserService(ArangoOperations operations, ArangoConfig config, PasswordEncoder encoder) {
        this.db = operations.driver().db(config.database());
        this.encoder = encoder;

        // Pri prvom pokretanju aplikacija sama pravi kolekciju users.
        if (!db.collection("users").exists()) {
            db.createCollection("users");
        }

        // Jedinstven indeks: baza ne dozvoljava dva naloga sa istim emailom.
        db.collection("users").ensurePersistentIndex(List.of("email"),
                new PersistentIndexOptions().unique(true));
    }

    // Vraća korisnika iz baze ili null ako ne postoji.
    private Map findByEmail(String email) {
        List<Map> found = db.query("""
            FOR u IN users FILTER u.email == @email LIMIT 1 RETURN u
            """, Map.class, Map.of("email", email), null).asListRemaining();
        return found.isEmpty() ? null : found.get(0);
    }

    // Vraća podatke za stranicu profila ili null ako korisnik ne postoji.
    // Heš lozinke namerno izbacujemo, da nikad ne stigne do šablona.
    public Map<String, Object> findProfile(String email) {
        Map user = findByEmail(email);
        if (user == null) {
            return null;
        }
        Map<String, Object> profile = new HashMap<>(user);
        profile.remove("passwordHash");
        return profile;
    }

    // Vraća true ako već postoji nalog sa ovim emailom.
    public boolean emailExists(String email) {
        return findByEmail(email) != null;
    }

    // Upisuje novog korisnika. Lozinka se čuva samo kao heš.
    public void register(String email, String password) {
        insert(email, password, "USER");
    }

    // Upisuje novog admina (koristi ga AdminAccountInitializer pri pokretanju).
    public void registerAdmin(String email, String password) {
        insert(email, password, "ADMIN");
    }

    // Postojećem korisniku daje ulogu ADMIN.
    public void makeAdmin(String email) {
        db.query("""
            FOR u IN users FILTER u.email == @email UPDATE u WITH { role: 'ADMIN' } IN users
            """, Map.class, Map.of("email", email), null);
    }

    // Da li u bazi postoji bar jedan admin.
    public boolean adminExists() {
        return !db.query("""
            FOR u IN users FILTER u.role == 'ADMIN' LIMIT 1 RETURN 1
            """, Integer.class, Map.of(), null).asListRemaining().isEmpty();
    }

    private void insert(String email, String password, String role) {
        db.collection("users").insertDocument(Map.of(
                "email", email,
                "passwordHash", encoder.encode(password),
                "role", role,
                "createdAt", Instant.now().toString()));
    }

    // Spring Security poziva ovu metodu kada korisnik pošalje formu za prijavu.
    // Lozinku poredi sam, pomoću PasswordEncoder-a iz SecurityConfig.
    @Override
    public UserDetails loadUserByUsername(String email) throws UsernameNotFoundException {
        Map user = findByEmail(email.trim().toLowerCase());
        if (user == null) {
            throw new UsernameNotFoundException("User not found");
        }
        return User.withUsername((String) user.get("email"))
                .password((String) user.get("passwordHash"))
                .roles((String) user.get("role"))
                .build();
    }
}
