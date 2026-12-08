package app.morphe.extension.shared.patches.components;

import static org.junit.Assert.*;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;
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

    private static ByteBuffer drawer(boolean direct) {
        ByteBuffer bytes = (direct ? ByteBuffer.allocateDirect(256) : ByteBuffer.allocate(256))
                .order(ByteOrder.LITTLE_ENDIAN);
        // Drawer table points to two row tables in one shared allocation.
        bytes.putShort(16, (short) 8).putShort(18, (short) 12);
        bytes.putShort(20, (short) 4).putShort(22, (short) 8);
        bytes.putInt(32, 16).putInt(36, 64 - 36).putInt(40, 96 - 40);
        for (int row : new int[]{64, 96}) {
            bytes.putShort(row - 16, (short) 6).putShort(row - 14, (short) 8);
            bytes.putShort(row - 12, (short) 4).putInt(row, 16);
        }
        bytes.putInt(68, 160 - 68).putInt(100, 208 - 100);
        putString(bytes, 160, "yt_outline_audio");
        putString(bytes, 208, "yt_outline_gaming");
        return bytes;
    }

    private static void putString(ByteBuffer bytes, int position, String value) {
        byte[] text = buffer(value);
        bytes.putInt(position, text.length);
        for (int i = 0; i < text.length; i++) bytes.put(position + 4 + i, text[i]);
    }

    @Test public void sharedHeapBufferFiltersOnlyTheSelectedRow() {
        checkSharedDrawer(drawer(false));
    }

    @Test public void sharedDirectBufferFiltersOnlyTheSelectedRow() {
        checkSharedDrawer(drawer(true));
    }

    private static void checkSharedDrawer(ByteBuffer bytes) {
        LegacyLithoFilterPatch.setComponentBuffer(new LithoBridge.FlatElement(bytes, 64));
        assertTrue(LegacyLithoFilterPatch.isFiltered(new StringBuilder(ROW), "", ROW));
        LegacyLithoFilterPatch.setComponentBuffer(new LithoBridge.FlatElement(bytes, 96));
        assertFalse(LegacyLithoFilterPatch.isFiltered(new StringBuilder(ROW), "", ROW));
    }

    @Test public void parentOrNestedContainerCannotRemoveAllRows() {
        LegacyLithoFilterPatch.setComponentBuffer(new LithoBridge.FlatElement(drawer(false), 32));
        String parent = ROW + "ContainerType|";
        assertFalse(LegacyLithoFilterPatch.isFiltered(new StringBuilder(parent), "", parent));
    }

    @Test public void invalidTableDoesNotFallBackToTheSharedAllocation() {
        LegacyLithoFilterPatch.setComponentBuffer(new LithoBridge.FlatElement(drawer(false), -1));
        assertFalse(LegacyLithoFilterPatch.isFiltered(new StringBuilder(ROW), "", ROW));
    }

    @Test public void multipleEntriesInOneBufferNeverIdentifyOneRow() {
        LegacyLithoFilterPatch.setDirectProtoBuffer(buffer("yt_outline_audio\0yt_outline_gaming"));
        assertFalse(LegacyLithoFilterPatch.isFiltered(new StringBuilder(ROW), "", ROW));
    }

    @Test public void drawerTableCannotMasqueradeAsOneRow() {
        LegacyLithoFilterPatch.setComponentBuffer(new LithoBridge.FlatElement(drawer(false), 32));
        assertFalse(LegacyLithoFilterPatch.isFiltered(new StringBuilder(ROW), "", ROW));
    }
}
