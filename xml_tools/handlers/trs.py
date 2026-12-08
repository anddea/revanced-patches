# Copyright (C) 2026 anddea

"""Exchange flat translation files with the TRS web app."""

from __future__ import annotations

import json
import logging
import re
from collections import defaultdict
from copy import deepcopy
from dataclasses import asdict, dataclass, field
from tempfile import NamedTemporaryFile
from typing import TYPE_CHECKING
from xml.etree import ElementTree as ET

from defusedxml import ElementTree as DefusedET

from config.settings import Settings

if TYPE_CHECKING:
    from pathlib import Path

logger = logging.getLogger("xml_tools")
PROJECTS = ("youtube", "music")
QUEUES = ("forced_strings.xml", "missing_strings.xml", "updated_strings.xml")
SOURCE_SIDECARS = (*QUEUES, "history.json")
PROJECT_METADATA = ("progress.txt", "request.txt")
XLIFF_URI = "urn:oasis:names:tc:xliff:document:1.2"
XLIFF = f"{{{XLIFF_URI}}}g"
ET.register_namespace("xliff", XLIFF_URI)
FORMAT = re.compile(r"%(?:(\d+)\$)?[-#+ 0,(]*\d*(?:\.\d+)?([a-zA-Z%])")
LOCALE = re.compile(r"[a-zA-Z0-9]+(?:[-+][a-zA-Z0-9]+)*")
STYLES = {"b", "i", "u", "small", "big", "sup", "sub", "font"}


@dataclass
class Catalog:
    default: Path
    locales: dict[str, Path]
    locale_root: Path

    def translation(self, locale: str) -> Path:
        return self.locales.get(locale, self.locale_root / locale) / "strings.xml"


@dataclass
class Entry:
    catalog: str
    name: str
    resource: ET.Element
    value: ET.Element
    quantity: str | None = None


@dataclass
class ImportedSidecars:
    # Keep a baseline of imported rows so export can honor deletions made by -a
    # while retaining rows added or edited in TRS after import.
    imported: dict[str, dict[str, str]] = field(default_factory=dict)
    unmatched: dict[str, dict[str, str]] = field(default_factory=dict)
    metadata: dict[str, str] = field(default_factory=dict)


def import_state_path(app: str) -> Path:
    return Settings().XML_TOOLS_DIR / "build" / "trs" / f"{app}.json"


def read_import_state(app: str) -> ImportedSidecars:
    path = import_state_path(app)
    return ImportedSidecars(**json.loads(path.read_text(encoding="utf-8"))) if path.is_file() else ImportedSidecars()


def catalogs_for(app: str) -> dict[str, Catalog]:
    """Resolve build catalogs and assign each shared catalog one editor project."""
    settings = Settings()
    result = {}
    for kind, (default, locales) in settings.string_catalogs(app, include_translation_queues=True).items():
        if kind != "host":
            locales = {f"values-{locale}": path for locale, path in locales.items()}
        root = settings.get_resource_path(app, "translations") if kind == "host" else default.parent.parent
        result[kind] = Catalog(default, locales, root)

    return result


def read(path: Path) -> dict[str, ET.Element]:
    """Read named resources and reject ambiguous duplicate names."""
    return named_resources(read_root(path), path)


def read_root(path: Path) -> ET.Element:
    if not path.is_file():
        return ET.Element("resources")
    parser = DefusedET.DefusedXMLParser(target=ET.TreeBuilder(insert_comments=True, insert_pis=True))
    root = DefusedET.parse(path, parser=parser).getroot()
    if root.tag != "resources":
        raise ValueError(f"{path}: expected an Android resources document")
    return root


def named_resources(root: ET.Element, path: Path) -> dict[str, ET.Element]:
    entries = {}
    for element in root:
        name = element.get("name")
        if name is None:
            continue
        if name in entries:
            raise ValueError(f"{path}: duplicate key {name}")
        entries[name] = element
    return entries


