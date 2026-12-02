"""Create the ArangoDB collections and import the MovieLand catalog."""
import argparse
import base64
import getpass
import json
import shutil
from pathlib import Path
from urllib.error import HTTPError
from urllib.parse import quote
from urllib.request import Request, urlopen


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--url", default="http://127.0.0.1:8529")
    parser.add_argument("--user", default="root")
    parser.add_argument("--database", help="Override the database name in schema.json")
    parser.add_argument("--fresh", action="store_true",
                        help="Delete the database first, so it matches the data files exactly")
    args = parser.parse_args()
    folder = Path(__file__).resolve().parent
    schema = json.loads((folder / "schema.json").read_text(encoding="utf-8"))
    database = args.database or schema["database"]
    files = {name: folder / "data" / (name + ".jsonl") for name in schema["collections"]}
    for path in files.values():
        if not path.is_file():
            parser.error(f"Missing data file: {path}")
    password = getpass.getpass("ArangoDB password (Enter if empty): ")
    token = base64.b64encode(f"{args.user}:{password}".encode()).decode()
    headers = {"Authorization": f"Basic {token}", "Content-Type": "application/json"}
    base = args.url.rstrip("/") + "/_db/"
    target = quote(database, safe="")

    def call(db, path, payload=None, expected_conflict=False, method=None):
        data = json.dumps(payload).encode("utf-8") if payload is not None else None
        request = Request(base + db + "/_api/" + path, data=data, headers=headers, method=method)
        try:
            with urlopen(request, timeout=60) as response:
                return json.load(response)
        except HTTPError as error:
            message = json.load(error)
            if expected_conflict and error.code == 409 and message.get("errorNum") == 1207:
                return None
            raise SystemExit(f"{path}: {message.get('errorMessage', error.reason)}") from error

    if args.fresh and database in call("_system", "database/user")["result"]:
        call("_system", "database/" + target, method="DELETE")
        print(f"{database}: old database deleted")
    if database not in call("_system", "database/user")["result"]:
        call("_system", "database", {"name": database}, expected_conflict=True)
    existing = {item["name"] for item in call(target, "collection")["result"]}
    query = ("FOR doc IN @documents INSERT doc INTO @@collection "
             "OPTIONS {overwriteMode: 'ignore'}")
    for name, path in files.items():
        if name not in existing:
            call(target, "collection", {"name": name, "type": 2}, expected_conflict=True)
        count = 0
        with path.open(encoding="utf-8") as source:
            batch = []
            for line in source:
                batch.append(json.loads(line))
                if len(batch) == 500:
                    call(target, "cursor", {"query": query, "bindVars": {"@collection": name, "documents": batch}})
                    count += len(batch)
                    batch = []
            if batch:
                call(target, "cursor", {"query": query, "bindVars": {"@collection": name, "documents": batch}})
                count += len(batch)
        print(f"{name}: {count} records processed")

    # Posteri koje je admin otpremio (export.py ih čuva u database/posters) vraćaju se u uploads/posters.
    posters = folder / "posters"
    if posters.is_dir():
        uploads = folder.parent / "uploads" / "posters"
        uploads.mkdir(parents=True, exist_ok=True)
        files = [path for path in posters.iterdir() if path.is_file()]
        for path in files:
            shutil.copy2(path, uploads / path.name)
        print(f"posters: {len(files)} uploaded poster(s) copied")


if __name__ == "__main__":
    main()
