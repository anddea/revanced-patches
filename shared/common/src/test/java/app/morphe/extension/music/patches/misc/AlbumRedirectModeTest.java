package app.morphe.extension.music.patches.misc;

import android.view.View;
import app.morphe.extension.music.patches.lyrics.LyricsTestEnv;
import app.morphe.extension.music.patches.misc.requests.PlaylistRequest;
import app.morphe.extension.music.settings.MiscellaneousSettings;
import app.morphe.extension.music.shared.VideoInformation;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import java.lang.reflect.Field;
import java.util.concurrent.atomic.AtomicInteger;
import static org.junit.Assert.*;

public class AlbumRedirectModeTest {
    private boolean enabled;
    private String mode;
    private String video;
    private String albumVideo;
    private static final String VIDEO = "gOMhN-hfMtY";

    @Before public void setUp() throws Exception {
        LyricsTestEnv.bootstrap();
        enabled = MiscellaneousSettings.disableMusicVideoInAlbum.getValue();
        mode = MiscellaneousSettings.disableMusicVideoInAlbumRedirectType.getValue();
        video = VideoInformation.getVideoId();
        albumVideo = (String) field(AlbumMusicVideoPatch.class, "currentVideoId").get(null);
        MiscellaneousSettings.disableMusicVideoInAlbum.setValue(true);
        MiscellaneousSettings.disableMusicVideoInAlbumRedirectType.setValue("ON_CLICK");
        field(VideoInformation.class, "videoId").set(null, "");
        AlbumMusicVideoPatch.newVideoLoaded(VIDEO);
        AlbumMusicVideoPatch.onSongResolved(VIDEO, new PlaylistRequest.Song("v10IaEA5NeA", "Stan", "Eminem", 405));
        field(VideoInformation.class, "videoId").set(null, VIDEO);
    }

    @After public void tearDown() throws Exception {
        MiscellaneousSettings.disableMusicVideoInAlbum.setValue(enabled);
        MiscellaneousSettings.disableMusicVideoInAlbumRedirectType.setValue(mode);
        field(VideoInformation.class, "videoId").set(null, video);
        field(AlbumMusicVideoPatch.class, "currentVideoId").set(null, albumVideo);
    }

    @Test public void sharedListenerStillRunsForPlayerButToggleInterceptsTap() {
        AtomicInteger calls = new AtomicInteger();
        View.OnClickListener shared = v -> calls.incrementAndGet();
        TestView toggle = new TestView();
        TestView player = new TestView();
        player.setOnClickListener(shared);
        AlbumMusicVideoPatch.installAudioVideoSwitchListeners(toggle, shared);
        player.click.onClick(player);
        assertEquals(1, calls.get());
        toggle.click.onClick(toggle);
        assertEquals(1, calls.get());

        MiscellaneousSettings.disableMusicVideoInAlbum.setValue(false);
        toggle.click.onClick(toggle);
        assertEquals(2, calls.get());
    }

    @Test public void switchingToTapCancelsPreviouslyScheduledAutomaticRedirect() {
        MiscellaneousSettings.disableMusicVideoInAlbumRedirectType.setValue("REDIRECT");
        assertTrue(AlbumMusicVideoPatch.shouldRedirect(VIDEO, AlbumMusicVideoPatch.RedirectType.REDIRECT));
        MiscellaneousSettings.disableMusicVideoInAlbumRedirectType.setValue("ON_CLICK");
        assertFalse(AlbumMusicVideoPatch.shouldRedirect(VIDEO, AlbumMusicVideoPatch.RedirectType.REDIRECT));
        assertTrue(AlbumMusicVideoPatch.shouldRedirect(VIDEO, AlbumMusicVideoPatch.RedirectType.ON_CLICK));
        assertFalse(AlbumMusicVideoPatch.shouldRedirect(VIDEO, AlbumMusicVideoPatch.RedirectType.ON_LONG_CLICK));
    }

    @Test public void longPressAndTrackChangesDoNotLeakAcrossModes() throws Exception {
        TestView toggle = new TestView();
        AlbumMusicVideoPatch.installAudioVideoSwitchListeners(toggle, v -> {});
        assertFalse(toggle.longClick.onLongClick(toggle));
        MiscellaneousSettings.disableMusicVideoInAlbumRedirectType.setValue("ON_LONG_CLICK");
        assertTrue(toggle.longClick.onLongClick(toggle));
        assertFalse(AlbumMusicVideoPatch.shouldRedirect(VIDEO, AlbumMusicVideoPatch.RedirectType.ON_CLICK));
        field(VideoInformation.class, "videoId").set(null, "otherVideo0");
        assertFalse(AlbumMusicVideoPatch.shouldRedirect(VIDEO, AlbumMusicVideoPatch.RedirectType.ON_LONG_CLICK));
    }

    private static Field field(Class<?> type, String name) throws Exception {
        Field f = type.getDeclaredField(name); f.setAccessible(true); return f;
    }
    private static class TestView extends View {
        OnClickListener click;
        OnLongClickListener longClick;
        TestView() { super(null); }
        @Override public void setOnClickListener(OnClickListener listener) { click = listener; }
        @Override public void setOnLongClickListener(OnLongClickListener listener) { longClick = listener; }
    }
}