def signature(element: ET.Element) -> str:
    """Compare resource content independently of indentation between resources."""
    copy = deepcopy(element)
    copy.tail = None
    return ET.tostring(copy, encoding="unicode")


def flat_entries(catalogs: dict[str, Catalog]) -> dict[str, Entry]:
    """Assign stable TRS keys, including an editable row per default plural quantity."""
    entries = {}
    for kind, catalog in catalogs.items():
        if not catalog.default.is_file():
            raise ValueError(f"Missing default catalog: {catalog.default}")
        for name, element in read(catalog.default).items():
            if element.tag == "string":
                parts = [(None, element)]
            elif element.tag == "plurals":
                parts = [(item.attrib["quantity"], item) for item in element.findall("item")]
            else:
                continue
            for quantity, value in parts:
                key = f"{kind}:{name}"
                if quantity is not None:
                    key += f":{quantity}"
                if key in entries:
                    raise ValueError(f"Duplicate TRS key: {key}")
                entries[key] = Entry(kind, name, element, value, quantity)
    return entries


def editor_element(key: str, entry: Entry, value: ET.Element) -> ET.Element:
    element = deepcopy(value)
    element.tag = "string"
    element.attrib.clear()
    element.attrib.update(entry.resource.attrib)
    element.set("name", key)
    return element


def xml_text(entries: dict[str, ET.Element]) -> str:
    # The website rebuilds <resources> without attributes. Serialize each entry
    # separately so its XLIFF namespace is carried in the string's attributes.
    body = "".join(f"    {signature(element)}\n" for _, element in sorted(entries.items()))
    # Keep whitespace inside multiline string values while producing clean XML diffs.
    body = re.sub(r"[ \t]+(?=\n)", lambda match: "".join(f"&#{ord(char)};" for char in match[0]), body)
    return f'<?xml version="1.0" encoding="utf-8"?>\n<resources>\n{body}</resources>\n'


def write(path: Path, text: str) -> None:
    if path.is_file() and path.read_text(encoding="utf-8") == text:
        return
    path.parent.mkdir(parents=True, exist_ok=True)
    with NamedTemporaryFile(mode="w", encoding="utf-8", dir=path.parent, delete=False) as output:
        temporary = path.parent / output.name
        try:
            output.write(text)
            output.close()
            temporary.replace(path)
        finally:
            temporary.unlink(missing_ok=True)


def editor_locale(kind: str, key: str) -> str:
    return key if kind == "host" else key.removeprefix("values-")


def clean_source_sidecars(catalogs: dict[str, Catalog]) -> int:
    """Remove translation queues and history from source locale directories."""
    removed = 0
    for kind, catalog in catalogs.items():
        pattern = "*" if kind == "host" else "values-*"
        for folder in catalog.locale_root.glob(pattern):
            if folder.is_symlink() or not folder.is_dir() or not LOCALE.fullmatch(editor_locale(kind, folder.name)):
                continue
            for filename in SOURCE_SIDECARS:
                path = folder / filename
                if path.is_file() or path.is_symlink():
                    path.unlink()
                    removed += 1
    return removed


def export_rows(kind: str, path: Path, entries: dict[str, Entry]) -> dict[str, ET.Element]:
    """Flatten module resources, including plural forms, into their TRS keys."""
    rows = {}
    for name, resource in read(path).items():
        variants = (
            [(f":{item.attrib['quantity']}", item) for item in resource.findall("item")]
            if resource.tag == "plurals" else [("", resource)]
        )
        for suffix, value in variants:
            key = f"{kind}:{name}{suffix}"
            entry = entries.get(key, Entry(kind, name, resource, value))
            rows[key] = editor_element(key, entry, value)
    return rows


def read_history(path: Path) -> dict[str, str]:
    if not path.is_file():
        return {}
    records = json.loads(path.read_text(encoding="utf-8"))
    if not isinstance(records, dict) or not all(isinstance(value, str) for value in records.values()):
        raise ValueError(f"{path}: expected a map of translation timestamps.")
    return records


