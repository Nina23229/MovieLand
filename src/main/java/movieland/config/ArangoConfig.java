package movieland.config;

// ArangoDB klasa koja omogućava podešavanje klijenta za pristup bazi.
import com.arangodb.ArangoDB;

// Interfejs koji opisuje kako se podešava veza sa ArangoDB-om.
import com.arangodb.springframework.config.ArangoConfiguration;

// @Value povezuje Java polje sa vrednošću iz podešavanja aplikacije.
import org.springframework.beans.factory.annotation.Value;

// @Configuration označava klasu sa Spring podešavanjima.
import org.springframework.context.annotation.Configuration;

@Configuration
public class ArangoConfig implements ArangoConfiguration {

    // Spring čita movieland.arango.host iz application.properties.
    // Kod tebe je to 127.0.0.1, odnosno tvoj računar.
    @Value("${movieland.arango.host}")
    private String host;

    // Port na kom ArangoDB sluša. Kod tebe je to 8529.
    // Tip int znači da se vrednost čuva kao ceo broj.
    @Value("${movieland.arango.port}")
    private int port;

    // Ime baze u kojoj su kolekcije contents, seasons i episodes.
    // Kod tebe je vrednost ovog polja "movieland".
    @Value("${movieland.arango.database}")
    private String databaseName;

    // Korisničko ime za prijavu. U application.properties si ga povezala
    // sa promenljivom MOVIELAND_ARANGO_USERNAME iz Run Configurations.
    @Value("${movieland.arango.username}")
    private String username;

    // Lozinka za prijavu. Pošto si ostavila prazno posle znaka =,
    // ovo polje dobija prazan string ("").
    @Value("${movieland.arango.password}")
    private String password;

    // @Override znači da ovde definišemo metodu iz interfejsa.
    // Spring Data koristi ovu metodu da sazna kako da pristupi serveru.
    @Override
    public ArangoDB.Builder arango() {
        return new ArangoDB.Builder()
                .host(host, port)     // Adresa servera i port.
                .user(username)       // Korisničko ime za prijavu.
                .password(password);  // Lozinka za tog korisnika.
    }

    // Spring Data koristi ovu metodu da izabere bazu na tom serveru.
    // Ista baza se koristi za filmove, serije, sezone i epizode.
    @Override
    public String database() {
        return databaseName;
    }
}