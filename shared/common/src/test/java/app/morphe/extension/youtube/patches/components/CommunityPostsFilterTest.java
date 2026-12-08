/*
 * Copyright (C) 2026 lavinhoque33
 * Licensed under the GNU General Public License v3.0 or later.
 */

package app.morphe.extension.youtube.patches.components;

import static app.morphe.extension.shared.patches.components.Filter.FilterContentType.IDENTIFIER;
import static app.morphe.extension.shared.patches.components.Filter.FilterContentType.PATH;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;


import org.junit.Before;
import org.junit.After;
import java.util.function.Supplier;
import app.morphe.extension.music.patches.lyrics.LyricsTestEnv;
import app.morphe.extension.youtube.settings.FeedSettings;
import app.morphe.extension.youtube.settings.FeedCommunityPostsSettings;
import org.junit.Test;

import java.lang.reflect.Field;
import java.nio.charset.StandardCharsets;
import java.util.List;

import app.morphe.extension.shared.patches.components.Filter;
import app.morphe.extension.shared.patches.components.Filter.FilterContentType;
import app.morphe.extension.shared.patches.components.StringFilterGroup;
import app.morphe.extension.youtube.shared.PlayerType;
import app.morphe.extension.youtube.shared.RootView;
import app.morphe.extension.youtube.shared.NavigationBar;

public class CommunityPostsFilterTest {
    // A converted root can use lockup in its path but retain a different identifier.
    private static final String INHERITED_ID = "video_lockup_with_attachment.eml-fe|ae0b730421953a37";
    private static final String LOCKUP_PATH = "lockup.eml-fe|8c3f407b04ae7a1f|CellType|";
    private static final String LEGACY_POST_ID = "images_post_root_slim.eml-fe|a1";
    private static final byte[] POST_BUFFER = "\n\013FEpost_home".getBytes(StandardCharsets.US_ASCII);
    private static final byte[] VIDEO_BUFFER = "\n\007FEwatch".getBytes(StandardCharsets.US_ASCII);
    private static final Supplier<byte[]> VIDEO_BYTES = () -> VIDEO_BUFFER;

    private FeedComponentsFilter filter;
    private List<StringFilterGroup> identifierCallbacks;
    private List<StringFilterGroup> pathCallbacks;

    @Before
    public void setUp() throws Exception {
        LyricsTestEnv.bootstrap();
        FeedComponentsFilter.setBrowseId("FEwhat_to_watch");
        PlayerType.setFromString("NONE");
        Field latch = NavigationBar.class.getDeclaredField("navButtonLatch");
        latch.setAccessible(true);
        latch.set(null, null);
        RootView.setSearchQueryClass(null);
        FeedCommunityPostsSettings.hideCommunityPostsHomeRelatedVideos.setValue(true);
        FeedCommunityPostsSettings.hideCommunityPostsSubscriptions.setValue(false);
        FeedCommunityPostsSettings.hideCommunityPostsChannel.setValue(false);
        FeedSettings.hideLatestPosts.setValue(false);

        filter = new FeedComponentsFilter();
        identifierCallbacks = callbacks("identifierCallbacks");
        pathCallbacks = callbacks("pathCallbacks");
    }

    @After
    public void resetState() {
        FeedCommunityPostsSettings.hideCommunityPostsHomeRelatedVideos.setValue(false);
        FeedCommunityPostsSettings.hideCommunityPostsSubscriptions.setValue(false);
        FeedCommunityPostsSettings.hideCommunityPostsChannel.setValue(false);
        FeedSettings.hideLatestPosts.setValue(false);
        RootView.setSearchQueryClass(null);
        FeedComponentsFilter.clearBrowseId();
        PlayerType.setFromString("NONE");
    }

    @Test
    public void hidesWholePostByActualPathAndEndpoint() {
        assertTrue(isFiltered(INHERITED_ID, LOCKUP_PATH, () -> POST_BUFFER));
        assertFalse(isFiltered(INHERITED_ID, LOCKUP_PATH, () -> VIDEO_BUFFER));
        assertFalse(isFiltered(INHERITED_ID, LOCKUP_PATH + "ContainerType|", () -> POST_BUFFER));
        assertFalse(isFiltered(INHERITED_ID, LOCKUP_PATH + "cell.eml|a1|CellType|", () -> POST_BUFFER));
        assertFalse(isFiltered(INHERITED_ID, "horizontal_shelf.eml|a1|CellType|" + LOCKUP_PATH,
                () -> POST_BUFFER));

        FeedCommunityPostsSettings.hideCommunityPostsHomeRelatedVideos.setValue(false);
        assertFalse(isFiltered(INHERITED_ID, LOCKUP_PATH, VIDEO_BYTES));
    }

