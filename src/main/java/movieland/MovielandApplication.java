package movieland;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
//main je pocetna tacka izvrsavanja java programa

//SpringApplication.run(...) pokreće Spring Boot aplikaciju i ugrađeni web server.

//@SpringBootApplication označava glavnu konfiguracionu klasu i omogućava Spring-u da pronađe 
//kontrolere, servise i ostale komponente u paketu movieland i njegovim potpaketima.
//*pokrećeš preko desni klik na klasu → Run As → Java Application
@SpringBootApplication
public class MovielandApplication {

	public static void main(String[] args) {
		SpringApplication.run(MovielandApplication.class, args);
	}

}
