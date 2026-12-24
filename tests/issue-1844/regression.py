"""Exercise the player flyout filter with mutable settings and both submenu markers."""
import re
import subprocess
import tempfile
from pathlib import Path

root = Path(__file__).resolve().parents[2]
youtube = root / "shared/common/src/main/java/app/morphe/extension/youtube"
source = (youtube / "patches/components/PlayerFlyoutMenuFilter.java").read_text()
source = source[source.index('@SuppressWarnings'):].replace("public final class", "final class")
source = source.replace("@Override", "")
names = set(re.findall(r"PlayerFlyoutMenuSettings\.(hide\w+)", source))
children = ["Ambient", "Help", "Loop", "Pip", "PremiumControls", "StableVolume", "StatsForNerds", "WatchInVr", "YtMusic", "SleepTimer"]
names.update("hidePlayerFlyoutMenu" + child for child in children)
settings = "\n".join(f"static ToggleValue {n} = new ToggleValue();" for n in sorted(names))
fixture = """
import java.util.*;
import static java.nio.charset.StandardCharsets.ISO_8859_1;
class ToggleValue {
    boolean hidden;
    boolean getValue() { return hidden; }
}
class PlayerFlyoutMenuSettings {
    SETTINGS
}
class Filter {
    static boolean IS_20_31_OR_GREATER = true;
    enum FilterContentType { PATH }
    static StringFilterGroup item;
    void addPathCallbacks(StringFilterGroup... groups) { item = groups[2]; }
}
class StringFilterGroup {
    StringFilterGroup(ToggleValue setting, String path) {}
}
class StringTrieSearch {
    String path;
    void addPattern(String s) { path = s; }
    boolean matches(String s) { return s.contains(path); }
}
record Result(boolean isFiltered) {}
class ByteArrayFilterGroup {
    final ToggleValue toggle;
    final List<String> keys = new ArrayList<>();
    ByteArrayFilterGroup(ToggleValue t, String... strings) { toggle = t; keys.addAll(List.of(strings)); }
    ByteArrayFilterGroup(ToggleValue t, String[] strings, byte[]... bytes) {
        this(t, strings);
        for (byte[] b : bytes) keys.add(new String(b, ISO_8859_1));
    }
    Result check(byte[] b) {
        return new Result((toggle == null || toggle.getValue()) &&
                keys.stream().anyMatch(new String(b, ISO_8859_1)::contains));
    }
}
class ByteArrayFilterGroupList extends ArrayList<ByteArrayFilterGroup> {
    void addAll(ByteArrayFilterGroup... groups) { addAll(List.of(groups)); }
    Result check(byte[] b) { return new Result(stream().anyMatch(g -> g.check(b).isFiltered())); }
}
class PlayerType {
    static PlayerType getCurrent() { return new PlayerType(); }
    boolean isNoneOrHidden() { return false; }
    boolean isMaximizedOrFullscreen() { return true; }
}
class ShortsPlayerState {
    static ShortsPlayerState getCurrent() { return new ShortsPlayerState(); }
    boolean isOpen() { return false; }
}
class ExtendedUtils {
    static boolean legacy;
    static boolean isSpoofingToLessThan(String version) { return legacy; }
    static boolean IS_19_30_OR_GREATER = true;
}
class Regression extends PlayerFlyoutMenuSettings {
    static PlayerFlyoutMenuFilter filter = new PlayerFlyoutMenuFilter();
    static boolean hidden(String token) {
        return filter.isFiltered("overflow_menu_item.e", "", "", token.getBytes(ISO_8859_1),
                Filter.item, Filter.FilterContentType.PATH, 0);
    }
    public static void main(String[] args) {
        ToggleValue[] children = {CHILDREN};
        for (var child : children) child.hidden = true;
        String gear = "yt_outline_gear_24";
        assert hidden(gear) : "All children hidden but the parent is still visible";
        assert hidden("yt_outline_experimental_gear_24");
        assert hidden(new String(new byte[]{-102,-58,-50,-1,13}, ISO_8859_1));
        assert !hidden("quality_sheet" + gear);
        assert !hidden("yt_outline_info_circle_");
        for (var child : children) {
            child.hidden = false;
            assert !hidden(gear);
            child.hidden = true;
            assert hidden(gear);
        }
        ExtendedUtils.legacy = true;
        assert !hidden(gear);
        ExtendedUtils.legacy = false;
        hidePlayerFlyoutMenuSleepTimer.hidden = false;
        ExtendedUtils.IS_19_30_OR_GREATER = false;
        assert hidden(gear);
    }
}
""".replace("SETTINGS", settings).replace("CHILDREN", ", ".join("hidePlayerFlyoutMenu" + c for c in children))
with tempfile.TemporaryDirectory() as tmp:
    path = Path(tmp) / "Regression.java"
    path.write_text(fixture + source)
    subprocess.run(["javac", str(path)], check=True)
    subprocess.run(["java", "-ea", "-cp", tmp, "Regression"], check=True)
