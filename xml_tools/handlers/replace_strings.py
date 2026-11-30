# Copyright (C) 2026 anddea

"""Module for updating XML strings from source to target files."""

from __future__ import annotations

import logging
from pathlib import Path
from typing import Any
from xml.etree import ElementTree as ET

from defusedxml import ElementTree as DefusedET

from config.settings import Settings
from handlers import trs
from utils.xml_processor import XMLProcessor

logger = logging.getLogger("xml_tools")

MORPHE_STRING_NAME_REPLACEMENTS: tuple[tuple[str, str], ...] = (
    ("morphe_hide_filter_bar_in_comments_", "revanced_hide_category_bar_in_comments_"),
    ("morphe_remember_live_stream_", "morphe_remember_livestream_"),
    ("morphe_spoof_app_version_target_entry_21_11", "revanced_spoof_app_version_target_entry_21_11_484"),
)


def _normalize_morphe_string_name(name: str) -> str:
    """Normalize Morphe string names to the naming used by this project."""
    for source_prefix, target_prefix in MORPHE_STRING_NAME_REPLACEMENTS:
        if name.startswith(source_prefix):
            return target_prefix + name[len(source_prefix) :]

    return name


def _replace_morphe_brand_text(element: ET.Element) -> bool:
    """Replace Morphe branding only inside string text nodes."""
    changed = False
    for node in element.iter():
        if node.text and "Morphe" in node.text:
            node.text = node.text.replace("Morphe", "RVX")
            changed = True
        if node.tail and "Morphe" in node.tail:
            node.tail = node.tail.replace("Morphe", "RVX")
            changed = True

    return changed


def replace_morphe_brand_text_in_file(path: Path) -> None:
    """Replace Morphe branding in an existing strings.xml file."""
    _, root, _ = XMLProcessor.parse_file(path)
    if root is None:
        return

    changed = False
    for elem in root.findall(".//string"):
        changed = _replace_morphe_brand_text(elem) or changed

    if changed:
        XMLProcessor.write_file(path, root)
        logger.debug("Updated Morphe branding in %s", path)


def _find_source_translation_files(source_base_path: Path, lang_code: str, app: str) -> list[Path]:
    """Find source translations for the app, shared directories, and SponsorBlock.

    Matches 'ar' to 'values-ar-rSA', 'in' to 'values-in', etc.

    Args:
        source_base_path: The base directory containing 'values-*' folders.
        lang_code: The two-letter language code (e.g., 'ar').
        app: The application identifier ('youtube' or 'music').

    Returns:
        A list of paths to the 'strings.xml' files if found.

    """
    matching_dir = next(
        (d for d in source_base_path.iterdir() if d.is_dir() and d.name.startswith(f"values-{lang_code}")),
        None,  # Default to None if no directory matches
    )

    found_paths: list[Path] = []
    if matching_dir:
        # Check for app-specific strings
        app_file = matching_dir / f"{app}/strings.xml"
        if app_file.exists():
            found_paths.append(app_file)

        # Check for shared strings
        shared_file = matching_dir / "shared/strings.xml"
        if shared_file.exists():
            found_paths.append(shared_file)

        # Check for shared-youtube strings
        shared_yt_file = matching_dir / "shared-youtube/strings.xml"
        if shared_yt_file.exists():
            found_paths.append(shared_yt_file)

        # SponsorBlock translations are stored separately from the app strings.
        sponsorblock_file = matching_dir / "sponsorblock/strings.xml"
        if sponsorblock_file.exists():
            found_paths.append(sponsorblock_file)

    return found_paths


