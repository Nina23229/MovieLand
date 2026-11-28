INSERT INTO contents (title, type, release_year, genre, director, actors, description, poster_url)
SELECT 'Inception', 'Film', 2010, 'Science fiction, Action', 'Christopher Nolan', 'Leonardo DiCaprio, Joseph Gordon-Levitt, Elliot Page', 'Lopov koji krade tajne ulaskom u tudje snove dobija zadatak da uradi suprotno: da usadi ideju u neciji um.', 'https://image.tmdb.org/t/p/w500/9gk7adHYeDvHkCSEqAvQNLV5Uge.jpg'
WHERE NOT EXISTS (SELECT 1 FROM contents WHERE title = 'Inception');

INSERT INTO contents (title, type, release_year, genre, director, actors, description, poster_url)
SELECT 'Interstellar', 'Film', 2014, 'Science fiction, Drama', 'Christopher Nolan', 'Matthew McConaughey, Anne Hathaway, Jessica Chastain', 'Grupa istrazivaca putuje kroz crvotocinu u potrazi za novim domom za covecanstvo.', 'https://image.tmdb.org/t/p/w500/gEU2QniE6E77NI6lCU6MxlNBvIx.jpg'
WHERE NOT EXISTS (SELECT 1 FROM contents WHERE title = 'Interstellar');

INSERT INTO contents (title, type, release_year, genre, director, actors, description, poster_url)
SELECT 'The Matrix', 'Film', 1999, 'Science fiction, Action', 'Lana Wachowski, Lilly Wachowski', 'Keanu Reeves, Laurence Fishburne, Carrie-Anne Moss', 'Programer otkriva da je svet u kojem zivi simulacija i pridruzuje se pobuni protiv masina.', 'https://image.tmdb.org/t/p/w500/f89U3ADr1oiB1s9GkdPOEpXUk5H.jpg'
WHERE NOT EXISTS (SELECT 1 FROM contents WHERE title = 'The Matrix');

INSERT INTO contents (title, type, release_year, genre, director, actors, description, poster_url)
SELECT 'Breaking Bad', 'Serija', 2008, 'Crime, Drama', 'Vince Gilligan', 'Bryan Cranston, Aaron Paul, Anna Gunn', 'Profesor hemije nakon teske dijagnoze ulazi u svet kriminala kako bi obezbedio porodicu.', 'https://image.tmdb.org/t/p/w500/ggFHVNu6YYI5L9pCfOacjizRGt.jpg'
WHERE NOT EXISTS (SELECT 1 FROM contents WHERE title = 'Breaking Bad');

INSERT INTO contents (title, type, release_year, genre, director, actors, description, poster_url)
SELECT 'Stranger Things', 'Serija', 2016, 'Science fiction, Mystery', 'The Duffer Brothers', 'Millie Bobby Brown, Finn Wolfhard, David Harbour', 'Nestanak decaka otkriva tajne eksperimente, natprirodne sile i neobicnu devojcicu sa posebnim mocima.', 'https://image.tmdb.org/t/p/w500/49WJfeN0moxb9IPfGn8AIqMGskD.jpg'
WHERE NOT EXISTS (SELECT 1 FROM contents WHERE title = 'Stranger Things');
