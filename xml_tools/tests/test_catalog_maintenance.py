# Copyright (C) 2026 anddea

"""Exercise maintenance on module catalogs and queue-only locales."""

import unittest
from pathlib import Path
from tempfile import TemporaryDirectory
from unittest.mock import patch

from config.settings import Settings
from handlers import dot_games, remove_unused_strings, replace_strings, trs


class CatalogMaintenanceTest(unittest.TestCase):
    def setUp(self) -> None:
        directory = TemporaryDirectory()
        self.addCleanup(directory.cleanup)
        self.settings = Settings()
        self.settings.BASE_DIR = Path(directory.name)

    def write_catalog(self, root: Path, file: str, values: str) -> Path:
        path = root / file
        path.parent.mkdir(parents=True, exist_ok=True)
        path.write_text(f"<resources>{values}</resources>", encoding="utf-8")
        return path

    def test_dot_cleaner_visits_patch_and_queue_only_shared_catalog(self) -> None:
        catalogs = self.settings.string_catalogs("youtube")
        patch_root = catalogs["patch"][0].parent.parent
        shared_root = catalogs["shared_patch"][0].parent.parent
        default = self.write_catalog(
            patch_root, "values/strings.xml",
            '<string name="custom_branding_app_name_description">Custom app name.</string>',
        )
        queue = self.write_catalog(
            shared_root, "values-pl-rPL/updated_strings.xml",
            '<string name="name">Name.</string>',
        )
        with patch.object(dot_games, "Settings", return_value=self.settings), self.assertLogs(
            dot_games.logger, level="WARNING"
        ):
            dot_games.process()
        self.assertEqual(trs.read(default)["custom_branding_app_name_description"].text, "Custom app name")
        self.assertEqual(trs.read(queue)["name"].text, "Name")

    def test_orphan_pruning_uses_the_matching_patch_default(self) -> None:
        patch_root = self.settings.string_catalogs("youtube")["patch"][0].parent.parent
        self.write_catalog(patch_root, "values/strings.xml", '<string name="keep">Keep</string>')
        locale = self.write_catalog(
            patch_root, "values-pl-rPL/strings.xml",
            '<!-- Keep this comment --><string name="keep">Zachowaj</string><string name="orphan">Usuń</string>',
        )
        with patch.object(remove_unused_strings, "Settings", return_value=self.settings):
            remove_unused_strings.remove_extra_translation_strings("youtube")
        self.assertEqual(set(trs.read(locale)), {"keep"})
        self.assertIn("Keep this comment", locale.read_text(encoding="utf-8"))

    def test_replace_uses_matching_module_and_default_text(self) -> None:
        source = self.settings.BASE_DIR / "source"
        local_path = self.settings.string_catalogs("music")["patch"][0]
        self.write_catalog(
            local_path.parent.parent, "values/strings.xml",
            '<string name="same">Same</string><string name="different">Local text</string>',
        )
        local = self.write_catalog(
            local_path.parent.parent, "values-pl-rPL/strings.xml",
            '<string name="different">Tekst lokalny</string>',
        )
        upstream = source / local_path.relative_to(self.settings.BASE_DIR).parent.parent
        self.write_catalog(
            upstream, "values/strings.xml",
            '<string name="same">Same</string><string name="different">Upstream text</string>',
        )
        self.write_catalog(
            upstream, "values-pl-rPL/strings.xml",
            '<string name="same">Tak samo</string><string name="different">Tekst źródłowy</string>',
        )
        catalog = trs.Catalog(local_path, {"values-pl-rPL": local.parent}, local_path.parent.parent)
        with patch.object(trs, "catalogs_for", return_value={"patch": catalog}):
            replace_strings.replace_module_translations("music", source, is_morphe=False)
        self.assertEqual(trs.read(local)["same"].text, "Tak samo")
        self.assertEqual(trs.read(local)["different"].text, "Tekst lokalny")
