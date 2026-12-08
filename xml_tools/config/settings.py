# Copyright (C) 2026 anddea

"""Settings."""

from dataclasses import dataclass
from pathlib import Path


@dataclass
class Settings:
    """Application settings and configuration for XML processing tools.

    This class manages all path configurations and settings for the XML processing tools.
    It automatically resolves absolute paths based on the project structure and
    provides methods to access resource locations.

    """

    def __post_init__(self) -> None:
        self.XML_TOOLS_DIR = Path(__file__).resolve().parent.parent
        self.BASE_DIR = self.XML_TOOLS_DIR.parent

    def get_resource_path(self, app: str, resource_type: str) -> Path:
        """Resolve an Android resource shipped by an app's patch module."""
        module = "youtube-music" if app == "music" else app
        return self.BASE_DIR / "apps" / module / "patch/src/main/resources" / app / resource_type

    def string_catalogs(
        self, app: str, *, include_translation_queues: bool = False, include_shared: bool = False
    ) -> dict[str, tuple[Path, dict[str, Path]]]:
        """Resolve app catalogs, with shared catalogs owned by YouTube by default."""
        module = "youtube-music" if app == "music" else app
        module_root = self.BASE_DIR / "apps" / module
        catalogs = {}
        modules = {kind: module_root / kind for kind in ("settings", "patch")}
        if app == "youtube" or include_shared:
            modules.update({
                "shared_settings": self.BASE_DIR / "shared/common/settings",
                "shared_patch": self.BASE_DIR / "shared/common/patch",
                "universal_patch": self.BASE_DIR / "apps/universal/patch",
            })
        for kind, directory in modules.items():
            root = directory / "src/main/strings"
            locales = {
                path.name.removeprefix("values-"): path
                for path in sorted(root.glob("values-*"))
                if (path / "strings.xml").is_file() or (
                    include_translation_queues and any(
                        (path / filename).is_file()
                        for filename in ("forced_strings.xml", "missing_strings.xml", "updated_strings.xml", "history.json")
                    )
                )
            }
            catalogs[kind] = (root / "values/strings.xml", locales)

        root = self.get_resource_path(app, "translations")
        catalogs["host"] = (
            self.get_resource_path(app, "settings/host/values/strings.xml"),
            {path.name: path for path in sorted(root.glob("*")) if path.is_dir()},
        )
        return catalogs

    # XML file settings
    XML_ENCODING: str = "utf-8"
    MAX_LINE_LENGTH: int = 120