def json_text(records: dict) -> str:
    return json.dumps(records, ensure_ascii=False, indent=2, sort_keys=True) + "\n"


def equivalent_signature(entry: Entry, value: ET.Element) -> str:
    """Compare a localized value independently of the catalog prefix."""
    element = editor_element(entry.name, entry, value)
    text = element.text
    if not len(element) and text and text.startswith('"') and text.endswith('"'):
        inner = text[1:-1]
        if " ".join(inner.split()) == inner and '"' not in inner:
            element.text = inner
    return signature(element)


def matching_entries(entries: dict[str, Entry]) -> list[list[str]]:
    """Group equivalent defaults, keeping string and plural forms distinct."""
    groups = defaultdict(list)
    for key, entry in entries.items():
        if entry.resource.get("translatable") != "false":
            default = equivalent_signature(entry, entry.value) if entry.quantity is None else signature(entry.resource)
            groups[(entry.quantity, default)].append(key)
    return [
        keys for (_, keys) in sorted(groups.items(), key=lambda group: group[0][0] != "other")
        if len(keys) > 1
    ]


def share_locale_translations(
    localized: dict[str, ET.Element],
    groups: list[list[str]],
    entries: dict[str, Entry],
    folders: dict[str, Path],
    pending: dict[Path, list[tuple[Entry, ET.Element]]],
) -> None:
    """Fill gaps only when all available translations in a group agree."""
    for keys in groups:
        available = {equivalent_signature(entries[key], localized[key]): localized[key] for key in keys if key in localized}
        if len(available) != 1:
            continue
        value = next(iter(available.values()))
        for key in keys:
            if key in localized:
                continue
            entry = entries[key]
            if entry.quantity not in (None, "other") and f"{key.rsplit(':', 1)[0]}:other" not in localized:
                continue
            element = editor_element(key, entry, value)
            try:
                validate(element, entry)
            except ValueError:
                continue
            localized[key] = element
            pending[folders[key.split(":", 1)[0]] / "strings.xml"].append((entry, element))


