package movieland.entity;

import java.time.LocalDateTime;
//povezuje korisnika, naslov i njegovu recenziju.
public class Review {
	private Long id;
    private User user;
    private Content content;
    private Integer rating;
    private String comment;
    private LocalDateTime createdAt;
}
