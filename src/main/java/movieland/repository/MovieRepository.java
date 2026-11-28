package movieland.repository;

import java.util.List;
import java.util.Optional;
import movieland.entity.Movie;
//služi za pristup podacima o filmovima u bazi
//navodimo operacije koje su nam potrebne
public interface MovieRepository {
	 	List<Movie> findAll();  // pronađi sve filmove

	    Optional<Movie> findById(Long id); // pronađi film po ID-u

	    List<Movie> findByTitleContainingIgnoreCase(String title);

	    Movie save(Movie movie); // sačuvaj film

	    void deleteById(Long id);  // obriši film
}