def export_project(app: str, target: Path, *, migrate: bool = False) -> None:
    catalogs = catalogs_for(app)
    entries = flat_entries(catalogs)
    host_path = target / "host/strings.xml"
    previous_host = read(host_path)
    legacy = any(":" not in key for key in previous_host)
    if legacy and not migrate:
        raise ValueError(f"{host_path}: legacy TRS layout. Use --migrate-trs to replace the legacy catalog.")

    state = read_import_state(app)
    groups = matching_entries(entries)
    pending = defaultdict(list)
    host = {key: editor_element(key, entry, entry.value) for key, entry in entries.items()}
    translatable = {key for key, entry in entries.items() if entry.resource.get("translatable") != "false"}
    translation_dir = target / "translations"
    locales = {
        editor_locale(kind, folder.name)
        for kind, catalog in catalogs.items()
        for folder in catalog.locale_root.glob("*" if kind == "host" else "values-*")
        if folder.is_dir() and not folder.is_symlink()
    }
    if translation_dir.is_dir():
        locales.update(path.name for path in translation_dir.iterdir() if path.is_dir())
    locales.update(path.split("/")[0] for path in state.unmatched)
    outputs = {target / name: value for name, value in state.metadata.items() if not (target / name).exists()}
    empty_queues = []
    for locale in sorted(locales):
        if not LOCALE.fullmatch(locale):
            continue
        folder = translation_dir / locale
        if folder.is_symlink():
            raise ValueError(f"{folder}: expected a locale directory, found a symbolic link.")
        source_folders = {
            kind: catalog.translation(locale if kind == "host" else f"values-{locale}").parent
            for kind, catalog in catalogs.items()
        }
        localized = {}
        for kind, source in source_folders.items():
            localized.update(export_rows(kind, source / "strings.xml", entries))
        localized = {key: value for key, value in localized.items() if key in translatable}
        share_locale_translations(localized, groups, entries, source_folders, pending)
        previous_localized = read(folder / "strings.xml")
        if legacy:
            previous = {key: value for key, value in previous_localized.items() if ":" not in key}
            backup = folder / "legacy_strings.xml"
            if previous:
                outputs[backup] = xml_text(read(backup) | previous)
        outputs[folder / "strings.xml"] = xml_text(localized)

        for filename in QUEUES:
            path = folder / filename
            relative = f"{locale}/{filename}"
            baseline = state.imported.get(relative, {})
            previous = read(path)
            preserved = {key: DefusedET.fromstring(value) for key, value in state.unmatched.get(relative, {}).items()}
            local = {}
            for kind, source in source_folders.items():
                local.update(export_rows(kind, source / filename, entries))
            if filename == "missing_strings.xml":
                local = {key: host[key] for key in translatable - localized.keys()} | {
                    key: value for key, value in local.items() if key not in host
                }
                previous = {key: value for key, value in previous.items() if key not in host}
            elif filename == "updated_strings.xml":
                local |= {
                    key: host[key]
                    for key in localized
                    if key in previous_host and signature(host[key]) != signature(previous_host[key])
                    and key not in baseline
                    and (key not in previous_localized or signature(localized[key]) == signature(previous_localized[key]))
                }
            rows = preserved | {
                key: value for key, value in previous.items() if signature(value) != baseline.get(key)
            } | local
            rows.update({key: value for key, value in previous.items()
                         if key in baseline and signature(value) != baseline[key]})
            if rows:
                outputs[path] = xml_text(rows)
            elif path.is_file():
                empty_queues.append(path)

        history_path = folder / "history.json"
        history = state.unmatched.get(f"{locale}/history.json", {}) | read_history(history_path)
        for kind, source in source_folders.items():
            for name, timestamp in read_history(source / "history.json").items():
                # History can be recorded for a resource whose text was removed.
                key = f"{kind}:{name}"
                history[key] = max(timestamp, history.get(key, timestamp))
        if history:
            outputs[history_path] = json_text(history)

    outputs[host_path] = xml_text(host)
    for path in (*outputs, *empty_queues):
        if not path.parent.resolve().is_relative_to(target.resolve()):
            raise ValueError(f"{path.parent}: output directory points outside {target}.")
    for path, text in outputs.items():
        write(path, text)
    for path in empty_queues:
        path.unlink()
    write_locale_changes(pending)
    logger.info("Exported %s to %s (%d keys, %d locales).", app, target, len(host), len(locales))


def export_all(directory: Path, *, migrate: bool = False) -> None:
    """Write both projects before removing any source files."""
    if migrate:
        for app in PROJECTS:
            source = directory / app
            host = read(source / "host/strings.xml")
            if any(":" not in key for key in host):
                import_project(app, source)
    for app in PROJECTS:
        export_project(app, directory / app, migrate=migrate)
    removed = sum(clean_source_sidecars(catalogs_for(app)) for app in PROJECTS)
    for app in PROJECTS:
        import_state_path(app).unlink(missing_ok=True)
    logger.info("Removed %d source sidecar files from the patches repository.", removed)


def placeholders(element: ET.Element) -> set[tuple[int, str, str]]:
    """Require the same positional XLIFF arguments on import."""
    result = set()
    for sequence, child in enumerate(element.iter(XLIFF), 1):
        matches = [match for match in FORMAT.finditer("".join(child.itertext())) if match[2] != "%"]
        if len(matches) != 1 or not child.get("id"):
            raise ValueError("invalid XLIFF argument")
        match = matches[0]
        conversion = "f" if match[2] in "feg" else match[2]
        result.add((int(match[1] or sequence), child.attrib["id"], conversion))
    raw = "".join(element.itertext())
    if result and len([match for match in FORMAT.finditer(raw) if match[2] != "%"]) != len(result):
        raise ValueError("unexpected format argument outside XLIFF")
    if result and {position for position, _, _ in result} != set(range(1, len(result) + 1)):
        raise ValueError("invalid format argument positions")
    return result


