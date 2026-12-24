package app.morphe.extension.shared.patches.components;

import static org.junit.Assert.*;
import java.util.List;
import org.junit.Before;
import org.junit.After;
import org.junit.Test;
import app.morphe.extension.music.patches.lyrics.LyricsTestEnv;
import app.morphe.extension.youtube.innertube.BrowseResponseOuterClass.BrowseTab;
import app.morphe.extension.youtube.innertube.BrowseResponseOuterClass.TabRenderer;
import app.morphe.extension.youtube.patches.components.ExploreMenuFilter;
import app.morphe.extension.youtube.settings.ExploreMenuComponentsSettings;

public class ExploreTabsTest {
    private boolean music, posts, explore;
    @Before public void setup() {
        LyricsTestEnv.bootstrap();
        music = ExploreMenuComponentsSettings.hideMusicMenu.getValue();
        posts = ExploreMenuComponentsSettings.hidePostsMenu.getValue();
        explore = ExploreMenuComponentsSettings.hideExploreButton.getValue();
        ExploreMenuComponentsSettings.hideMusicMenu.setValue(false);
        ExploreMenuComponentsSettings.hidePostsMenu.setValue(false);
        ExploreMenuComponentsSettings.hideExploreButton.setValue(false);
    }
    @After public void restore() {
        ExploreMenuComponentsSettings.hideMusicMenu.setValue(music);
        ExploreMenuComponentsSettings.hidePostsMenu.setValue(posts);
        ExploreMenuComponentsSettings.hideExploreButton.setValue(explore);
    }
    private static Object tab(String id, boolean selected) {
        return BrowseTab.newBuilder().setTabRenderer(TabRenderer.newBuilder()
                .setTabIdentifier(id).setSelected(selected)).build();
    }
    @Test public void hidesOnlyTheRequestedDestination() {
        Object home = tab("HOME", true), music = tab("ATTRIBUTE_FILTER_TYPE_MUSIC_BROAD", false);
        Object posts = tab("ATTRIBUTE_FILTER_TYPE_BROWSE_FEED_POSTS", false);
        ExploreMenuComponentsSettings.hideMusicMenu.setValue(true);
        assertEquals(List.of(home, posts), ExploreMenuFilter.filterBrowseTabs(List.of(home, music, posts)));
        ExploreMenuComponentsSettings.hidePostsMenu.setValue(true);
        assertEquals(List.of(home), ExploreMenuFilter.filterBrowseTabs(List.of(home, music, posts)));
    }
    @Test public void hidingExploreKeepsTheSelectedAndUnknownTabs() {
        Object selected = tab("ATTRIBUTE_FILTER_TYPE_MUSIC_BROAD", true);
        Object more = tab("ATTRIBUTE_FILTER_TYPE_BROWSE_FEED_MORE", false);
        Object unknown = tab("FUTURE_TAB", false);
        ExploreMenuComponentsSettings.hideExploreButton.setValue(true);
        assertEquals(List.of(selected, unknown), ExploreMenuFilter.filterBrowseTabs(List.of(selected, more, unknown)));
    }
    @Test public void loneTabAndMalformedDataRemainUsable() {
        ExploreMenuComponentsSettings.hideExploreButton.setValue(true);
        var one = List.of(tab("ATTRIBUTE_FILTER_TYPE_MUSIC_BROAD", false));
        assertSame(one, ExploreMenuFilter.filterBrowseTabs(one));
        var malformed = List.of(new Object(), new Object());
        assertSame(malformed, ExploreMenuFilter.filterBrowseTabs(malformed));
        assertNull(ExploreMenuFilter.filterBrowseTabs(null));
    }
}
