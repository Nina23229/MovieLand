package movieland.config;

import jakarta.servlet.http.HttpServletResponse;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.csrf.CsrfException;

// Podešavanja za prijavu i odjavu korisnika (Spring Security).
// Spring Security sam štiti forme od lažnih zahteva (CSRF) i menja sesiju posle prijave.
@Configuration
@EnableWebSecurity
public class SecurityConfig {

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        http
            // Profil, Watchlist i pisanje recenzija su samo za prijavljene. Gosta Spring Security šalje na /login.
            // Ostale stranice su javne: gost može da pregleda naslove, recenzije i pretragu.
            // Admin panel samo za ulogu ADMIN (u bazi role: "ADMIN").
            .authorizeHttpRequests(auth -> auth
                .requestMatchers("/admin/**").hasRole("ADMIN")
                .requestMatchers("/profil", "/watchlist").authenticated()
                .requestMatchers("/content/*/reviews", "/content/*/reviews/delete").authenticated()
                .anyRequest().permitAll())

            // Prijava: naša stranica /login, polje za email se zove "email".
            .formLogin(form -> form
                .loginPage("/login")
                .usernameParameter("email")
                .passwordParameter("password")
                .defaultSuccessUrl("/")
                .failureUrl("/login?error")
                .permitAll())

            // Odjava: POST /logout briše sesiju i vraća korisnika na prijavu sa porukom.
            .logout(logout -> logout
                .logoutUrl("/logout")
                .logoutSuccessUrl("/login?logout")
                .invalidateHttpSession(true)
                .deleteCookies("JSESSIONID")
                .permitAll());

        // Prijavljen korisnik koji nije admin, a otvori /admin, vraća se na početnu stranu.
        // Istekla zaštita forme (CSRF) i dalje vraća grešku 403, kao i ranije.
        http.exceptionHandling(handling -> handling
            .accessDeniedHandler((request, response, denied) -> {
                if (denied instanceof CsrfException) {
                    response.sendError(HttpServletResponse.SC_FORBIDDEN);
                } else {
                    response.sendRedirect("/");
                }
            }));

        return http.build();
    }

    // BCrypt pretvara lozinku u heš. Isti encoder koristimo pri registraciji i prijavi.
    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }
}
