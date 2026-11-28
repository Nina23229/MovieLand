package movieland.controller;
import org.springframework.ui.Model;
import movieland.entity.Movie;
import movieland.service.MovieService; 
//Odgovornost: prima zahteve, poziva MovieService i vraća naziv HTML stranice.
public abstract class MovieController {
	private final MovieService movieService;

    protected MovieController(MovieService movieService) {
        this.movieService = movieService;
    }

    public abstract String showMovies(Model model);

    public abstract String showMovieDetails(Long id, Model model);

    public abstract String searchMovies(String title, Model model);

    public abstract String saveMovie(Movie movie);

    public abstract String deleteMovie(Long id);
}
