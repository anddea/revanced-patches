package app.morphe.extension.youtube.patches.player;

import static org.junit.Assert.*;

import android.content.res.Configuration;
import android.content.res.Resources;
import android.view.View;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;

import java.lang.reflect.Field;
import java.util.LinkedHashMap;
import java.util.Map;

import app.morphe.extension.shared.utils.BaseThemeUtils;
import app.morphe.extension.youtube.shared.PlayerControlsVisibility;
import app.morphe.extension.youtube.shared.PlayerType;
import app.morphe.extension.youtube.shared.VideoInformation;

public class BufferedSeekbarPatchTest {
    private final Map<Field, Object> saved = new LinkedHashMap<>();
    private final Configuration configuration = new Configuration();
    private final View seekbar = new View(null) {
        private final Resources resources = new Resources(null, null, null) {
            @Override
            public Configuration getConfiguration() {
                return configuration;
            }
        };

        @Override
        public Resources getResources() {
            return resources;
        }
    };

    private void state(Class<?> owner, String name, Object value) throws Exception {
        Field field = owner.getDeclaredField(name);
        field.setAccessible(true);
        if (!saved.containsKey(field)) saved.put(field, field.get(null));
        field.set(null, value);
    }

    @Before
    public void hiddenDarkPortraitVideo() throws Exception {
        configuration.orientation = Configuration.ORIENTATION_PORTRAIT;
        state(BaseThemeUtils.class, "isDarkModeEnabled", true);
        state(PlayerType.class, "currentPlayerType", PlayerType.WATCH_WHILE_MAXIMIZED);
        state(PlayerControlsVisibility.class, "currentPlayerControlsVisibility",
                PlayerControlsVisibility.PLAYER_CONTROLS_VISIBILITY_HIDDEN);
        state(VideoInformation.class, "videoIsLiveStream", false);
    }

    @After
    public void restoreState() throws Exception {
        for (Map.Entry<Field, Object> entry : saved.entrySet()) entry.getKey().set(null, entry.getValue());
    }

    @Test
    public void restoresOnlyFullyFadedBufferOutsideScrubbing() {
        float restored = BufferedSeekbarPatch.restoreBufferedFade(seekbar, 0f, false);
        assertTrue(restored > 0f && restored < 1f);
        assertEquals(0.25f, BufferedSeekbarPatch.restoreBufferedFade(seekbar, 0.25f, false), 0f);
        assertEquals(1f, BufferedSeekbarPatch.restoreBufferedFade(seekbar, 1f, false), 0f);
        assertEquals(0f, BufferedSeekbarPatch.restoreBufferedFade(seekbar, 0f, true), 0f);
    }

    @Test
    public void preservesVisibleAndTransitioningControls() throws Exception {
        for (PlayerControlsVisibility visibility : PlayerControlsVisibility.values()) {
            if (visibility == PlayerControlsVisibility.PLAYER_CONTROLS_VISIBILITY_HIDDEN) continue;
            state(PlayerControlsVisibility.class, "currentPlayerControlsVisibility", visibility);
            assertFalse(BufferedSeekbarPatch.isHiddenPortraitWatch(seekbar));
            assertEquals(0f, BufferedSeekbarPatch.restoreBufferedFade(seekbar, 0f, false), 0f);
        }
    }

    @Test
    public void excludesShortsFeedMiniplayerAndFullscreen() throws Exception {
        for (PlayerType type : PlayerType.values()) {
            if (type == PlayerType.WATCH_WHILE_MAXIMIZED) continue;
            state(PlayerType.class, "currentPlayerType", type);
            assertFalse(type.name(), BufferedSeekbarPatch.isHiddenPortraitWatch(seekbar));
        }
    }

    @Test
    public void excludesLandscapeLightAndUnresolvedThemes() throws Exception {
        configuration.orientation = Configuration.ORIENTATION_LANDSCAPE;
        assertFalse(BufferedSeekbarPatch.isHiddenPortraitWatch(seekbar));
        configuration.orientation = Configuration.ORIENTATION_PORTRAIT;
        state(BaseThemeUtils.class, "isDarkModeEnabled", false);
        assertFalse(BufferedSeekbarPatch.isHiddenPortraitWatch(seekbar));
        state(BaseThemeUtils.class, "isDarkModeEnabled", null);
        assertFalse(BufferedSeekbarPatch.isHiddenPortraitWatch(seekbar));
    }

    @Test
    public void preservesLiveStreams() throws Exception {
        state(VideoInformation.class, "videoIsLiveStream", true);
        assertFalse(BufferedSeekbarPatch.isHiddenPortraitWatch(seekbar));
        assertEquals(0f, BufferedSeekbarPatch.restoreBufferedFade(seekbar, 0f, false), 0f);
    }
}
