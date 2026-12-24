#!/usr/bin/env python3
"""Verify patch-option branding in a built APK, including source PNG identity."""
import argparse
import json
import re
import subprocess
import xml.etree.ElementTree as ET
import zipfile
from pathlib import Path


def nodes(value):
    if isinstance(value, dict):
        yield value
        for child in value.values():
            yield from nodes(child)
    elif isinstance(value, list):
        for child in value:
            yield from nodes(child)


def verify(apk, aapt2, icon, source, music=False, launcher_only=False):
    def dump(*args):
        return subprocess.check_output([str(aapt2), "dump", *args], text=True)

    table = dump("resources", str(apk))
    blocks = re.split(r"(?m)^    resource ", table)[1:]
    resources = {}
    ids = {}
    for block in blocks:
        match = re.match(r"(0x[0-9a-f]+) (\S+)", block)
        if match:
            ids[match[2]] = match[1]
            resources[match[2]] = block

    def xml(path):
        return dump("xmltree", str(apk), "--file", path)

    def ref(name):
        assert name in ids, f"Missing {name}"
        return "@" + ids[name]

    with zipfile.ZipFile(apk) as archive:
        names = set(archive.namelist())
        settings = json.loads(archive.read("assets/reseam/rvx-patches/settings.json"))
        settings = {n["key"]: n for n in nodes(settings) if "key" in n}
        assert settings["revanced_custom_branding_icon"]["default"] == icon
        assert settings["revanced_custom_branding_apply_to_rvx_settings"]["default"] is True
        assert f'() "{icon}"' in resources["string/revanced_custom_branding_default_icon"]

        launcher_ref = ref(f"mipmap/revanced_launcher_{icon}")
        manifest = xml("AndroidManifest.xml")
        application = manifest.split("E: application ", 1)[1].split("E: ", 1)[0]
        assert re.search(r"android:icon[^\n]*=" + re.escape(launcher_ref) + r"\b", application)
        assert "android:roundIcon" not in application
        enabled = []
        for alias in re.split(r"E: activity-alias \(line=\d+\)", manifest)[1:]:
            alias = alias.split("E: intent-filter", 1)[0]
            match = re.search(r'android:name[^\n]*="(\.revanced_[^"]+)"', alias)
            if match and re.search(r"android:enabled[^\n]*=true", alias):
                enabled.append(match[1])
                assert launcher_ref in alias
        headers = ["action_bar_logo"] if music else [
            "yt_wordmark_header_light", "yt_wordmark_header_dark",
            "yt_premium_wordmark_header_light", "yt_premium_wordmark_header_dark",
        ]
        if icon == "rvx_system" and not music:
            # A custom app name can change the suffix, but exactly one alias must be active.
            assert len(enabled) == 1 and re.fullmatch(r"\.revanced_rvx_system_\d+", enabled[0]), enabled
            choices = settings["revanced_custom_branding_icon"]["choices"]
            for prefix in ("rvx_", "rvx_newyear_"):
                assert {prefix + suffix for suffix in ("system", "black", "white")} <= {item["value"] for item in choices}
                for qualifier, preset in (("", prefix + "white"), ("-night", prefix + "black")):
                    launcher = xml(f"res/mipmap{qualifier}-anydpi/revanced_launcher_{prefix}system.xml")
                    manual = xml(f"res/mipmap-anydpi/revanced_launcher_{preset}.xml")
                    for role in ("foreground", "background"):
                        layer = ref(f"mipmap/revanced_adaptive_{role}_{preset}")
                        assert layer in launcher and layer in manual
                    for role in ("custom_branding_splash", "notification_icon"):
                        wrapper = xml(f"res/drawable{qualifier}/revanced_{role}_{prefix}system.xml")
                        assert ref(f"drawable/revanced_{role}_{preset}") in wrapper
                    for header in headers:
                        base = "revanced_custom_branding_header_"
                        manual_header = f"{base}{preset}_{header}"
                        ref("drawable/" + manual_header)
                        for density in ("mdpi", "hdpi", "xhdpi", "xxhdpi", "xxxhdpi"):
                            assert f"res/drawable-{density}/{manual_header}.png" in names
                        theme = "dark" if qualifier else "light"
                        if header.endswith("_" + theme):
                            wrapper = xml(f"res/drawable/{base}{prefix}system_{header}.xml")
                            assert ref("drawable/" + manual_header) in wrapper
                    assert f"res/mipmap-night-anydpi/revanced_launcher_{preset}.xml" not in names
            return {"apk": str(apk), "icon": icon, "status": "pass", "automatic": True, "manual": True, "headers": True}

        assert enabled == [f".revanced_{icon}_1"], enabled

        if not launcher_only:
            launcher = xml(f"res/mipmap-anydpi/revanced_launcher_{icon}.xml")
            for role, resource_type in (("background", "mipmap"), ("foreground", "mipmap"), ("monochrome", "drawable")):
                assert f"E: {role}" in launcher
                assert ref(f"{resource_type}/revanced_adaptive_{role}_{icon}") in launcher
            monochrome = xml(f"res/drawable/revanced_adaptive_monochrome_{icon}.xml")
            notification = xml(f"res/drawable/revanced_notification_icon_{icon}.xml")
            mono_file = next((source / "monochrome" / "drawable").glob("*.xml"))
            for path in ET.parse(mono_file).iter("path"):
                data = path.get("{http://schemas.android.com/apk/res/android}pathData")
                if data:
                    assert data in monochrome, "Monochrome artwork differs from source"
                    assert data in notification, "Notification artwork differs from source"
            for density in ("mdpi", "hdpi", "xhdpi", "xxhdpi", "xxxhdpi"):
                for role in ("background", "foreground"):
                    base = ("adaptiveproduct_youtube_music_" if music else "adaptiveproduct_youtube_")
                    filename = base + role + "_color_108.png"
                    target = f"res/mipmap-{density}/revanced_adaptive_{role}_{icon}.png"
                    assert archive.read(target) == (source / "launcher" / f"mipmap-{density}" / filename).read_bytes(), target

        for header in headers:
            name = f"revanced_custom_branding_header_{icon}_{header}"
            ref("drawable/" + name)
            if not launcher_only:
                for density in ("mdpi", "hdpi", "xhdpi", "xxhdpi", "xxxhdpi"):
                    target = f"res/drawable-{density}/{name}.png"
                    assert archive.read(target) == (source / "header" / f"drawable-{density}" / f"{header}.png").read_bytes(), target
            else:
                assert launcher_ref in xml(f"res/drawable/{name}.xml")

        splash_name = f"revanced_custom_branding_splash_{icon}"
        ref("drawable/" + splash_name)
        splash_xml = f"res/drawable/{splash_name}.xml"
        if splash_xml in names:
            splash = xml(splash_xml)
            if launcher_only:
                assert launcher_ref in splash
            else:
                assert "E: animated-vector" in splash
                # Every rewritten local animation/vector reference must still resolve.
                pending = [splash_xml]
                visited = set()
                while pending:
                    path = pending.pop()
                    if path in visited:
                        continue
                    visited.add(path)
                    for rid in re.findall(r"=@(0x[0-9a-f]+)", xml(path)):
                        if rid.startswith("0x01"):
                            continue  # Android framework interpolators and colors.
                        matches = [name for name, value in ids.items() if value == rid]
                        assert matches, f"Unresolved splash reference {rid}"
                        name = matches[0]
                        if name.startswith("drawable/"):
                            target = "res/" + name + ".xml"
                            if target in names:
                                pending.append(target)
                assert len(visited) > 1, "Missing animated splash companions"
        assert "@drawable/" + splash_name in resources[f"style/revanced_custom_branding_system_splash_{icon}"]
        settings_icon = xml(f"res/drawable/revanced_rvx_settings_icon_{icon}.xml")
        assert "RvxSettingsIconFallbackDrawable" in settings_icon or "E: vector" in settings_icon
        ref(f"drawable/revanced_notification_icon_{icon}")

    return {"apk": str(apk), "icon": icon, "status": "pass", "launcher": True, "headers": True,
                "splash": True, "settings": True, "monochrome": not launcher_only, "notification": True}


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--apk", type=Path, required=True)
    parser.add_argument("--aapt2", type=Path, required=True)
    parser.add_argument("--icon", required=True)
    parser.add_argument("--source", type=Path, required=True)
    parser.add_argument("--music", action="store_true")
    parser.add_argument("--launcher-only", action="store_true")
    args = parser.parse_args()
    print(json.dumps(verify(args.apk, args.aapt2, args.icon, args.source,
                            args.music, args.launcher_only), indent=2))


if __name__ == "__main__":
    main()
