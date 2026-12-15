import argparse
import json
import os
import re
import shutil
import subprocess
import urllib.error
import urllib.request
from pathlib import Path

MAX_ID = 9007199254740991
ID = re.compile(r"[0-9]+\Z")
FREEZE = "VeteranMigrationInProgress"
REQUIRE_NUMERIC = "VeteranNumericIdsRequired"


def records(raw):
    if isinstance(raw, list):
        return {str(index): value for index, value in enumerate(raw) if value is not None}
    return raw or {}


def migration(data, include_existing):
    veterans = records(data.get("Veterans"))
    aliases = records(data.get("VeteranIdAliases"))
    versions = records(data.get("EditVersions", {}).get("Veterans"))
    highest = max([data.get("VeteranIdSequence", 0), *(
        int(key[7:]) for key in veterans.keys() | versions.keys() if key.startswith("veteran") and ID.fullmatch(key[7:])
    )])
    changes = {}
    mapping = {}
    for key, veteran in sorted(veterans.items()):
        old = key[7:]
        if not old or key != "veteran" + str(veteran.get("id", "")):
            raise ValueError(f"Inconsistent veteran key: {key}")
        if ID.fullmatch(old) or not include_existing:
            continue
        if old in aliases:
            raise ValueError(f"Existing alias collides with live veteran: {old}")
        highest += 1
        mapping[old] = str(highest)
    if highest > MAX_ID:
        raise ValueError("Veteran ID exceeds the supported range")

    for old, new in mapping.items():
        old_key, new_key = "veteran" + old, "veteran" + new
        changes[f"Veterans/{old_key}"] = None
        changes[f"Veterans/{new_key}"] = {**veterans[old_key], "id": new}
        changes[f"VeteranIdAliases/{old}"] = new
        for node, source, target in [
            ("Candles", old, new),
            ("VeteranAdminNotes", old_key, new_key),
            ("VeteranBiographyLinks", old_key, new_key),
        ]:
            entries = records(data.get(node))
            if target in entries:
                raise ValueError(f"Occupied destination: {node}/{target}")
            if source in entries:
                changes[f"{node}/{source}"] = None
                changes[f"{node}/{target}"] = entries[source]

    for key, languages in records(data.get("VeteranBiographyLinks")).items():
        target = "veteran" + mapping.get(key[7:], key[7:])
        for language, entries in records(languages).items():
            for index, link in records(entries).items():
                if link.get("targetId") in mapping:
                    new = mapping[link["targetId"]]
                    path = f"VeteranBiographyLinks/{target}"
                    if path in changes:
                        # Clone the nested arrays before applying a change to the exported data.
                        changes[path] = json.loads(json.dumps(changes[path]))
                        collection = changes[path][language]
                        collection[int(index) if isinstance(collection, list) else index]["targetId"] = new
                    else:
                        changes[f"{path}/{language}/{index}/targetId"] = new

    for node in ("Submissions", "Feedback"):
        for key, item in records(data.get(node)).items():
            veteran_id = item.get("veteranId")
            if veteran_id in mapping:
                changes[f"{node}/{key}/veteranId"] = mapping[veteran_id]
    for uid, user in records(data.get("Users")).items():
        for old in records(user.get("favorites")):
            if old in mapping:
                changes[f"Users/{uid}/favorites/{old}"] = None
                changes[f"Users/{uid}/favorites/{mapping[old]}"] = True
    if include_existing and not data.get(REQUIRE_NUMERIC):
        changes[REQUIRE_NUMERIC] = True
    if data.get("VeteranIdSequence") != highest:
        changes["VeteranIdSequence"] = highest
    touched = {path.split("/")[1] for path in changes
               if path.startswith(("Veterans/", "VeteranBiographyLinks/"))}
    for key in touched:
        previous = versions.get(key, 0)
        if type(previous) is not int or not 0 <= previous < MAX_ID:
            raise ValueError(f"Bad version for {key}")
        changes[f"EditVersions/Veterans/{key}"] = previous + 1
    return mapping, changes


def value_at(data, path):
    value = data
    for part in path.split("/"):
        value = records(value).get(part)
    return value


def verify_patch(data, patch):
    for path, expected in patch.items():
        if value_at(data, path) != expected:
            raise RuntimeError(f"Verification failed at {path}; writes remain paused")


def write_json(path, value):
    with os.fdopen(os.open(path, os.O_CREAT | os.O_EXCL | os.O_WRONLY, 0o600), "w", encoding="utf-8") as file:
        json.dump(value, file, ensure_ascii=False, indent=2)


