# MovieLand

MovieLand je Java Spring Boot web aplikacija za pregled filmova i serija.

## Trenutna faza

Implementirana je prva osnova projekta:

- prikaz filmova i serija iz MySQL baze
- pretraga po nazivu
- stranica detalja za pojedinacni sadrzaj
- pocetni test podaci kroz `data.sql`

## Plan rada

1. Filmovi/serije iz baze
2. Detalji sadrzaja
3. Pretraga
4. Registracija i login
5. Komentari i ocene
6. Omiljeni sadrzaji
7. Administrator

## Pokretanje

Potrebno je da lokalno postoji MySQL server.

Postavi promenljive okruženja MOVIELAND_DB_URL, MOVIELAND_DB_USERNAME i MOVIELAND_DB_PASSWORD za svoju MySQL bazu.

Zatim pokreni aplikaciju iz IDE-a preko klase:

```text
com.movieland.MovieLandApplication
```

Aplikacija ce biti dostupna na:

```text
http://localhost:8080
```
