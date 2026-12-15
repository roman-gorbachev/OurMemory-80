import json
import sys
from pathlib import Path

MAX_VERSION = 9007199254740991
SOURCE_DIR = Path("firebase/content/translations")
OUTPUT_FILE = Path("firebase/content/translations.json")
LANGUAGES = ("be", "en", "zh")
URL_SEPARATOR = "|"
TRANSLATIONS_SUFFIX = "/translations"


def as_list(info):
    return [info[key] for key in sorted(info, key=int)] if isinstance(info, dict) else list(info or [])


def merge_links(original, translated, veteran_id, language):
    if len(original) != len(translated):
        sys.exit(f"{veteran_id}/{language}: veteransInfo {len(translated)} != {len(original)}")
    return [
        merge_link(source, caption) if "http" in source else caption
        for source, caption in zip(original, translated)
    ]


def merge_link(source, caption):
    url = source.split(URL_SEPARATOR, 1)[0]
    return f"{url}{URL_SEPARATOR}{caption}" if caption else url


def main():
    if len(sys.argv) != 2:
        sys.exit("Pass a frozen OurMemory snapshot with EditVersions")
    snapshot = json.loads(Path(sys.argv[1]).read_text(encoding="utf-8"))
    if snapshot.get("VeteranMigrationInProgress") is not True:
        sys.exit("Prepare and apply the update while writes are paused")
    veterans = snapshot["Veterans"]
    update = json.loads((SOURCE_DIR / "_burials_tours.json").read_text(encoding="utf-8"))
    for path in sorted(SOURCE_DIR.glob("veteran*.json")):
        veteran_id = path.stem
        original = as_list(veterans[veteran_id].get("veteransInfo"))
        translations = json.loads(path.read_text(encoding="utf-8"))
        for language in LANGUAGES:
            entry = translations[language]
            entry["veteransInfo"] = merge_links(original, entry["veteransInfo"], veteran_id, language)
        update[f"Veterans/{veteran_id}{TRANSLATIONS_SUFFIX}"] = translations
    wrong_keys = [key for key in update if not key.endswith(TRANSLATIONS_SUFFIX)]
    if wrong_keys:
        sys.exit(f"Not a translations path: {wrong_keys}")
    changes = {}
    for path, translations in update.items():
        kind, key, _ = path.split("/")
        if kind not in ("Veterans", "Burials", "Tours") or key not in snapshot[kind]:
            sys.exit(f"Unknown record: {path}")
        version = snapshot.get("EditVersions", {}).get(kind, {}).get(key, 0)
        if type(version) is not int or not 0 <= version < MAX_VERSION:
            sys.exit(f"Invalid version: {path}")
        for language, fields in translations.items():
            if language not in LANGUAGES:
                sys.exit(f"Unknown language: {language}")
            for field, value in fields.items():
                changes[f"{path}/{language}/{field}"] = value
        changes[f"EditVersions/{kind}/{key}"] = version + 1
    OUTPUT_FILE.write_text(json.dumps(changes, ensure_ascii=False, indent=2), encoding="utf-8")
    print(f"{len(changes)} paths -> {OUTPUT_FILE}")


main()
