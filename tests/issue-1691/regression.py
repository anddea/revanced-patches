"""Exercise the overflow mapper with the project protobuf and the action button settings."""
import os
import re
import subprocess
import tempfile
from pathlib import Path

root = Path(__file__).resolve().parents[2]
common = root / "shared/common/src/main"
proto = common / "proto/app/morphe/extension/youtube/innertube/feed_card_layout.proto"
patches = common / "java/app/morphe/extension/youtube/patches"
actions = (patches / "components/ActionButtonsFilter.java").read_text()
layout = (patches / "RestoreOldVideoActionBarPatch.java").read_text()
cache = Path(os.getenv("GRADLE_USER_HOME", Path.home() / ".gradle")) / "caches/modules-2/files-2.1/com.google.protobuf"
protoc = os.getenv("PROTOC") or next((cache / "protoc/4.36.2").glob("*/*.exe"))
library = os.getenv("PROTOBUF_JAVALITE") or next((cache / "protobuf-javalite/4.36.2").glob("*/*.jar"))


def block(source, signature):
    start = source.index(signature)
    return source[start:source.index("\n    }", start) + 6]


enum = block(actions, "public enum ActionButton").replace("@NonNull", "")
lookup = block(actions, "static ActionButton getActionButton").replace("@NonNull", "")
settings = set(re.findall(r"PlayerActionButtonsSettings\.(\w+)", enum)) | {"hideActionButtonIndex"}
toggles = "\n".join(f"static Toggle {key} = new Toggle();" for key in sorted(settings))
mapper = block(layout, "private static VideoActionBarViewModel withButtonIcons")
if "filterOverflow(" in mapper:
    mapper += block(layout, "private static boolean hideMenuItem")
    mapper += block(layout, "private static VideoActionBarViewModel filterOverflow")

fixture = """
import java.util.*;
import java.util.function.*;
import com.google.protobuf.ByteString;
import app.morphe.extension.youtube.innertube.FeedCardLayoutOuterClass.*;

class Toggle { boolean value; boolean getValue() { return value; } }
class PlayerActionButtonsSettings { SETTINGS }
class Logger { static void printDebug(Supplier<String> text) {} }
class ActionButtonsFilter {
    ENUM
    LOOKUP
    static Map<String,String> serverIcons = new HashMap<>();
    static final String TOGGLED_ICON_KEY = "|toggled";
    static String buttonIcon(String key) { return null; }
    static VideoActionBarViewModel mapButtons(VideoActionBarViewModel bar,
            BiFunction<ButtonViewModel,Boolean,ButtonViewModel> mapper) { return bar; }
    MAPPER
    static VideoActionBarViewModel bar(VideoActionBarItemContent... items) {
        var overflow = VideoActionBarOverflow.newBuilder().addAllMenuItems(List.of(items))
                .addShownItems(items[0]).setMenuStyle(1);
        return VideoActionBarViewModel.newBuilder().setLayoutStyle(6)
                .addActions(VideoActionBarItem.newBuilder().setContent(items[0]))
                .addActions(VideoActionBarItem.newBuilder().setContent(
                        VideoActionBarItemContent.newBuilder().setOverflow(overflow))).build();
    }
    public static void main(String[] args) throws Exception {
        PlayerActionButtonsSettings.hidePlaylistButton.value = true;
        PlayerActionButtonsSettings.hideReportButton.value = true;
        PlayerActionButtonsSettings.hideDownloadButton.value = true;
        PlayerActionButtonsSettings.hideLikeDislikeButton.value = true;
        var save = VideoActionBarItemContent.newBuilder().setSaveButton(AddToPlaylistButtonViewModel.newBuilder()).build();
        var report = VideoActionBarItemContent.newBuilder().setButton(ButtonViewModel.newBuilder()
                .setIconName("yt_outline_experimental_flag_black_24")).build();
        var download = VideoActionBarItemContent.newBuilder().setDownloadButton(VideoActionBarDownloadButton.newBuilder()).build();
        var like = VideoActionBarItemContent.newBuilder().setLikeButton(LikeButtonViewModel.newBuilder()).build();
        var other = VideoActionBarItemContent.newBuilder().setClipButton(ByteString.EMPTY).build();
        var header = VideoActionBarItemContent.newBuilder().setMenuHeader(ByteString.EMPTY).build();
        var unknown = VideoActionBarItemContent.parseFrom(new byte[]{8, 42});
        var original = bar(save, report, other, download, like, unknown);
        var result = VideoActionBarViewModel.parseFrom(withButtonIcons(original).toByteArray());
        var menu = result.getActions(1).getContent().getOverflow();
        assert menu.getMenuItemsList().equals(List.of(other, unknown)) : "hidden actions still in More";
        assert menu.getShownItemsList().equals(List.of(save));
        assert menu.getMenuStyle() == 1 && result.getLayoutStyle() == 6;
        assert original.getActions(0).equals(result.getActions(0));
        assert withButtonIcons(bar(save, header, report)).getActionsCount() == 1;
        var keep = bar(other, unknown);
        assert withButtonIcons(keep) == keep;
        PlayerActionButtonsSettings.hideActionButtonIndex.value = true;
        assert withButtonIcons(original) == original;
    }
}
"""
with tempfile.TemporaryDirectory() as directory:
    path = Path(directory) / "ActionButtonsFilter.java"
    path.write_text(fixture.replace("ENUM", enum).replace("LOOKUP", lookup)
                    .replace("SETTINGS", toggles).replace("MAPPER", mapper))
    subprocess.run([protoc, "-I", proto.parent, "--java_out=lite:" + directory, proto], check=True)
    subprocess.run(["javac", "-cp", library, "-d", directory, *path.parent.rglob("*.java")], check=True)
    subprocess.run(["java", "-ea", "-cp", directory + os.pathsep + str(library), "ActionButtonsFilter"], check=True)