def validate(value: ET.Element, entry: Entry) -> None:
    if value.tag != "string":
        raise ValueError("expected a string")
    if entry.catalog == "host":
        return
    if placeholders(value) != placeholders(entry.value):
        raise ValueError("XLIFF arguments differ from the default")
    styled = any(child.tag in STYLES for child in entry.value.iter() if child is not entry.value)
    for child in value.iter():
        if child is value or child.tag in {XLIFF, ET.Comment}:
            continue
        if not styled or child.tag not in STYLES or set(child.attrib) - ({"color"} if child.tag == "font" else set()):
            raise ValueError(f"unsupported markup: {child.tag}")
    raw = "".join(value.itertext())
    quoted = False
    for match in re.finditer(r'\\(?:u[0-9a-fA-F]{4}|[^u])?|["\']', raw):
        if match[0] == '"':
            quoted = not quoted
        if (match[0] == "'" and not quoted) or match[0] == "\\":
            raise ValueError("invalid Android string escaping")


def escape_apostrophes(value: ET.Element, entry: Entry) -> ET.Element:
    """Encode plain editor apostrophes without changing existing Android escapes."""
    if entry.catalog == "host":
        return value
    value = deepcopy(value)
    quoted = False

    def escape(text: str) -> str:
        nonlocal quoted
        parts = []
        for match in re.finditer(r'\\(?:u[0-9a-fA-F]{4}|[^u])?|["\']|[^\\"\']+', text):
            token = match[0]
            if token == '"':
                quoted = not quoted
            parts.append(r"\'" if token == "'" and not quoted else token)
        return "".join(parts)

    def visit(node: ET.Element) -> None:
        if node.text:
            node.text = escape(node.text)
        for child in node:
            if child.tag is not ET.Comment:
                visit(child)
            if child.tail:
                child.tail = escape(child.tail)

    visit(value)
    return value


def restore_legacy_placeholders(value: ET.Element, entry: Entry) -> ET.Element:
    """Wrap plain printf tokens when they match the current XLIFF arguments."""
    if entry.catalog == "host" or value.tag != "string" or len(value) or not value.text:
        return value
    expected = {position: (name, conversion) for position, name, conversion in placeholders(entry.value)}
    if not expected:
        return value
    text = value.text
    matches = [match for match in FORMAT.finditer(text) if match[2] != "%"]
    if len(matches) != len(expected):
        return value

    converted = deepcopy(value)
    converted.text = text[:matches[0].start()]
    positions = set()
    implicit_position = 0
    for sequence, match in enumerate(matches, 1):
        if match[1]:
            position = int(match[1])
        else:
            implicit_position += 1
            position = implicit_position
        name, conversion = expected.get(position, ("", ""))
        actual = "f" if match[2] in "feg" else match[2]
        if actual != conversion or position in positions:
            return value
        positions.add(position)
        argument = ET.SubElement(converted, XLIFF, id=name)
        argument.text = match[0] if match[1] else f"%{position}${match[0][1:]}"
        end = matches[sequence].start() if sequence < len(matches) else len(text)
        argument.tail = text[match.end():end]
    return converted


