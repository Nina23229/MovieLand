package movieland.service;

import java.util.List;
import movieland.entity.Movie;
import movieland.repository.MovieRepository;
//Odgovornost: poslovna logika; koristi MovieRepository
public abstract class MovieService {
	private final MovieRepository movieRepository;

    protected MovieService(MovieRepository movieRepository) {
        this.movieRepository = movieRepository;
    }

    public abstract List<Movie> getAllMovies();

    public abstract Movie getMovieById(Long id);

    public abstract List<Movie> searchMovies(String title);

    public abstract Movie saveMovie(Movie movie);

    public abstract void deleteMovie(Long id);
}
