"""Run the production branches with a small host fixture. Requires JDK 21."""
import subprocess
import tempfile
from pathlib import Path

root = Path(__file__).resolve().parents[2]
patches = root / 'shared/common/src/main/java/app/morphe/extension/youtube/patches'
source = (patches / "components/FeedComponentsFilter.java").read_text()


def method(signature):
    start = source.index(signature)
    return source[start:source.index("\n    }", start) + 6]


code = method("private boolean hideShelves(")
fixture = """
import java.util.*;
class Regression {
    static final String BROWSE_ID_LIBRARY = "library", BROWSE_ID_LIBRARY_PLAYLIST = "playlist",
            BROWSE_ID_HOME = "home", BROWSE_ID_NOTIFICATION_INBOX = "inbox",
            BROWSE_ID_SUBSCRIPTION = "subs", EXPLORE_PAGE_BROWSE_ID_SUFFIX = "_explore";
    static final Set<String> EXPLORE_PAGE_BROWSE_IDS = Set.of("explore");
    static java.util.function.Supplier<java.util.stream.Stream<String>> whitelistBrowseId =
            () -> java.util.stream.Stream.of("library"), knownBrowseId = () -> java.util.stream.Stream.of("home");
    String browseId;
    record Toggle(boolean getValue) {}
    static class FeedCarouselShelfSettings {
        static Toggle hideCarouselShelfHome = new Toggle(true), hideCarouselShelfSearch = new Toggle(false),
                hideCarouselShelfSubscriptions = new Toggle(false);
    }
    static class RootView {
        static boolean player, search;
        static String getBrowseId() { return "subs"; }
        static boolean isPlayerActive() { return player; }
        static boolean isSearchBarActive() { return search; }
    }
    static class PlayerType {
        static PlayerType getCurrent() { return new PlayerType(); }
        boolean isMaximizedOrFullscreen() { return RootView.player; }
    }
    static class EngagementPanel {
        static boolean description;
        static boolean isDescription() { return description; }
    }
    enum NavigationButton {
        HOME, LIBRARY, SUBSCRIPTIONS;
        static NavigationButton current = SUBSCRIPTIONS;
        static NavigationButton getSelectedNavigationButton() { return current; }
    }
    static class StringUtils {
        static boolean equalsAny(String value, String... list) { return Arrays.asList(list).contains(value); }
    }
""" + code + """
    public static void main(String[] args) {
        Regression filter = new Regression();
        filter.browseId = "home";
        assert filter.hideShelves() : "Stale Subscriptions tab overrode Home";
        RootView.search = true;
        assert !filter.hideShelves();
        RootView.search = false;
        for (String id : List.of("library", "playlist", "explore", "subs")) {
            filter.browseId = id;
            assert !filter.hideShelves();
        }
        NavigationButton.current = NavigationButton.LIBRARY;
        RootView.player = true;
        assert filter.hideShelves();
        EngagementPanel.description = true;
        assert !filter.hideShelves();
    }
}
"""
with tempfile.TemporaryDirectory() as directory:
    java = Path(directory) / 'Regression.java'
    java.write_text(fixture)
    subprocess.run(['java', '-ea', java], check=True)
