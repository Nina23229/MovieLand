"""Export the MovieLand database to the data folder, so the team can import it with import.py."""
import argparse
import base64
import getpass
import json
import shutil
from pathlib import Path
from urllib.error import HTTPError, URLError
from urllib.parse import quote
from urllib.request import Request, urlopen

# Kolekcije koje izvozimo. Prve četiri su katalog, a ostale pravi aplikacija (nalozi, recenzije, Watchlist).
COLLECTIONS = ["genres", "contents", "seasons", "episodes", "users", "reviews", "watchlist"]


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--url", default="http://127.0.0.1:8529")
    parser.add_argument("--user", default="root")
    parser.add_argument("--database", help="Override the database name in schema.json")
    parser.add_argument("--include-personal", action="store_true",
                        help="Also export real user accounts (by default only demo users and admins are exported)")
    args = parser.parse_args()
    folder = Path(__file__).resolve().parent
    schema_path = folder / "schema.json"
    schema = json.loads(schema_path.read_text(encoding="utf-8"))
    database = args.database or schema["database"]
    password = getpass.getpass("ArangoDB password (Enter if empty): ")
    token = base64.b64encode(f"{args.user}:{password}".encode()).decode()
    headers = {"Authorization": f"Basic {token}", "Content-Type": "application/json"}
    base = args.url.rstrip("/") + "/_db/" + quote(database, safe="") + "/_api/"

    def call(path, payload=None, method="POST"):
        data = json.dumps(payload).encode("utf-8") if payload is not None else None
        request = Request(base + path, data=data, headers=headers, method=method)
        try:
            with urlopen(request, timeout=120) as response:
                return json.load(response)
        except HTTPError as error:
            message = json.load(error)
            raise SystemExit(f"{path}: {message.get('errorMessage', error.reason)}") from error
        except URLError as error:
            raise SystemExit(f"Cannot reach ArangoDB at {args.url}: {error.reason}") from error

    # Čita sve dokumente kolekcije, sortirane po ključu (isti redosled kao u postojećim fajlovima).
    def read_all(name):
        result = call("cursor", {
            "query": "FOR d IN @@collection SORT d._key RETURN UNSET(d, '_id', '_rev')",
            "bindVars": {"@collection": name},
            "batchSize": 1000,
        })
        documents = result["result"]
        while result.get("hasMore"):
            result = call("cursor/" + result["id"], method="PUT")
            documents += result["result"]
        return documents

    existing = {item["name"] for item in call("collection", method="GET")["result"]}
    exported = {name: read_all(name) if name in existing else [] for name in COLLECTIONS}

    # Pravi nalozi (stvarni emailovi) po difoltu ne idu na GitHub, nego samo probni korisnici i admini.
    # Zajedno sa nalogom izostaju i njegove recenzije i Watchlist.
    if not args.include_personal:
        kept = [u for u in exported["users"] if u.get("demo") is True or u.get("role") == "ADMIN"]
        emails = {u.get("email") for u in kept}
        skipped = len(exported["users"]) - len(kept)
        exported["users"] = kept
        exported["reviews"] = [r for r in exported["reviews"] if r.get("userEmail") in emails]
        exported["watchlist"] = [w for w in exported["watchlist"] if w.get("userEmail") in emails]
        if skipped:
            print(f"users: {skipped} personal account(s) left out (use --include-personal to export them)")

    data_folder = folder / "data"
    data_folder.mkdir(exist_ok=True)
    for name, documents in exported.items():
        with (data_folder / (name + ".jsonl")).open("w", encoding="utf-8") as target:
            for document in documents:
                target.write(json.dumps(document, ensure_ascii=False, separators=(",", ":"), sort_keys=True) + "\n")
        print(f"{name}: {len(documents)} records exported")

    # Posteri koje je admin otpremio (uploads/posters) idu u database/posters, da bi ih import.py vratio.
    uploads = folder.parent / "uploads" / "posters"
    posters = folder / "posters"
    used = {Path(c["posterUrl"]).name for c in exported["contents"]
            if str(c.get("posterUrl") or "").startswith("/uploads/posters/")}
    copied = 0
    if used:
        posters.mkdir(exist_ok=True)
        for file_name in used:
            if (uploads / file_name).is_file():
                shutil.copy2(uploads / file_name, posters / file_name)
                copied += 1
    if posters.is_dir():
        for old in posters.iterdir():
            if old.is_file() and old.name not in used:
                old.unlink()
    print(f"posters: {copied} uploaded poster(s) copied")

    # schema.json dobija i nove kolekcije, da bi ih import.py uvezao.
    schema["collections"] = COLLECTIONS
    schema_path.write_text(json.dumps(schema, indent=2) + "\n", encoding="utf-8")


if __name__ == "__main__":
    main()
