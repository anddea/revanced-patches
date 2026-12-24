"""Replay the share target paths through the YouTube action filter."""
import subprocess
import tempfile
from pathlib import Path

root = Path(__file__).resolve().parents[2]
source = (root / "shared/common/src/main/java/app/morphe/extension/youtube/patches/components/ActionButtonsFilter.java").read_text()
fields = source[source.index("    private static final String COMPACT_CHANNEL_BAR_PREFIX"):source.index("        accessibilityGroupList.addAll(")]
callback = source[source.index("    public boolean isFiltered(String path"):source.index("    @Override\n    public boolean isFiltered(Object contextSource")]
fixture = r"""
import java.util.*;
import static java.nio.charset.StandardCharsets.ISO_8859_1;

class Toggle {
    boolean value;
    boolean getValue() { return value; }
}
class PlayerActionButtonsSettings {
    static Toggle hideActionBar = new Toggle(), hideActionButtonIndex = new Toggle(),
        hideMoreButton = new Toggle(), disableLikeDislikeGlow = new Toggle(), hideRemixButton = new Toggle();
}
record StringFilterGroup(Toggle setting, String... paths) {}
record Result(boolean isFiltered) {}
class StringFilterGroupList { Result check(String s) { return new Result(false); } }
class ByteArrayFilterGroupList { Result check(byte[] b) { return new Result(false); } }
record ByteArrayFilterGroup(Toggle setting, String... keys) {
    Result check(byte[] b) {
        return new Result(Arrays.stream(keys).anyMatch(new String(b, ISO_8859_1)::contains));
    }
}
class StringUtils {
    static boolean startsWithAny(String s, String... keys) { return false; }
}
class ActionButtonsFilter {
    enum FilterContentType { PATH }
    static boolean IS_20_22_OR_GREATER = true;
    List<StringFilterGroup> callbacks = new ArrayList<>();
    void addIdentifierCallbacks(StringFilterGroup... groups) {}
    void addPathCallbacks(StringFilterGroup... groups) { callbacks.addAll(List.of(groups)); }
    FIELDS
    }
    CALLBACK
    boolean hidden(String path, String action) {
        for (var group : callbacks) {
            if (group.setting() != null && !group.setting().getValue()) continue;
            for (String key : group.paths()) {
                int i = path.indexOf(key);
                if (i >= 0 && isFiltered(path, "", "", action.getBytes(ISO_8859_1), group,
                        FilterContentType.PATH, i)) return true;
            }
        }
        return false;
    }
    public static void main(String[] args) {
        var filter = new ActionButtonsFilter();
        String parent = "share_sheet_container.eml-fe|1|ContainerType|ContainerType|"
                + "share_sheet_share_targets_first_party_segment.eml-fe|2|ContainerType|";
        String row = parent + "share_sheet_first_party_share_target.eml-fe|3|ContainerType|";
        String remix = "\012\005REMIX";
        assert !filter.hidden(row, remix);
        PlayerActionButtonsSettings.hideRemixButton.value = true;
        assert filter.hidden(row, remix) : "Remix still visible";
        assert filter.hidden(row, "/remix_delhi_dark.png");
        assert !filter.hidden(parent, remix);
        assert !filter.hidden(row + "ImageType|", remix);
        assert !filter.hidden(row.replace("first_party", "third_party"), remix);
        assert !filter.hidden(row.replace("share_sheet_container", "unrelated"), remix);
        assert !filter.hidden(row, "COPY_PASTE");
        assert !filter.hidden(row, "QUICK_SHARE_SAMSUNG");
        assert !filter.hidden(row, "Post titled REMIX");
        assert !filter.hidden(row, "");
        assert !filter.hidden("overflow_menu_button.eml|", remix);
        PlayerActionButtonsSettings.hideRemixButton.value = false;
        assert !filter.hidden(row, remix);
    }
}
"""
with tempfile.TemporaryDirectory() as directory:
    path = Path(directory) / "ActionButtonsFilter.java"
    path.write_text(fixture.replace("FIELDS", fields).replace("CALLBACK", callback))
    subprocess.run(["javac", str(path)], check=True)
    subprocess.run(["java", "-ea", "-cp", directory, "ActionButtonsFilter"], check=True)