def merge_locale(
    resources: dict[str, ET.Element], changes: list[tuple[Entry, ET.Element]], *, partial_plurals: bool = False
) -> None:
    plurals = defaultdict(dict)
    for entry, value in changes:
        localized = deepcopy(value)
        localized.attrib.clear()
        if entry.quantity is None:
            original = resources.get(entry.name, entry.resource)
            localized.attrib.update({key: attr for key, attr in original.attrib.items() if key != "translatable"})
            resources[entry.name] = localized
        else:
            localized.tag = "item"
            localized.set("quantity", entry.quantity)
            plurals[entry.name][entry.quantity] = localized

    for name, changed in plurals.items():
        resource = resources.get(name)
        if resource is None and "other" not in changed and not partial_plurals:
            logger.info("Waiting for the 'other' form before importing %s.", name)
            continue
        resource = resource if resource is not None else ET.Element("plurals", name=name)
        quantities = {item.attrib["quantity"]: item for item in resource}
        resource[:] = list((quantities | changed).values())
        resources[name] = resource


def write_locale_changes(pending: dict[Path, list[tuple[Entry, ET.Element]]]) -> None:
    """Write changed resources while retaining the existing locale file layout."""
    outputs = {}
    for path, changes in pending.items():
        root = read_root(path)
        original = named_resources(root, path)
        resources = deepcopy(original)
        merge_locale(resources, changes, partial_plurals=path.name in QUEUES)
        modified = {
            key
            for key, value in resources.items()
            if key not in original or signature(original[key]) != signature(value)
        }
        if modified:
            root[:] = [resources.get(element.get("name"), element) for element in root]
            root.extend(resources[key] for key in sorted(resources.keys() - original.keys()))
            root.text = "\n    "
            for child in root:
                child.tail = "\n    "
            root[-1].tail = "\n"
            outputs[path] = '<?xml version="1.0" encoding="utf-8"?>\n' + ET.tostring(root, encoding="unicode") + "\n"
    for path, text in outputs.items():
        write(path, text)


def legacy_default(element: ET.Element) -> str:
    """Compare legacy editor text with the Android representation."""
    value = deepcopy(element)
    value.attrib.clear()
    if value.text and value.text.startswith('"'):
        last = value[-1] if len(value) else value
        field = "tail" if len(value) else "text"
        end = getattr(last, field)
        if end and end.endswith('"'):
            value.text = value.text[1:]
            setattr(last, field, getattr(last, field)[:-1])
    for node in value.iter():
        if node.text:
            node.text = node.text.replace(r"\n", "\n").replace(r"\'", "'")
        if node is not value and node.tail:
            node.tail = node.tail.replace(r"\n", "\n").replace(r"\'", "'")
    return signature(value)


def legacy_translation(value: ET.Element, entry: Entry) -> ET.Element:
    value = deepcopy(value)
    if entry.catalog != "host":
        for node in value.iter():
            if node.text:
                node.text = node.text.replace("\n", r"\n")
            if node is not value and node.tail:
                node.tail = node.tail.replace("\n", r"\n")
    return value


def locale_folders(source: Path) -> list[Path]:
    return [folder for folder in sorted((source / "translations").glob("*"))
            if LOCALE.fullmatch(folder.name) and folder.is_dir()]


def locale_file(catalogs: dict[str, Catalog], kind: str, locale: str, filename: str) -> Path:
    key = locale if kind == "host" else f"values-{locale}"
    return catalogs[kind].translation(key).with_name(filename)


