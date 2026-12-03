package app.morphe.extension.youtube.patches.shorts;

import static org.junit.Assert.*;

import org.junit.BeforeClass;
import org.junit.Test;

import app.morphe.extension.music.patches.lyrics.LyricsTestEnv;

public class CustomActionsRegressionTest {
    @BeforeClass public static void bootstrap() {
        LyricsTestEnv.bootstrap();
    }

    @Test public void missingIconsDoNotCrashActionInitialization() {
        // The fake app has no drawable resources, as can happen for optional icons
        // on older targets. Initializing even disabled enum entries used to throw.
        for (var action : CustomActionsPatch.CustomAction.values()) {
            assertFalse(action.isAvailable());
        }
    }

    @Test public void missingTemplateDoesNotReachNativeMenuBuilder() throws Exception {
        var method = CustomActionsPatch.class.getDeclaredMethod("addFlyoutMenu",
                Object.class, Object.class, CustomActionsPatch.CustomAction.class);
        method.setAccessible(true);
        // No setFlyoutMenuObject call: all native items were element transformers.
        // Reaching CustomActionsActions would fail here because it is APK-native.
        method.invoke(null, new Object(), new Object(), CustomActionsPatch.CustomAction.COPY_URL);
    }
}