def verify_notes_are_private(database):
    url = f"{database}/OurMemory/VeteranAdminNotes.json?shallow=true"
    try:
        with urllib.request.urlopen(url, timeout=15):
            raise RuntimeError("Unauthenticated access to VeteranAdminNotes is allowed. Publish the merged rules first.")
    except urllib.error.HTTPError as error:
        if error.code not in (401, 403):
            raise RuntimeError(f"Unable to verify private notes access (HTTP {error.code})") from error
    except urllib.error.URLError as error:
        raise RuntimeError(f"Unable to reach Realtime Database: {error.reason}") from error


def main():
    parser = argparse.ArgumentParser()
    parser.add_argument("snapshot", type=Path, help="Local OurMemory export or new backup path")
    parser.add_argument("--seed-only", action="store_true")
    parser.add_argument("--database", help="Explicit Realtime Database origin; enables live backup and apply")
    parser.add_argument("--rollback", action="store_true", help="Restore only migration paths from the original backup")
    parser.add_argument("--resume-writes", action="store_true", help="Remove maintenance flag after manual verification")
    args = parser.parse_args()
    if args.resume_writes and args.rollback:
        parser.error("--resume-writes and --rollback are mutually exclusive")
    if not args.database:
        if args.resume_writes or args.rollback:
            parser.error("--resume-writes and --rollback require --database")
        mapping, changes = migration(json.loads(args.snapshot.read_text()), not args.seed_only)
        print(json.dumps({"aliases": mapping, "writeCount": len(changes),
                          "sequence": changes.get("VeteranIdSequence")}, indent=2))
        return
    if not re.fullmatch(r"https://[a-z0-9.-]+\.(?:firebaseio\.com|firebasedatabase\.app)", args.database):
        parser.error("Expected an HTTPS Firebase Realtime Database origin")
    gcloud = shutil.which("gcloud")
    if gcloud is None:
        parser.error("gcloud is missing. On macOS, install it with: brew install --cask gcloud-cli")
    if not args.resume_writes and not args.rollback:
        try:
            verify_notes_are_private(args.database)
        except RuntimeError as error:
            parser.error(str(error))
    try:
        token = subprocess.check_output(
            [gcloud, "auth", "application-default", "print-access-token"], text=True
        ).strip()
    except subprocess.CalledProcessError:
        parser.error("Unable to obtain credentials. Run: gcloud auth application-default login")

    def request(method="GET", path="", value=None, *, get_etag=False, if_match=None):
        body = json.dumps(value).encode() if method in ("PUT", "PATCH") else None
        url = f"{args.database}/OurMemory{path}.json"
        headers = {"Authorization": f"Bearer {token}", "Content-Type": "application/json"}
        if get_etag:
            headers["X-Firebase-ETag"] = "true"
        if if_match is not None:
            headers["if-match"] = if_match
        with urllib.request.urlopen(urllib.request.Request(url, body, headers, method=method), timeout=120) as response:
            result = json.load(response)
            return (result, response.headers["ETag"]) if get_etag else result

    if args.resume_writes:
        request("DELETE", "/" + FREEZE)
        return
    if args.rollback:
        if not request(path="/" + FREEZE):
            raise RuntimeError("Rollback requires that writes are still paused")
        backup = json.loads(args.snapshot.read_text())
        if not backup.get(FREEZE):
            raise RuntimeError("Expected the backup produced by the live migration")
        _, patch = migration(backup, not args.seed_only)
        restore = {path: value_at(backup, path) for path in patch}
        current = request()
        for path in list(restore):
            if path.startswith("EditVersions/"):
                revision = max(value_at(current, path) or 0, patch[path])
                if revision >= MAX_ID:
                    raise ValueError(f"Version exhausted: {path}")
                restore[path] = revision + 1
        if restore:
            request("PATCH", value=restore)
        verify_patch(request(), restore)
        print("Rollback verified. Writes remain paused pending operator verification.")
        return
    if args.snapshot.exists():
        parser.error("Backup file already exists")
    locked, etag = request(path="/" + FREEZE, get_etag=True)
    if locked is not None:
        raise RuntimeError("Writes are already paused; inspect the prior backup before resuming")
    request("PUT", "/" + FREEZE, True, if_match=etag)
    data = request()
    write_json(args.snapshot, data)
    mapping, changes = migration(data, not args.seed_only)
    if changes:
        request("PATCH", value=changes)
    observed = request()
    remaining, pending = migration(observed, not args.seed_only)
    if remaining or pending or not observed.get(FREEZE):
        raise RuntimeError("Migration verification failed; writes remain paused")
    verify_patch(observed, changes)
    print(f"Verified {len(mapping)} ID migrations. Writes remain paused pending operator verification.")


if __name__ == "__main__":
    main()