    @Test
    public void channelAndSubscriptionsHaveSeparateOptIns() {
        FeedComponentsFilter.setBrowseId("UCexample");
        assertFalse(isFiltered(INHERITED_ID, LOCKUP_PATH, VIDEO_BYTES));
        FeedCommunityPostsSettings.hideCommunityPostsChannel.setValue(true);
        assertTrue(isFiltered(INHERITED_ID, LOCKUP_PATH, () -> POST_BUFFER));

        FeedComponentsFilter.setBrowseId("FEsubscriptions");
        assertFalse(isFiltered(INHERITED_ID, LOCKUP_PATH, VIDEO_BYTES));
        PlayerType.setFromString("WATCH_WHILE_MAXIMIZED");
        assertTrue(isFiltered(INHERITED_ID, LOCKUP_PATH, () -> POST_BUFFER));

        PlayerType.setFromString("NONE");
        FeedCommunityPostsSettings.hideCommunityPostsSubscriptions.setValue(true);
        assertTrue(isFiltered(INHERITED_ID, LOCKUP_PATH, () -> POST_BUFFER));
    }

    @Test
    public void keepsStandalonePageBodiesAndPreservesLegacyChannelOverride() {
        assertTrue(isFiltered(LEGACY_POST_ID, LEGACY_POST_ID + "|CellType|", VIDEO_BYTES));

        FeedCommunityPostsSettings.hideCommunityPostsChannel.setValue(true);
        FeedComponentsFilter.setBrowseId("FEcommunity_page");
        assertFalse(isFiltered(INHERITED_ID, LOCKUP_PATH, VIDEO_BYTES));
        assertTrue(isFiltered(LEGACY_POST_ID, LEGACY_POST_ID + "|CellType|", VIDEO_BYTES));

        FeedComponentsFilter.setBrowseId("FEpost_detail");
        assertFalse(isFiltered(INHERITED_ID, LOCKUP_PATH, VIDEO_BYTES));
    }

    @Test
    public void latestPostsShelfKeepsItsOwnSetting() {
        String shelf = "post_shelf.eml-fe|a1";
        assertFalse(isFiltered(shelf, shelf + "|CellType|", VIDEO_BYTES));
        FeedSettings.hideLatestPosts.setValue(true);
        assertTrue(isFiltered(shelf, shelf + "|CellType|", VIDEO_BYTES));
    }

    @Test
    public void searchPostShelfIsRemovedAsAWhole() {
        String shelf = "horizontal_shelf.eml-fe|a1|CellType|";
        byte[] posts = "post_base_wrapper_slim.eml".getBytes(StandardCharsets.US_ASCII);
        RootView.setSearchQueryClass("query");
        assertTrue(isFiltered("", shelf, () -> posts));
        assertFalse(isFiltered("", shelf, () -> VIDEO_BUFFER));
        assertFalse(isFiltered("", shelf + "cell.eml|b1|CellType|", () -> posts));

        PlayerType.setFromString("WATCH_WHILE_MAXIMIZED");
        assertFalse(isFiltered("", shelf, () -> posts));
        PlayerType.setFromString("NONE");
        RootView.setSearchQueryClass(null);
        assertFalse(isFiltered("", shelf, () -> posts));
        RootView.setSearchQueryClass("query");
        FeedCommunityPostsSettings.hideCommunityPostsHomeRelatedVideos.setValue(false);
        assertFalse(isFiltered("", shelf, () -> posts));
    }

    @SuppressWarnings("unchecked")
    private List<StringFilterGroup> callbacks(String fieldName) throws ReflectiveOperationException {
        Field field = Filter.class.getDeclaredField(fieldName);
        field.setAccessible(true);
        return (List<StringFilterGroup>) field.get(filter);
    }

    private boolean isFiltered(String identifier, String path, Supplier<byte[]> buffer) {
        return matches(identifierCallbacks, identifier, IDENTIFIER, path, buffer)
                || matches(pathCallbacks, path, PATH, path, buffer);
    }

    private boolean matches(List<StringFilterGroup> groups, String input, FilterContentType type,
                            String path, Supplier<byte[]> buffer) {
        for (StringFilterGroup group : groups) {
            var result = group.check(input);
            if (result.isFiltered()
                    && filter.isFiltered(path, "", "", buffer.get(), group, type, result.getMatchedIndex())) {
                return true;
            }
        }

        return false;
    }
}
