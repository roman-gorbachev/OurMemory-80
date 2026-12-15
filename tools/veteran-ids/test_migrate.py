import copy
import unittest
import urllib.error
from unittest.mock import patch

from migrate import REQUIRE_NUMERIC, migration, value_at, verify_notes_are_private, verify_patch


def apply_patch(snapshot, patch):
    updated = copy.deepcopy(snapshot)
    for path, value in patch.items():
        *parents, key = path.split("/")
        parent = updated
        for part in parents:
            parent = parent[int(part)] if isinstance(parent, list) else parent.setdefault(part, {})
        if isinstance(parent, list):
            parent[int(key)] = copy.deepcopy(value)
        elif value is None:
            parent.pop(key, None)
        else:
            parent[key] = copy.deepcopy(value)
    return updated


class VeteranMigrationTest(unittest.TestCase):
    def setUp(self):
        self.snapshot = {
            "Veterans": {
                "veteran4": {"id": "4"},
                "veteran-old": {"id": "-old", "portrait": "https://example.test/old.jpg"},
                "veteran-other": {"id": "-other"},
            },
            "VeteranIdSequence": 9,
            "Candles": {"-old": 3},
            "VeteranAdminNotes": {"veteran-old": {"comment": "Служебное", "color": "red"}},
            "VeteranBiographyLinks": {
                "veteran4": {"ru": [{"targetId": "-old"}]},
                "veteran-old": {"ru": [{"targetId": "-other"}]},
            },
            "Users": {"uid": {"favorites": {"-old": True, "4": True}}},
            "Submissions": {"submission": {"veteranId": "-old"}},
            "Feedback": {"report": {"veteranId": "-other"}},
        }

    def test_move_retains_references_and_is_idempotent(self):
        aliases, patch = migration(self.snapshot, True)
        self.assertEqual(aliases, {"-old": "10", "-other": "11"})
        result = apply_patch(self.snapshot, patch)
        verify_patch(result, patch)
        self.assertEqual(result["Veterans"]["veteran10"]["portrait"], "https://example.test/old.jpg")
        self.assertEqual(result["VeteranAdminNotes"]["veteran10"]["comment"], "Служебное")
        self.assertEqual(result["Candles"]["10"], 3)
        self.assertEqual(result["Users"]["uid"]["favorites"], {"4": True, "10": True})
        self.assertEqual(result["Submissions"]["submission"]["veteranId"], "10")
        self.assertEqual(result["Feedback"]["report"]["veteranId"], "11")
        self.assertEqual(result["VeteranBiographyLinks"]["veteran4"]["ru"][0]["targetId"], "10")
        self.assertEqual(result["VeteranBiographyLinks"]["veteran10"]["ru"][0]["targetId"], "11")
        self.assertEqual(migration(result, True), ({}, {}))

    def test_rollback_restores_only_migration_paths(self):
        _, patch = migration(self.snapshot, True)
        current = apply_patch(self.snapshot, patch)
        current["Accounts"] = {"user": {"uid": "new-during-maintenance"}}
        restore = {path: value_at(self.snapshot, path) for path in patch}
        result = apply_patch(current, restore)
        verify_patch(result, restore)
        self.assertEqual(result["Accounts"], current["Accounts"])
        self.assertNotIn(REQUIRE_NUMERIC, result)
        self.assertEqual(result["Veterans"], self.snapshot["Veterans"])

    def test_migration_versions(self):
        self.snapshot["EditVersions"] = {"Veterans": {"veteran10": 3, "veteran4": 9, "veteran-old": 7}}
        aliases, patch = migration(self.snapshot, True)
        self.assertEqual(aliases["-old"], "11")
        self.assertEqual(patch["EditVersions/Veterans/veteran-old"], 8)
        self.assertEqual(patch["EditVersions/Veterans/veteran11"], 1)
        self.assertEqual(patch["EditVersions/Veterans/veteran4"], 10)
        self.assertEqual(migration(apply_patch(self.snapshot, patch), True), ({}, {}))

    def test_seed_does_not_move_legacy_profiles(self):
        self.snapshot.pop("VeteranIdSequence")
        self.assertEqual(migration(self.snapshot, False), ({}, {"VeteranIdSequence": 4}))

    @patch("migrate.urllib.request.urlopen")
    def test_preflight_rejects_public_notes(self, urlopen):
        response = urlopen.return_value.__enter__.return_value
        with self.assertRaisesRegex(RuntimeError, "Unauthenticated access"):
            verify_notes_are_private("https://example.firebaseio.com")
        response.read.assert_not_called()

    @patch("migrate.urllib.request.urlopen")
    def test_preflight_accepts_permission_denied(self, urlopen):
        urlopen.side_effect = urllib.error.HTTPError("url", 401, "Permission denied", {}, None)
        verify_notes_are_private("https://example.firebaseio.com")
