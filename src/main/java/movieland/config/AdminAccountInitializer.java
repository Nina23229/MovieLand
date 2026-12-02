package movieland.config;

import movieland.service.UserService;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

// Pri pokretanju proverava da li u bazi postoji bar jedan admin (role: "ADMIN").
// Ako ne postoji, pravi admin nalog sa emailom i lozinkom iz application.properties.
// Ako korisnik sa tim emailom već postoji, samo mu daje ulogu ADMIN.
@Component
public class AdminAccountInitializer implements CommandLineRunner {
    private final UserService users;
    private final String email;
    private final String password;

    public AdminAccountInitializer(UserService users,
                                   @Value("${movieland.admin.email:admin@movieland.com}") String email,
                                   @Value("${movieland.admin.password:admin12345}") String password) {
        this.users = users;
        this.email = email.trim().toLowerCase();
        this.password = password;
    }

    @Override
    public void run(String... args) {
        if (users.adminExists()) {
            return;
        }
        if (users.emailExists(email)) {
            users.makeAdmin(email);
        } else {
            users.registerAdmin(email, password);
        }
        System.out.println("Admin nalog je spreman: " + email);
    }
}
