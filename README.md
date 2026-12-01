# MovieLand

Movie and TV catalog built with Spring Boot, Thymeleaf and ArangoDB.

## Import the catalog

Start a local ArangoDB server on port 8529. From the project root, run:

```powershell
python database/import.py
```

The script prompts for the ArangoDB password. It creates the database and collections defined in [schema.json](database/schema.json) and imports [the catalog data](database/data/). To use a different username, pass `--user YOUR_USERNAME`. Creating a new database requires an ArangoDB account with that permission. Imports preserve existing documents with the same key.

The snapshot contains 20 genres, 202 catalog titles, 884 seasons and 14,817 episodes. Series, seasons, episodes and genres retain their original keys so their references continue to work. Local posters are in `src/main/resources/static/images`. The snapshot contains catalog data only. It excludes personal reviews and account data.

## Start the application

Set your own ArangoDB credentials, then run the Maven wrapper:

```powershell
$env:MOVIELAND_ARANGO_USERNAME = 'root'
$env:MOVIELAND_ARANGO_PASSWORD = ''
.\mvnw.cmd spring-boot:run
```

Replace the example values with your own credentials. In Eclipse, set the same variables in **Run Configurations > Environment** and run `movieland.MovielandApplication` as a Java application.

Open [MovieLand](http://localhost:8080/). Series metadata comes from [TVmaze](https://www.tvmaze.com/api).
