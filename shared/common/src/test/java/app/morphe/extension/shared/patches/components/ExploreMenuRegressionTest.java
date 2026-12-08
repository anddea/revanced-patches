package app.morphe.extension.shared.patches.components;

import static org.junit.Assert.*;

import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;

import app.morphe.extension.music.patches.lyrics.LyricsTestEnv;
import app.morphe.extension.youtube.settings.ExploreMenuComponentsSettings;

public class ExploreMenuRegressionTest {
    private static final String ROW = "more_drawer.e|ContainerType|CollectionType|CellType|";
    private boolean previousHideMusic;

    private static byte[] buffer(String icon) {
        return icon.getBytes(StandardCharsets.UTF_8);
    }

    @Before public void enableMusicFilter() {
        LyricsTestEnv.bootstrap();
        previousHideMusic = ExploreMenuComponentsSettings.hideMusicMenu.getValue();
        ExploreMenuComponentsSettings.hideMusicMenu.setValue(true);
        // The last parser invocation can belong to a different row or the whole drawer.
        LegacyLithoFilterPatch.setProtoBuffer(ByteBuffer.wrap(buffer("yt_outline_audio")));
    }

    @After public void restoreSettings() {
        ExploreMenuComponentsSettings.hideMusicMenu.setValue(previousHideMusic);
        LegacyLithoFilterPatch.setDirectProtoBuffer((byte[]) null);
    }

    @Test public void staleMusicBufferDoesNotHideGamingRow() {
        LegacyLithoFilterPatch.setDirectProtoBuffer(buffer("yt_outline_gaming"));
        assertFalse(LegacyLithoFilterPatch.isFiltered(new StringBuilder(ROW), "", ROW));
    }

    @Test public void selectedRowUsesItsOwnBuffer() {
        LegacyLithoFilterPatch.setProtoBuffer(ByteBuffer.wrap(buffer("yt_outline_gaming")));
        LegacyLithoFilterPatch.setDirectProtoBuffer(buffer("yt_outline_audio"));
        assertTrue(LegacyLithoFilterPatch.isFiltered(new StringBuilder(ROW), "", ROW));
    }

    @Test public void missingComponentBufferDoesNotHideDrawerFromStaleData() {
        LegacyLithoFilterPatch.setDirectProtoBuffer((byte[]) null);
        assertFalse(LegacyLithoFilterPatch.isFiltered(new StringBuilder(ROW), "", ROW));
    }

    @Test public void disablingSettingRestoresMusic() {
        ExploreMenuComponentsSettings.hideMusicMenu.setValue(false);
        LegacyLithoFilterPatch.setDirectProtoBuffer(buffer("yt_outline_audio"));
        assertFalse(LegacyLithoFilterPatch.isFiltered(new StringBuilder(ROW), "", ROW));
    }

    @Test public void otherLegacyFiltersKeepTheirParserBuffer() {
        LegacyLithoFilterPatch.setDirectProtoBuffer(buffer("yt_outline_gaming"));
        assertTrue(LegacyLithoFilterPatch.isFiltered(new StringBuilder("legacy_buffer_probe"), "", ""));
    }
}
