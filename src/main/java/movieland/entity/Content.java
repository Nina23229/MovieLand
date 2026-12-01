package movieland.entity;
//abstraktna klasa koja sadrzi zajednicka polja filma i serije
import java.util.List;
public abstract class Content {
	private Long id;
    private String title;
    private String description;
    private Integer releaseYear;
    private String contentType;
    private String posterPath;
    private String production;
    private String actors;
    private List<Genre> genres;
    private String directors;
}
