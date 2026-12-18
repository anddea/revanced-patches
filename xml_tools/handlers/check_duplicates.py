# Copyright (C) 2026 anddea

"""Check for repeated resource declarations within a string catalog."""

from __future__ import annotations

import logging
from collections import Counter, defaultdict
from typing import TYPE_CHECKING

from defusedxml import ElementTree as DefusedET

from handlers.trs import catalogs_for

if TYPE_CHECKING:
    from pathlib import Path

logger = logging.getLogger("xml_tools")

BLACKLIST: set[frozenset[str]] = {
    frozenset({"revanced_music_lyrics_rime_dict_title", "revanced_music_lyrics_romanization_provider_rime"}),
}


def extract_string_texts(path: Path) -> dict[str, str]:
    """Extract string names and their text content from an XML file."""
    try:
        tree = DefusedET.parse(str(path))
    except (OSError, DefusedET.ParseError):
        logger.exception("Failed to parse %s: ", path)
        return {}

    strings: dict[str, str] = {}
    root = tree.getroot()
    if root is None:
        return strings

    for elem in root.findall(".//string"):
        name = elem.get("name")
        text = "".join(elem.itertext())
        if name and text.strip():
            strings[name] = text

    return strings


def find_duplicate_strings(path: Path) -> dict[str, list[str]]:
    """Find duplicate text, excluding explicitly allowed resource-name groups."""
    names_by_text: defaultdict[str, list[str]] = defaultdict(list)
    for name, text in extract_string_texts(path).items():
        names_by_text[text].append(name)

    return {
        text: names for text, names in names_by_text.items() if len(names) > 1 and frozenset(names) not in BLACKLIST
    }


def find_duplicate_keys(path: Path, *, android: bool = False) -> list[str]:
    """Find repeated declarations in a single default or locale file."""
    root = DefusedET.parse(path).getroot()
    declarations = Counter(
        (element.tag if android else "", name)
        for element in root
        if (name := element.get("name"))
    )
    return sorted(f"{tag}/{name}" if tag else name for (tag, name), count in declarations.items() if count > 1)


def process(app: str) -> None:
    """Report conflicting keys and keep repeated display text available for debugging."""
    for kind, catalog in catalogs_for(app).items():
        paths = [catalog.default, *(folder / "strings.xml" for folder in catalog.locales.values())]
        checked = 0
        duplicates = 0
        for path in paths:
            if not path.is_file():
                continue
            checked += 1
            keys = find_duplicate_keys(path, android=kind == "host")
            if keys:
                duplicates += len(keys)
                logger.error("Duplicate resource keys in %s: %s", path, ", ".join(keys))

        if not duplicates:
            logger.debug("No duplicate resource keys in %s (%d files checked).", catalog.default.parent.parent, checked)
        if logger.isEnabledFor(logging.DEBUG) and catalog.default.is_file():
            for names in find_duplicate_strings(catalog.default).values():
                logger.debug("Repeated display text in %s: %s", catalog.default, ", ".join(sorted(names)))
