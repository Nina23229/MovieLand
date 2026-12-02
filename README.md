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

## Accounts and demo data

On the first start the application adds 100 demo users (`@example.com`, password `movieland123`) with about 750 reviews. Set `movieland.demo-data.enabled=false` in `application.properties` to skip this.

If the database has no administrator, the application creates one from `movieland.admin.email` and `movieland.admin.password` in `application.properties` (by default `admin@movieland.com` / `admin12345`). Log in with that account and open **Admin panel** from the account menu. A user becomes an administrator when the `role` field of their document in the `users` collection is `ADMIN`.

Posters uploaded in the admin panel are saved in the `uploads/posters` folder of the project and are not committed to Git.

## Share your database with the team

To share the current state of your database (new titles, seasons, demo users, reviews and uploaded posters), run from the project root:

```powershell
python database/export.py
```

It writes every collection to `database/data`, copies uploaded posters to `database/posters` and updates `schema.json`. Real user accounts are left out by default; add `--include-personal` to export them too. Commit and push the `database` folder.

Teammates pull the changes and run:

```powershell
python database/import.py --fresh
```

`--fresh` deletes their local `movieland` database first, so it matches the files exactly. Without it, the import only adds documents whose keys are new.
