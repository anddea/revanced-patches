# Copyright (C) 2026 anddea

"""Check missing strings keys."""

from __future__ import annotations

import logging
from typing import TYPE_CHECKING

from config.settings import Settings
from utils.xml_processor import XMLProcessor

if TYPE_CHECKING:
    from pathlib import Path

logger = logging.getLogger("xml_tools")
BLACKLIST: set[str] = {
    "revanced_custom_seekbar_color_invalid_toast",
    "revanced_extended_settings_search_hint",
    "revanced_extended_settings_search_history_summary_off",
    "revanced_extended_settings_search_history_summary_on",
    "revanced_extended_settings_search_history_title",
    "revanced_extended_settings_search_no_results_summary",
    "revanced_extended_settings_search_no_results_title",
    "revanced_extended_settings_search_remove_message",
    "revanced_preference_category_po_token_visitor_data",
    "revanced_sb_color_opacity_label",
    "revanced_sb_share_copy_settings_success",
    "revanced_settings_search_hint",
    "revanced_spoof_streaming_data_client_entry_tv_embedded",
    "revanced_spoof_streaming_data_client_entry_web_legacy",
    "revanced_spoof_streaming_data_po_token_summary",
    "revanced_spoof_streaming_data_po_token_title",
    "revanced_spoof_streaming_data_po_token_visitor_data_about_summary",
    "revanced_spoof_streaming_data_po_token_visitor_data_about_title",
    "revanced_spoof_streaming_data_user_dialog_message",
    "revanced_spoof_streaming_data_visitor_data_summary",
    "revanced_spoof_streaming_data_visitor_data_title",
    "revanced_swipe_brightness_distance_dip_invalid_toast",
    "revanced_swipe_brightness_distance_dip_summary",
    "revanced_swipe_brightness_distance_dip_title",
    "revanced_swipe_lowest_value_auto_brightness_overlay_text",
}


def extract_keys(path: Path) -> set[str]:
    """Extract keys from XML file.

    Args:
        path: Path to XML file

    Returns:
        set of extracted keys

    """
    _, _, strings = XMLProcessor.parse_file(path)
    return set(strings)


def process(app: str, base_dir: Path) -> None:
    """Process prefs files to find missing keys.

    Args:
        app: Application name (youtube/music)
        base_dir: Base directory of RVX patches operations

    """
    settings = Settings()
    upstream = Settings()
    upstream.BASE_DIR = base_dir.parent if base_dir.name == "patches" else base_dir
    upstream_paths = {
        path for path, _ in upstream.string_catalogs(app, include_shared=True).values() if path.is_file()
    }
    legacy_path = base_dir / "src/main/resources" / app / "settings/host/values/strings.xml"
    if legacy_path.is_file():
        upstream_paths.add(legacy_path)
    if not upstream_paths:
        logger.warning("No upstream string catalogs found in %s", base_dir)
        return

    local_keys = set()
    for path, _locales in settings.string_catalogs(app, include_shared=True).values():
        for key in extract_keys(path):
            local_keys.update((key, f"morphe_{key}", f"revanced_{key}"))

    upstream_keys = set().union(*(extract_keys(path) for path in upstream_paths))
    missing_keys = upstream_keys - local_keys - BLACKLIST

    # Log results
    if missing_keys:
        logger.info("❌ Missing keys found:")
        for key in sorted(missing_keys):
            logger.info(key)
    else:
        logger.info("✅ No missing keys found")
