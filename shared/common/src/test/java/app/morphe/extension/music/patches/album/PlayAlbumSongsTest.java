package app.morphe.extension.music.patches.album;

import android.content.Context;
import android.content.ContextWrapper;
import android.content.res.AssetManager;
import android.database.sqlite.SQLiteDatabase;
import app.morphe.extension.music.settings.MiscellaneousSettings;
import app.morphe.extension.shared.utils.Utils;
import app.reseam.runtime.Reseam;
import org.junit.Before;
import org.junit.After;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.*;
import static org.junit.Assert.*;

@RunWith(RobolectricTestRunner.class)
@Config(manifest = Config.NONE, sdk = 28)
public class PlayAlbumSongsTest {
    private static final int[] PANEL = {7,125354411,7,91700600,1,58174010,4,278751218,1,50631000};
    private static final int WATCH = 48687757;
    private static final String VIDEO = "gOMhN-hfMtY";
    private static final String SONG = "v10IaEA5NeA";
    private Context context;
    private byte[] response;
    private byte[] videoRenderer;

    @Before public void setUp() throws Exception {
        // Schema comes from generateTestSettings; Android APIs and SQLite are provided by Robolectric.
        context = new ContextWrapper(RuntimeEnvironment.getApplication()) {
            @Override public Context getApplicationContext() { return this; }
            @Override public AssetManager getAssets() { return null; }
        };
        Reseam.init(context);
        Field ctx = Utils.class.getDeclaredField("context"); ctx.setAccessible(true); ctx.set(null, context);
        for (String name : List.of("trackSongs", "firstPageEntries", "savedQueues")) {
            Field f = PlayAlbumSongsPatch.class.getDeclaredField(name); f.setAccessible(true);
            Object value = f.get(null);
            if (value instanceof Map<?,?> map) map.clear(); else ((Set<?>) value).clear();
        }
        Method parse = AlbumRequests.class.getDeclaredMethod("parseResponse", byte[].class);parse.setAccessible(true);
        assertEquals(5, parse.invoke(null, (Object) fixture("stan-song-entries.pb")));
        response = fixture("stan-album-next.pb");
        videoRenderer = renderer(panel(response), VIDEO);
        assertNotNull(videoRenderer);
        PlayAlbumSongsPatch.rememberAlbumQueue(response, true);
    }

    @After public void cleanup() { context.deleteDatabase("offline.albumtest.db"); }

    @Test public void queueUsesSongMetadataAndPreservesTheAlbumEntryAndPosition() throws Exception {
        byte[] navigation = AlbumProto.bytesField(videoRenderer, 7);
        byte[] selected = AlbumProto.rewritePath(response, new int[]{9}, ignored -> navigation);
        byte[] changed = (byte[]) invoke("rewriteResponse", selected);
        assertNotNull(changed);
        byte[] songRenderer = renderer(panel(changed), SONG);
        assertNotNull(songRenderer);
        assertNull(renderer(panel(changed), VIDEO));
        byte[] before = endpoint(videoRenderer);
        byte[] after = endpoint(songRenderer);
        assertEquals(AlbumProto.stringField(before, 2), AlbumProto.stringField(after, 2));
        assertEquals(AlbumProto.varintField(before, 3), AlbumProto.varintField(after, 3));
        assertEquals(AlbumProto.stringField(videoRenderer, 26), AlbumProto.stringField(songRenderer, 26));
        assertEquals(1, AlbumProto.varintField(songRenderer, 6));
        byte[] expected = AlbumRequests.getSongs(List.of(SONG), 0).get(SONG);
        assertArrayEquals(AlbumProto.bytesField(expected, 1), AlbumProto.bytesField(songRenderer, 1));
        assertEquals(SONG, AlbumProto.stringField(AlbumProto.bytesField(AlbumProto.bytesField(changed, 9), WATCH), 1));
        assertEquals(entryCount(panel(response)), entryCount(panel(changed)));
    }

    @Test public void tappedAlbumTrackUsesTheExplicitSongWithoutReopeningAWatchPage() throws Exception {
        byte[] before = endpoint(videoRenderer);
        byte[] after = (byte[]) invoke("rewriteKnownTrack", before);
        assertNotNull(after);
        assertEquals(SONG, AlbumProto.stringField(after, 1));
        assertEquals(AlbumProto.stringField(before, 2), AlbumProto.stringField(after, 2));
        assertEquals(AlbumProto.varintField(before, 3), AlbumProto.varintField(after, 3));
        assertEquals(1, AlbumProto.varintField(AlbumProto.bytesField(
                AlbumProto.bytesField(after,136656028),136657325),2));
        assertNull(PlayAlbumSongsPatch.songVideoIdOfParams(AlbumProto.stringField(after,5)));
    }

    @Test public void completedNativeVideoDownloadKeepsItsOfflinePlayback() throws Exception {
        try (SQLiteDatabase db = context.openOrCreateDatabase("offline.albumtest.db", 0, null)) {
            db.execSQL("CREATE TABLE streams(video_id TEXT, itag INTEGER, bytes_total INTEGER, bytes_transferred INTEGER, encryption_key_type INTEGER)");
            db.execSQL("INSERT INTO streams VALUES(?, 140, 1000, 1000, 0)", new Object[]{VIDEO});
        }
        assertNull(invoke("rewriteKnownTrack", endpoint(videoRenderer)));
        byte[] changed = (byte[]) invoke("rewriteResponse", response);
        assertNotNull(renderer(panel(changed == null ? response : changed), VIDEO));
    }

    @Test public void disabledOptionLeavesCommandsAndResponsesUntouched() {
        MiscellaneousSettings.playAlbumSongs.setValue(false);
        Object original = new Object();
        assertSame(original, PlayAlbumSongsPatch.overrideCommand(original));
        assertSame(original, PlayAlbumSongsPatch.rewriteWatchNextResponse(original));
    }

    private static Object invoke(String name, byte[] bytes) throws Exception {
        Method method = PlayAlbumSongsPatch.class.getDeclaredMethod(name, byte[].class);method.setAccessible(true);
        return method.invoke(null, (Object) bytes);
    }
    private static byte[] fixture(String name) throws Exception {
        try (var in = PlayAlbumSongsTest.class.getResourceAsStream("/albumqueue/"+name+".b64")) { return Base64.getMimeDecoder().decode(Objects.requireNonNull(in).readAllBytes()); }
    }
    private static byte[] panel(byte[] bytes) {
        for (int field : PANEL) bytes = AlbumProto.bytesField(bytes, field);
        return bytes;
    }
    private static int entryCount(byte[] panel) {
        return (int) AlbumProto.parse(panel).stream().filter(f -> f.number == 2).count();
    }
    private static byte[] endpoint(byte[] renderer) { return AlbumProto.bytesField(AlbumProto.bytesField(renderer, 7), WATCH); }
    private static byte[] renderer(byte[] panel, String id) {
        for (AlbumProto.Field f : AlbumProto.parse(panel)) if (f.number == 2) {
            byte[] renderer = AlbumProto.bytesField(AlbumProto.value(panel,f), 51779701);
            if (id.equals(AlbumProto.stringField(renderer,10))) return renderer;
        }
        return null;
    }
}