def update_strings(
    target_path: Path,
    source_path: Path,
    filter_keys: set[str] | None = None,
) -> None:
    """Update target XML file with strings from source file.

    Args:
        target_path: Path to target XML file
        source_path: Path to source XML file
        filter_keys: Optional set of keys to filter which strings are updated.
                     If None, all strings are updated (subject to blacklist).

    """
    blacklist: set[str] = {
        "morphe_settings_name_entry_1",
        "morphe_settings_name_entry_2",
        "morphe_settings_name_entry_3",
        "morphe_settings_name_entry_4",
        "revanced_enable_swipe_brightness_summary_off",
        "revanced_enable_swipe_brightness_summary_on",
        "revanced_enable_swipe_volume_summary_off",
        "revanced_enable_swipe_volume_summary_on",
    }
    try:
        # Parse source and target files
        _, target_root, _ = XMLProcessor.parse_file(target_path)
        _, source_root, source_strings = XMLProcessor.parse_file(source_path)

        if target_root is None and not target_path.exists():
            target_root = ET.Element("resources")
        if target_root is None or source_root is None:
            logger.error("Failed to parse files: %s or %s", target_path, source_path)
            return

        # Create a dictionary of existing elements
        existing_elements: dict[str, Any] = {
            elem.get("name"): elem  # type: ignore[dict-item]
            for elem in target_root.findall("./*[@name]")
            if elem.get("name") is not None
        }

        updated = False
        # Update existing strings or add new ones
        for original_name, data in source_strings.items():
            normalized_name = _normalize_morphe_string_name(original_name)
            names_to_process = [normalized_name]

            # Always add a copy of the string renamed to 'revanced' if applicable
            if normalized_name.startswith("morphe_"):
                names_to_process.append("revanced_" + normalized_name[7:])

            # Skip if any of the derived names are blacklisted
            if any(name in blacklist for name in names_to_process):
                continue

            # Apply filter if provided
            if filter_keys is not None and not any(name in filter_keys for name in names_to_process):
                continue

            for name in names_to_process:
                if filter_keys is not None and name not in filter_keys:
                    continue
                updated = True
                new_elem: Any = DefusedET.fromstring(data["text"])
                new_elem.set("name", name)
                _replace_morphe_brand_text(new_elem)

                if name in existing_elements:
                    existing_elem: Any = existing_elements[name]
                    # Replace attributes and children
                    existing_elem.tag = new_elem.tag
                    existing_elem.attrib.clear()
                    existing_elem.attrib.update(new_elem.attrib)
                    existing_elem[:] = new_elem[:]
                    existing_elem.text = new_elem.text
                    existing_elem.tail = new_elem.tail
                else:
                    target_root.append(new_elem)

        if not updated:
            return

        # Write updated file
        XMLProcessor.write_file(target_path, target_root)
        logger.debug("Updated strings in %s", target_path)

    except Exception:
        logger.exception("Failed to update strings in %s: ", target_path)


def update_base_strings(base_path: Path, rvx_base_path: Path, host_keys: set[str]) -> None:
    """Update the base strings.xml file from RVX source."""
    source_path = base_path / "host/values/strings.xml"
    rvx_source_path = rvx_base_path / "settings/host/values/strings.xml"
    if rvx_source_path.exists():
        update_strings(source_path, rvx_source_path, filter_keys=host_keys)
    replace_morphe_brand_text_in_file(source_path)


def sync_translations(translations_path: Path, rvx_base_path: Path, host_keys: set[str]) -> None:
    """Sync translation folders and strings from RVX source."""
    rvx_translations = rvx_base_path / "translations"
    if not rvx_translations.exists():
        return

    # Create new translation folders if they don't exist
    for lang_dir in rvx_translations.iterdir():
        if not lang_dir.is_dir():
            continue
        lang = lang_dir.name
        dest_lang_dir = translations_path / lang
        dest_strings_path = dest_lang_dir / "strings.xml"
        source_strings_path = lang_dir / "strings.xml"

        if source_strings_path.is_file():
            update_strings(dest_strings_path, source_strings_path, filter_keys=host_keys)