def collect_sidecars(
    folder: Path, catalogs: dict[str, Catalog], routes: dict[str, Entry], state: ImportedSidecars,
    pending: dict[Path, list[tuple[Entry, ET.Element]]], histories: dict[Path, dict[str, str]],
    *, legacy: bool = False,
) -> None:
    locale = folder.name
    for filename in QUEUES:
        relative = f"{locale}/{filename}"
        for key, element in read(folder / filename).items():
            original = signature(element)
            entry = routes.get(key)
            if entry is not None and legacy:
                element = legacy_translation(element, entry)
            if entry is not None and filename == "forced_strings.xml":
                try:
                    element = restore_legacy_placeholders(element, entry)
                    element = escape_apostrophes(element, entry)
                    validate(element, entry)
                except ValueError as error:
                    logger.warning("%s: kept forced entry %s in TRS only: %s", folder, key, error)
                    entry = None
            if entry is None:
                state.unmatched.setdefault(relative, {})[key] = original
                continue
            destination = locale_file(catalogs, entry.catalog, locale, filename)
            pending[destination].append((entry, element))
            state.imported.setdefault(relative, {})[key] = original

    relative = f"{locale}/history.json"
    for key, timestamp in read_history(folder / "history.json").items():
        kind, separator, name = key.partition(":")
        if not separator and key in routes:
            entry = routes[key]
            kind, name = entry.catalog, entry.name
        if kind not in catalogs or not name:
            state.unmatched.setdefault(relative, {})[key] = timestamp
            continue
        destination = locale_file(catalogs, kind, locale, "history.json")
        if destination not in histories:
            histories[destination] = read_history(destination)
        records = histories[destination]
        records[name] = max(timestamp, records.get(name, timestamp))


def collect_legacy_edits(
    app: str, source: Path, host: dict[str, ET.Element],
    pending: dict[Path, list[tuple[Entry, ET.Element]]],
    state: ImportedSidecars, histories: dict[Path, dict[str, str]],
) -> None:
    """Find current string destinations using the legacy English catalog."""
    catalogs = catalogs_for(app)
    if app == "music":
        catalogs.update({
            kind: catalog for kind, catalog in catalogs_for("youtube").items() if kind.startswith("shared_")
        })
    by_default = defaultdict(list)
    by_name = defaultdict(list)
    for entry in flat_entries(catalogs).values():
        if entry.quantity is None and entry.resource.get("translatable") != "false":
            default = legacy_default(entry.value)
            by_default[default].append(entry)
            by_name[entry.name].append((default, entry))

    routes = {name: matches[0][1] for name, matches in by_name.items() if name not in host and len(matches) == 1}
    for name, value in host.items():
        if value.tag != "string":
            continue
        default = legacy_default(value)
        matches = (
            [entry for current, entry in by_name[name] if default == current]
            if name in by_name else by_default.get(default, [])
        )
        if len(matches) == 1:
            routes[name] = matches[0]

    skipped = set()
    for folder in locale_folders(source):
        locale = folder.name
        collect_sidecars(folder, catalogs, routes, state, pending, histories, legacy=True)
        localized = (
            read(folder / "legacy_strings.xml") | read(folder / "strings.xml") | read(folder / "forced_strings.xml")
        )
        for name, value in localized.items():
            if ":" in name:
                continue
            entry = routes.get(name)
            if entry is None:
                skipped.add(name)
                continue
            value = legacy_translation(value, entry)
            try:
                value = restore_legacy_placeholders(value, entry)
                value = escape_apostrophes(value, entry)
                validate(value, entry)
            except ValueError as error:
                logger.warning("%s: skipped legacy %s: %s", folder, name, error)
                continue
            destination = locale_file(catalogs, entry.catalog, locale, "strings.xml")
            pending[destination].append((entry, value))
    if skipped:
        logger.warning("%s: skipped %d legacy keys without a unique matching default.", source, len(skipped))


