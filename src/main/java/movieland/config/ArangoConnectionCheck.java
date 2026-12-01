package movieland.config;

import com.arangodb.ArangoDB;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

// Spring pronalazi ovu klasu i pokreće njenu run() metodu pri startu aplikacije.
@Component
public class ArangoConnectionCheck implements CommandLineRunner {

    private final ArangoConfig config;

    // Spring ovde prosleđuje konfiguraciju koju si upravo napravila.
    public ArangoConnectionCheck(ArangoConfig config) {
        this.config = config;
    }

    @Override
    public void run(String... args) {
        // Otvaramo klijenta sa tvojim podešavanjima za ArangoDB.
        ArangoDB client = config.arango().build();

        try {
            // Od baze tražimo broj dokumenata u kolekciji contents.
            var count = client.db(config.database())
                    .collection("contents")
                    .count()
                    .getCount();

            System.out.println("ArangoDB veza radi. Broj dokumenata u contents: " + count);
        } finally {
            // Zatvaramo klijenta koji smo otvorili za ovu proveru.
            client.shutdown();
        }
    }
}