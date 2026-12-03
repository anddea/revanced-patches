"""Regression tests for the TRS file format and catalog routing."""

from pathlib import Path
from tempfile import TemporaryDirectory
from unittest import TestCase
from unittest.mock import patch

from handlers import missing_strings, sort_strings, trs, update_from_diff


class TrsTests(TestCase):
    def setUp(self) -> None:
        state = Path(self.enterContext(TemporaryDirectory()))
        self.enterContext(patch.object(trs, "import_state_path", side_effect=lambda app: state / f"{app}.json"))

    def test_import_escapes_apostrophes_and_queues_changed_defaults(self) -> None:
        with TemporaryDirectory() as directory:
            root = Path(directory)
            default = root / "values/strings.xml"
            localized = root / "values-tr/strings.xml"
            trs.write(default, '<resources><string name="url">URL</string>'
                      '<string name="footer">Old footer</string></resources>')
            catalog = trs.Catalog(default, {}, root)
            web = root / "trs"
            with patch.object(trs, "catalogs_for", return_value={"patch": catalog}):
                trs.export_project("youtube", web)
                trs.write(web / "translations/tr/strings.xml",
                          '<resources><string name="patch:url">URL\'yi aç</string>'
                          '<string name="patch:footer">Eski</string></resources>')
                trs.write(default, default.read_text().replace("Old footer", "New footer"))
                with self.assertLogs("xml_tools", level="WARNING"):
                    trs.import_project("youtube", web)
            self.assertEqual(trs.read(localized)["url"].text, r"URL\'yi aç")
            self.assertNotIn("footer", trs.read(localized))
            self.assertEqual(trs.read(localized.with_name("updated_strings.xml"))["footer"].text,
                             "New footer")

    def test_apostrophe_encoding_preserves_quotes_escapes_and_markup(self) -> None:
        element = trs.DefusedET.fromstring(
            '<string name="test">plain\'s <b>bold\'s</b> tail\'s '
            r'escaped\'s "quoted\'s" slash\\\'s</string>')
        entry = trs.Entry("settings", "test", element, element)
        encoded = trs.escape_apostrophes(element, entry)
        self.assertEqual(encoded.text, r"plain\'s ")
        self.assertEqual(encoded[0].text, r"bold\'s")
        self.assertEqual(encoded[0].tail, r''' tail\'s escaped\'s "quoted\'s" slash\\\'s''')
        trs.validate(encoded, entry)
        self.assertEqual(trs.signature(trs.escape_apostrophes(encoded, entry)), trs.signature(encoded))

    def test_import_restores_legacy_xliff_arguments(self) -> None:
        with TemporaryDirectory() as directory:
            root = Path(directory)
            default = root / "build/values/strings.xml"
            trs.write(default, f'<resources xmlns:xliff="{trs.XLIFF_URI}">'
                      '<string name="progress"><xliff:g id="name">%1$s</xliff:g> '
                      '<xliff:g id="percent">%2$d</xliff:g>%%</string></resources>')
            catalog = trs.Catalog(default, {}, default.parent.parent)
            source = root / "trs/youtube"
            with patch.object(trs, "catalogs_for", return_value={"settings": catalog}):
                trs.export_project("youtube", source)
                for locale, text in (("it", "%2$d%% per %1$s"), ("fr", "%s%% pour %s")):
                    trs.write(source / f"translations/{locale}/forced_strings.xml",
                              f'<resources><string name="progress">{text}</string></resources>')
                with self.assertLogs("xml_tools", level="WARNING") as logs:
                    trs.import_project("youtube", source)
                self.assertEqual(len(logs.records), 1)
                self.assertFalse((root / "build/values-fr/forced_strings.xml").exists())
                actual = trs.read(root / "build/values-it/forced_strings.xml")["progress"]
                self.assertEqual([(child.get("id"), child.text, child.tail) for child in actual],
                                 [("percent", "%2$d", "%% per "), ("name", "%1$s", None)])
                trs.export_project("youtube", source)
                self.assertEqual(trs.read(source / "translations/fr/forced_strings.xml")["progress"].text,
                                 "%s%% pour %s")

    def test_import_process_and_export_sidecars(self) -> None:
        with TemporaryDirectory() as directory:
            root = Path(directory)
            default = root / "build/values/strings.xml"
            localized = root / "build/values-fr/strings.xml"
            catalog = trs.Catalog(default, {"values-fr": localized.parent}, default.parent.parent)
            trs.write(default, '<resources><string name="title">Title</string><string name="missing">Missing</string>'
                      '<string name="update">Update</string></resources>')
            trs.write(localized, "<resources />")
            source = root / "trs/youtube"
            folder = source / "translations/fr"
            with patch.object(trs, "catalogs_for", return_value={"settings": catalog}):
                trs.export_project("youtube", source)
                trs.write(folder / "strings.xml", '<resources><string name="settings:update">Avant</string>'
                          '<string name="settings:title">Titre</string></resources>')
                trs.write(folder / "forced_strings.xml",
                          '<resources><string name="settings:title">Titre forcé</string></resources>')
                trs.write(folder / "updated_strings.xml",
                          '<resources><string name="settings:update">Update</string></resources>')
                trs.write(folder / "history.json", '{"settings:retired":"2026-11-03T00:00:00Z"}')
                trs.write(source / "request.txt", "French\n")
                trs.write(source / "progress.txt", "progress\n")
                trs.import_project("youtube", source)
                self.assertIn("missing", trs.read(localized.with_name("missing_strings.xml")))
                self.assertIn("update", trs.read(localized.with_name("updated_strings.xml")))
                self.assertEqual(trs.read_history(localized.with_name("history.json")),
                                 {"retired": "2026-11-03T00:00:00Z"})

                trs.write(default, default.read_text().replace(">Update<", ">Changed default<"))
                sort_strings.sort_file(localized)
                missing_strings.compare_and_update(default, localized, localized.with_name("missing_strings.xml"))
                with patch.object(update_from_diff, "GitDiffProcessor") as processor:
                    processor.return_value.get_changed_strings.return_value = {"update": "translated"}
                    update_from_diff._process_language_dir(localized.parent, processor.return_value, {
                        "update": '<string name="update">Changed default</string>',
                    })

                fresh = root / "fresh/youtube"
                trs.export_project("youtube", fresh)
                trs.export_project("youtube", source)
                for target in (fresh, source):
                    output = target / "translations/fr"
                    self.assertEqual(trs.read(output / "strings.xml")["settings:title"].text, "Titre forcé")
                    self.assertIn("settings:title", trs.read(output / "forced_strings.xml"))
                    self.assertEqual(set(trs.read(output / "missing_strings.xml")), {"settings:missing"})
                    self.assertFalse((output / "updated_strings.xml").exists())
                    self.assertIn("settings:retired", trs.read_history(output / "history.json"))
                    self.assertEqual((target / "request.txt").read_text(), "French\n")
                    self.assertEqual((target / "progress.txt").read_text(), "progress\n")

    def test_legacy_migration_imports_regular_and_forced_edits_before_export(self) -> None:
        with TemporaryDirectory() as directory:
            root = Path(directory)
            default = root / "build/values/strings.xml"
            localized = root / "build/values-fr/strings.xml"
            trs.write(default, '<resources><string name="renamed">Title</string>'
                      '<string name="new">New</string><string name="changed">Current</string></resources>')
            catalog = trs.Catalog(default, {}, default.parent.parent)
            checkout = root / "trs"
            project = checkout / "youtube"
            folder = project / "translations/fr"
            trs.write(project / "host/strings.xml", '<resources><string name="old">Title</string>'
                      '<string name="changed">Previous</string></resources>')
            trs.write(folder / "strings.xml", '<resources><string name="old">Ancien</string>'
                      '<string name="new">Nouveau</string><string name="changed">Précédent</string></resources>')
            trs.write(folder / "forced_strings.xml", '<resources><string name="old">Titre corrigé</string></resources>')
            trs.write(folder / "history.json", '{"old":"2026-11-03T00:00:00Z"}')

            with patch.object(trs, "PROJECTS", ("youtube",)), patch.object(
                trs, "catalogs_for", return_value={"settings": catalog}
            ):
                trs.export_all(checkout, migrate=True)

            self.assertEqual(trs.read(localized)["renamed"].text, "Titre corrigé")
            self.assertEqual(trs.read(folder / "strings.xml")["settings:new"].text, "Nouveau")
            self.assertEqual(trs.read(folder / "forced_strings.xml")["settings:renamed"].text, "Titre corrigé")
            self.assertEqual(trs.read_history(folder / "history.json")["settings:renamed"], "2026-11-03T00:00:00Z")
            self.assertNotIn("changed", trs.read(localized))
            self.assertEqual(trs.read(folder / "legacy_strings.xml")["changed"].text, "Précédent")

    def test_web_export_and_import(self) -> None:
        """Route duplicate names, keep XLIFF after a web save and restore plurals."""
        with TemporaryDirectory() as directory:
            root = Path(directory)
            catalog_dirs = {kind: root / kind for kind in ("patch", "settings")}
            for kind, folder in catalog_dirs.items():
                body = '<string name="name">' + kind + '</string>'
                if kind == "settings":
                    body += (
                        '<plurals name="episodes"><item quantity="other">'
                        '<xliff:g id="count">%1$d</xliff:g> episodes</item></plurals>'
                    )
                trs.write(
                    folder / "values/strings.xml",
                    f'<resources xmlns:xliff="{trs.XLIFF_URI}">{body}</resources>',
                )
                trs.write(folder / "values-fr/strings.xml", "<resources />")
            catalogs = {
                kind: trs.Catalog(folder / "values/strings.xml", {"values-fr": folder / "values-fr"}, folder)
                for kind, folder in catalog_dirs.items()
            }
            web = root / "web"
            with patch.object(trs, "catalogs_for", return_value=catalogs):
                trs.export_project("youtube", web)
                host = trs.read(web / "host/strings.xml")
                self.assertEqual(set(host), {"settings:name", "patch:name", "settings:episodes:other"})
                host["settings:name"].text = "Paramètres"
                host["patch:name"].text = "Correctif"
                host["settings:episodes:other"][0].tail = " épisodes"
                trs.write(web / "translations/fr/strings.xml", trs.xml_text(host))
                trs.import_project("youtube", web)

            patch_strings = trs.read(catalog_dirs["patch"] / "values-fr/strings.xml")
            settings = trs.read(catalog_dirs["settings"] / "values-fr/strings.xml")
            self.assertEqual(patch_strings["name"].text, "Correctif")
            self.assertEqual(settings["name"].text, "Paramètres")
            plural = settings["episodes"]
            self.assertEqual(plural.tag, "plurals")
            self.assertEqual(plural[0][0].tag, trs.XLIFF)
            self.assertEqual(plural[0][0].tail, " épisodes")

    def test_sync_preserves_web_edit_when_default_changed(self) -> None:
        """Abort before export if refreshing would overwrite a stale web edit."""
        with TemporaryDirectory() as directory:
            root = Path(directory)
            source = root / "build"
            default = source / "values/strings.xml"
            localized = source / "values-fr/strings.xml"
            trs.write(default, '<resources><string name="label">Original</string></resources>')
            trs.write(localized, '<resources><string name="label">Original français</string></resources>')
            catalogs = {"settings": trs.Catalog(default, {"values-fr": localized.parent}, source)}
            checkout = root / "trs"
            with patch.object(trs, "catalogs_for", return_value=catalogs):
                trs.export_project("youtube", checkout / "youtube")
                web_file = checkout / "youtube/translations/fr/strings.xml"
                web_edit = web_file.read_text().replace("Original français", "Traduction modifiée")
                trs.write(web_file, web_edit)
                trs.write(default, '<resources><string name="label">Changed</string></resources>')
                with self.assertRaisesRegex(ValueError, "translation to review"):
                    trs.sync(checkout)
                self.assertEqual(web_file.read_text(), web_edit)
                self.assertIn("Original", (checkout / "youtube/host/strings.xml").read_text())

    def test_export_removes_source_sidecars(self) -> None:
        """Copy all sidecars before cleaning the source locale folders."""
        with TemporaryDirectory() as directory:
            root = Path(directory)
            default = root / "build/values/strings.xml"
            localized = root / "build/values-fr/strings.xml"
            trs.write(default, '<resources><string name="title">Title</string><string name="new">New</string></resources>')
            trs.write(localized, '<resources><string name="title">Titre</string></resources>')
            catalog = trs.Catalog(default, {"values-fr": localized.parent}, default.parent.parent)
            target = root / "trs"
            locale = target / "youtube/translations/fr"
            trs.write(locale / "forced_strings.xml", '<resources><string name="settings:other">Other</string></resources>')
            trs.write(target / "youtube/progress.txt", "hash=1")
            trs.write(source_queue := localized.parent / "updated_strings.xml",
                      '<resources><string name="title">Title</string></resources>')
            trs.write(forced := localized.parent / "forced_strings.xml",
                      '<resources><string name="title">Titre forcé</string></resources>')
            trs.write(history := localized.parent / "history.json", '{"title":"2026-11-01T00:00:00Z"}')
            trs.write(queue_only := default.parent.parent / "values-th-rTH/missing_strings.xml",
                      '<resources><string name="new">New</string></resources>')
            trs.write(unrelated := localized.parent / "other.xml", "unrelated")

            with patch.object(trs, "catalogs_for", return_value={"settings": catalog}):
                trs.export_all(target)

            self.assertEqual(trs.read(locale / "strings.xml")["settings:title"].text, "Titre")
            self.assertEqual(trs.read(locale / "forced_strings.xml")["settings:title"].text, "Titre forcé")
            self.assertIn("settings:other", trs.read(locale / "forced_strings.xml"))
            self.assertIn("settings:new", trs.read(locale / "missing_strings.xml"))
            self.assertIn("settings:title", trs.read(locale / "updated_strings.xml"))
            self.assertIn("settings:title", trs.read_history(locale / "history.json"))
            self.assertIn("settings:new", trs.read(locale.parent / "th-rTH/missing_strings.xml"))
            self.assertEqual((target / "youtube/progress.txt").read_text(), "hash=1")
            for sidecar in (source_queue, forced, history, queue_only):
                self.assertFalse(sidecar.exists())
            self.assertTrue(unrelated.is_file())
            self.assertTrue(localized.is_file())

    def test_export_failure_preserves_source_sidecars(self) -> None:
        with TemporaryDirectory() as directory:
            with (
                patch.object(trs, "export_project", side_effect=[None, OSError("write failed")]),
                patch.object(trs, "clean_source_sidecars") as cleanup,
                self.assertRaisesRegex(OSError, "write failed"),
            ):
                trs.export_all(Path(directory))
            cleanup.assert_not_called()

    def test_export_shares_matching_translations_across_catalogs(self) -> None:
        """Copy matching keys in both directions and retain distinct translations."""
        with TemporaryDirectory() as directory:
            root = Path(directory)
            catalogs = {}
            defaults = {
                "patch": '<string name="ads">Hide ads</string><string name="theme">Theme</string>'
                         '<string name="context">Patch context</string><string name="conflict">Same default</string>',
                "settings": '<string name="ads">"Hide ads"</string><string name="theme">Theme</string>'
                            '<string name="context">Settings context</string><string name="conflict">Same default</string>',
                "host": '<string name="conflict">Same default</string>',
            }
            translations = {
                "patch": '<string name="ads">Masquer les annonces</string><string name="context">Contexte</string>'
                         '<string name="conflict">Premier</string>',
                "settings": '<string name="theme">Thème</string><string name="conflict">Second</string>',
                "host": "",
            }
            for kind, default in defaults.items():
                source = root / kind
                locale = source / ("fr" if kind == "host" else "values-fr")
                trs.write(source / "values/strings.xml", f"<resources>{default}</resources>")
                trs.write(locale / "strings.xml", f"<resources>{translations[kind]}</resources>")
                catalogs[kind] = trs.Catalog(source / "values/strings.xml", {locale.name: locale}, source)
            target = root / "export"
            with patch.object(trs, "catalogs_for", return_value=catalogs):
                trs.export_project("youtube", target)
            rows = trs.read(target / "translations/fr/strings.xml")
            missing = trs.read(target / "translations/fr/missing_strings.xml")
            self.assertEqual(rows["settings:ads"].text, "Masquer les annonces")
            self.assertEqual(rows["patch:theme"].text, "Thème")
            self.assertIn("settings:context", missing)
            self.assertIn("host:conflict", missing)
            self.assertEqual(rows["patch:conflict"].text, "Premier")
            self.assertEqual(rows["settings:conflict"].text, "Second")
            self.assertIn("ads", trs.read(catalogs["settings"].translation("values-fr")))
            self.assertIn("theme", trs.read(catalogs["patch"].translation("values-fr")))

    def test_sync_catalogs_shares_between_and_within_apps(self) -> None:
        with TemporaryDirectory() as directory:
            root = Path(directory)
            apps = {}
            for app in ("youtube", "music"):
                catalogs = {}
                for kind in ("settings", "patch"):
                    folder = root / app / kind
                    default = folder / "values/strings.xml"
                    localized = folder / "values-fr/strings.xml"
                    trs.write(default, '<resources><string name="ads">Hide ads</string></resources>')
                    if app == "youtube" and kind == "settings":
                        trs.write(localized, '<resources><string name="ads">Masquer les annonces</string></resources>')
                    catalogs[kind] = trs.Catalog(default, {"values-fr": localized.parent} if localized.exists() else {}, folder)
                apps[app] = catalogs

            with patch.object(trs, "catalogs_for", side_effect=apps.__getitem__):
                self.assertEqual(trs.sync_catalogs(), 3)
                self.assertEqual(trs.sync_catalogs(), 0)

            for app in apps.values():
                for catalog in app.values():
                    self.assertEqual(trs.read(catalog.translation("values-fr"))["ads"].text, "Masquer les annonces")
