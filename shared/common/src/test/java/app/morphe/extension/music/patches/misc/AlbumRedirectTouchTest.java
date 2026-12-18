package app.morphe.extension.music.patches.misc;

import android.app.Activity;
import app.morphe.extension.music.patches.misc.requests.PlaylistRequest;
import app.morphe.extension.music.settings.MiscellaneousSettings;
import app.morphe.extension.music.shared.VideoInformation;
import app.morphe.extension.shared.utils.Utils;
import app.reseam.runtime.Reseam;
import org.robolectric.RuntimeEnvironment;
import android.os.Looper;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewConfiguration;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.Shadows;
import org.robolectric.annotation.Config;

import java.time.Duration;

import static org.junit.Assert.*;

@RunWith(RobolectricTestRunner.class)
@Config(manifest = Config.NONE, sdk = 28)
public class AlbumRedirectTouchTest {
    private int taps, holds;

    @Test public void oneTapLaunchesResolvedSongWithoutWaitingForPlaybackToAdvance() throws Exception {
        var app = RuntimeEnvironment.getApplication();
        // Package the generated schema as an Android asset for the real AssetManager.
        var assets = java.nio.file.Files.createTempFile("shorts-test-assets", ".apk");
        try (var zip = new java.util.zip.ZipOutputStream(java.nio.file.Files.newOutputStream(assets));
             var schema = getClass().getClassLoader().getResourceAsStream("reseam/rvx-patches/settings.json")) {
            assertNotNull("Generated settings schema must be on the test classpath", schema);
            zip.putNextEntry(new java.util.zip.ZipEntry("assets/reseam/rvx-patches/settings.json"));
            schema.transferTo(zip);
            zip.closeEntry();
        }
        android.content.res.AssetManager.class.getMethod("addAssetPath", String.class)
                .invoke(app.getAssets(), assets.toString());
        Reseam.init(app);
        var context = Utils.class.getDeclaredField("context");
        context.setAccessible(true);
        context.set(null, RuntimeEnvironment.getApplication());
        Shadows.shadowOf(Looper.getMainLooper()).idle();
        java.nio.file.Files.deleteIfExists(assets);
        MiscellaneousSettings.disableMusicVideoInAlbum.setValue(true);
        MiscellaneousSettings.disableMusicVideoInAlbumRedirectType.setValue("ON_CLICK");
        String video = "gOMhN-hfMtY";
        VideoInformation.setVideoId(video);
        AlbumMusicVideoPatch.newVideoLoaded(video);
        AlbumMusicVideoPatch.onSongResolved(video, new PlaylistRequest.Song("v10IaEA5NeA", "Stan", "Eminem", 405));
        View toggle = new View(app);
        AlbumMusicVideoPatch.installAudioVideoSwitchListeners(toggle, v -> taps++);
        toggle.performClick();
        Shadows.shadowOf(Looper.getMainLooper()).idle();
        assertEquals(0, taps);
        assertEquals("vnd.youtube.music://v10IaEA5NeA", Shadows.shadowOf(app).getNextStartedActivity().getDataString());
        assertTrue(AlbumMusicVideoPatch.shouldRedirect(video, AlbumMusicVideoPatch.RedirectType.ON_CLICK));
    }

    @Test public void customSwitchOnlyConsumesSuccessfulHolds() {
        try (var controller = Robolectric.buildActivity(Activity.class).setup()) {
            Activity activity = controller.get();
            View toggle = new View(activity) {
                @Override public boolean onTouchEvent(MotionEvent event) {
                    // Like the 9.45 switch, skip View's built-in long press detection.
                    if (event.getActionMasked() == MotionEvent.ACTION_UP) performClick();
                    return true;
                }
            };
            activity.setContentView(toggle);
            toggle.setOnClickListener(v -> taps++);
            toggle.setOnLongClickListener(v -> { holds++; return true; });
            toggle.setOnTouchListener(new AlbumMusicVideoPatch.SwitchTouchListener(toggle, () -> true));

            touch(toggle, MotionEvent.ACTION_DOWN);
            touch(toggle, MotionEvent.ACTION_UP);
            waitForHold();
            assertEquals(1, taps);
            assertEquals(0, holds);

            touch(toggle, MotionEvent.ACTION_DOWN);
            waitForHold();
            touch(toggle, MotionEvent.ACTION_UP);
            assertEquals(1, holds);
            assertEquals(1, taps);

            touch(toggle, MotionEvent.ACTION_DOWN);
            touch(toggle, MotionEvent.ACTION_MOVE);
            waitForHold();
            touch(toggle, MotionEvent.ACTION_CANCEL);
            touch(toggle, MotionEvent.ACTION_DOWN);
            touch(toggle, MotionEvent.ACTION_CANCEL);
            waitForHold();
            assertEquals(1, holds);
        }
    }

    private static void waitForHold() {
        Shadows.shadowOf(Looper.getMainLooper()).idleFor(Duration.ofMillis(ViewConfiguration.getLongPressTimeout()));
    }

    private static void touch(View view, int action) {
        MotionEvent event = MotionEvent.obtain(0, 0, action, action == MotionEvent.ACTION_MOVE ? 500 : 0, 0, 0);
        view.dispatchTouchEvent(event);
        event.recycle();
    }
}
