# Copyright (C) 2026 anddea

"""Sort strings in destination."""

import logging
from pathlib import Path

from config.settings import Settings
from handlers.trs import QUEUES
from utils.xml_processor import XMLProcessor

logger = logging.getLogger("xml_tools")


def sort_file(path: Path) -> None:
    """Sort strings in XML file alphabetically.

    Args:
        path: Path to XML file to sort

    """
    try:
        _, root, _ = XMLProcessor.parse_file(path)
        if root is None:
            return
        named = iter(sorted(root.findall("./*[@name]"), key=lambda elem: elem.attrib["name"]))
        ordered = [next(named) if "name" in elem.attrib else elem for elem in root]
        if ordered == list(root):
            return
        root[:] = ordered
        XMLProcessor.write_file(path, root)
        logger.debug("Sorted strings in %s", path)

    except Exception:
        logger.exception("Failed to sort %s: ", path)


def process(app: str) -> None:
    """Process all files for an app.

    Args:
        app: Application name (youtube/music)

    """
    for host_path, locales in Settings().string_catalogs(app, include_translation_queues=True).values():
        sort_file(host_path)
        for lang_dir in locales.values():
            for filename in ("strings.xml", *QUEUES):
                path = lang_dir / filename
                if path.is_file():
                    sort_file(path)
