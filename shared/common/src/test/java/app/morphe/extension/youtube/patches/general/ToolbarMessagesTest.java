package app.morphe.extension.youtube.patches.general;

import android.view.MenuItem;
import app.morphe.extension.youtube.patches.utils.ToolBarPatch;
import java.lang.reflect.Proxy;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import static org.junit.Assert.*;
import app.morphe.extension.music.patches.lyrics.LyricsTestEnv;
import app.morphe.extension.youtube.settings.GeneralToolbarSettings;

public class ToolbarMessagesTest {
    enum Icon { MESSAGE_BUBBLE_OVERLAP, SEARCH, VIDEO_CAMERA }
    private boolean original;
    private boolean hidden;
    private MenuItem item;

    @Before public void setup() {
        LyricsTestEnv.bootstrap();
        original = GeneralToolbarSettings.hideToolbarMessagesButton.getValue();
        item = (MenuItem) Proxy.newProxyInstance(MenuItem.class.getClassLoader(),
                new Class<?>[]{MenuItem.class}, (proxy, method, args) -> {
                    if (method.getName().equals("setVisible")) {
                        hidden = !(boolean) args[0];
                        return proxy;
                    }
                    throw new AssertionError("Unexpected MenuItem call: " + method.getName());
                });
    }

    @After public void restore() {
        GeneralToolbarSettings.hideToolbarMessagesButton.setValue(original);
    }

    @Test public void hidesOnlyMessagesWhenEnabled() {
        GeneralToolbarSettings.hideToolbarMessagesButton.setValue(false);
        ToolBarPatch.hideToolbarMessagesButton(Icon.MESSAGE_BUBBLE_OVERLAP, item);
        assertFalse(hidden);
        GeneralToolbarSettings.hideToolbarMessagesButton.setValue(true);
        ToolBarPatch.hideToolbarMessagesButton(Icon.SEARCH, item);
        ToolBarPatch.hideToolbarMessagesButton(Icon.VIDEO_CAMERA, item);
        ToolBarPatch.hideToolbarMessagesButton(null, item);
        ToolBarPatch.hideToolbarMessagesButton(Icon.MESSAGE_BUBBLE_OVERLAP, null);
        assertFalse(hidden);
        ToolBarPatch.hideToolbarMessagesButton(Icon.MESSAGE_BUBBLE_OVERLAP, item);
        assertTrue(hidden);
    }
}