def update_translations_with_keys(
    translations_path: Path,
    base_dir: Path,
    app: str,
    additional_keys: set[str] | None = None,
) -> None:
    """Update translation strings with specific keys."""
    source_base_path = base_dir / "src/main/resources/addresources"
    if not source_base_path.exists():
        source_base_path = base_dir / "patches/src/main/resources/addresources"

    if not source_base_path.is_dir():
        logger.warning("Upstream translations directory not found: %s", source_base_path)
        return

    for lang_dir in translations_path.iterdir():
        if not lang_dir.is_dir():
            continue

        target_path = lang_dir / "strings.xml"

        # Find the corresponding source files (app-specific + shared + SponsorBlock)
        rvx_lang_paths = _find_source_translation_files(source_base_path, lang_dir.name, app)

        if rvx_lang_paths:
            for source_path in rvx_lang_paths:
                logger.debug("Found source %s for target %s", source_path, target_path)
                update_strings(target_path, source_path, filter_keys=additional_keys)
        else:
            logger.warning("No matching source translation found for language: %s", lang_dir.name)


def replace_module_translations(app: str, base_dir: Path, *, is_morphe: bool) -> None:
    """Import translations into existing module keys, validating their resource format."""
    upstream = Settings()
    upstream.BASE_DIR = base_dir.parent if base_dir.name == "patches" else base_dir
    upstream_catalogs = upstream.string_catalogs(app)
    legacy_root = upstream.BASE_DIR / "patches/src/main/resources/addresources"
    pending = {}
    for kind, catalog in trs.catalogs_for(app).items():
        if kind == "host":
            continue
        upstream_default, upstream_locales = upstream_catalogs[kind]
        entries = trs.flat_entries({kind: catalog})
        upstream_entries = trs.export_rows(kind, upstream_default, entries)
        for qualifier, folder in catalog.locales.items():
            locale = qualifier.removeprefix("values-")
            sources = []
            if upstream_default.is_file() and locale in upstream_locales:
                sources = [upstream_locales[locale] / "strings.xml"]
            elif is_morphe and legacy_root.is_dir() and kind == "settings":
                sources = _find_source_translation_files(legacy_root, locale, app)
            changes = {}
            for source in sources:
                for key, value in trs.export_rows(kind, source, entries).items():
                    entry = entries.get(key)
                    if entry is None or entry.resource.get("translatable") == "false":
                        continue
                    if upstream_default.is_file():
                        upstream_value = upstream_entries.get(key)
                        if upstream_value is None or (
                            trs.equivalent_signature(entry, upstream_value)
                            != trs.equivalent_signature(entry, entry.value)
                        ):
                            continue
                    if is_morphe:
                        value = trs.restore_legacy_placeholders(value, entry)
                        _replace_morphe_brand_text(value)
                    try:
                        trs.validate(value, entry)
                    except ValueError:
                        continue
                    changes[key] = (entry, value)
            if changes:
                pending[folder / "strings.xml"] = list(changes.values())
    trs.write_locale_changes(pending)



def process(app: str, base_dir: Path) -> None:
    """Process files to update strings and copy new translation folders.

    Args:
        app: Application name (youtube/music).
        base_dir: Base directory of RVX patches operations.

    """
    settings = Settings()
    base_path = settings.get_resource_path(app, "settings")
    translations_path = settings.get_resource_path(app, "translations")
    rvx_base_path = base_dir / "src/main/resources" / app

    is_morphe = "morphe-patches" in str(base_dir)

    replace_module_translations(app, base_dir, is_morphe=is_morphe)

    _, _, host_strings = XMLProcessor.parse_file(base_path / "host/values/strings.xml")
    if not host_strings:
        return

    # Legacy upstream XML can feed the Android host catalog. ReSeam catalogs
    # require matching string forms and XLIFF placeholder IDs.
    update_base_strings(base_path, rvx_base_path, set(host_strings))
    _, _, host_strings = XMLProcessor.parse_file(base_path / "host/values/strings.xml")
    translatable = {name for name, data in host_strings.items() if data.get("translatable") != "false"}
    if is_morphe:
        update_translations_with_keys(translations_path, base_dir, app, translatable)
    else:
        sync_translations(translations_path, rvx_base_path, translatable)