def collect_translations(
    source: Path, catalogs: dict[str, Catalog], exported_host: dict[str, ET.Element],
    pending: dict[Path, list[tuple[Entry, ET.Element]]],
    state: ImportedSidecars, histories: dict[Path, dict[str, str]], *, protect_web_edits: bool,
) -> None:
    entries = {key: entry for key, entry in flat_entries(catalogs).items()
               if entry.resource.get("translatable") != "false"}
    by_name = defaultdict(list)
    for entry in entries.values():
        if entry.quantity is None:
            by_name[entry.name].append(entry)
    sidecar_routes = entries | {name: matches[0] for name, matches in by_name.items() if len(matches) == 1}
    current_translations: dict[Path, dict[str, ET.Element]] = {}
    for folder in locale_folders(source):
        collect_sidecars(folder, catalogs, sidecar_routes, state, pending, histories)
        path = folder / "strings.xml"
        for key, element in read(path).items():
            entry = entries.get(key)
            if entry is None:
                continue
            element = escape_apostrophes(element, entry)
            destination = locale_file(catalogs, entry.catalog, folder.name, path.name)
            exported = exported_host.get(key)
            current = editor_element(key, entry, entry.value)
            if exported is None or signature(exported) != signature(current):
                if protect_web_edits:
                    if destination not in current_translations:
                        current_translations[destination] = read(destination)
                    local = current_translations[destination].get(entry.name)
                    if local is not None and entry.quantity is not None:
                        local = local.find(f"item[@quantity='{entry.quantity}']")
                    if local is None or signature(editor_element(key, entry, local)) != signature(element):
                        raise ValueError(f"{path}: {key} has a translation to review because its default changed.")
                logger.warning("%s: skipped %s because the default changed since export.", path, key)
                pending[destination.with_name("updated_strings.xml")].append((entry, current))
                continue
            try:
                validate(element, entry)
            except ValueError as error:
                raise ValueError(f"{path}: {key}: {error}") from error
            pending[destination].append((entry, element))


def import_project(app: str, source: Path, *, protect_web_edits: bool = False) -> None:
    exported_host = read(source / "host/strings.xml")
    if not exported_host:
        raise ValueError(f"{source}: export this project in the ReSeam TRS format first.")

    pending = defaultdict(list)
    histories: dict[Path, dict[str, str]] = {}
    state = ImportedSidecars()
    metadata = [source / name for name in PROJECT_METADATA]
    metadata.extend(folder / "legacy_strings.xml" for folder in locale_folders(source))
    state.metadata = {str(path.relative_to(source)): path.read_text(encoding="utf-8")
                      for path in metadata if path.is_file()}

    if any(":" not in key for key in exported_host):
        if protect_web_edits:
            raise ValueError(f"{source}: use trs-export --migrate-trs for a legacy catalog.")
        collect_legacy_edits(app, source, exported_host, pending, state, histories)
    else:
        collect_translations(
            source, catalogs_for(app), exported_host, pending, state, histories, protect_web_edits=protect_web_edits
        )

    write_locale_changes(pending)
    for path, records in histories.items():
        write(path, json_text(records))
    write(import_state_path(app), json_text(asdict(state)))
    logger.info("Imported %s from %s.", app, source)


def sync_catalogs() -> int:
    """Fill matching translations using both apps' local catalogs."""
    catalogs: dict[str, Catalog] = {}
    entries: dict[str, Entry] = {}
    for app in PROJECTS:
        app_catalogs = catalogs_for(app)
        catalogs.update({f"{app}/{kind}": catalog for kind, catalog in app_catalogs.items()})
        entries.update({f"{app}/{key}": entry for key, entry in flat_entries(app_catalogs).items()})

    groups = matching_entries(entries)
    locales = {
        editor_locale(kind.split("/", 1)[1], locale)
        for kind, catalog in catalogs.items()
        for locale in catalog.locales
    }
    pending = defaultdict(list)
    for locale in sorted(locales):
        if not LOCALE.fullmatch(locale):
            continue
        folders = {
            key: catalog.translation(locale if key.endswith("/host") else f"values-{locale}").parent
            for key, catalog in catalogs.items()
        }
        localized = {}
        for key, folder in folders.items():
            localized.update(export_rows(key, folder / "strings.xml", entries))
        share_locale_translations(localized, groups, entries, folders, pending)

    write_locale_changes(pending)
    return sum(map(len, pending.values()))


def sync(directory: Path) -> None:
    """Collect both projects before overwriting their exported translation files."""
    for app in PROJECTS:
        import_project(app, directory / app, protect_web_edits=True)
    logger.info("Filled %d missing entries across patch catalogs.", sync_catalogs())
    export_all(directory)
