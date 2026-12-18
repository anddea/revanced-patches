package app.morphe.extension.youtube.patches.general;

import android.view.MenuItem;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.ImageView;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;
import app.morphe.extension.youtube.patches.utils.ToolBarPatch;
import java.lang.reflect.Proxy;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import static org.junit.Assert.*;
import android.content.Context;
import android.content.ContextWrapper;
import android.content.res.AssetManager;
import app.reseam.runtime.Reseam;
import app.morphe.extension.youtube.settings.GeneralToolbarSettings;

@RunWith(RobolectricTestRunner.class)
@Config(manifest = Config.NONE, sdk = 28)
public class ToolbarMessagesTest {
    enum Icon { MESSAGE_BUBBLE_OVERLAP, SEARCH, VIDEO_CAMERA }
    private boolean original;
    private boolean hidden;
    private MenuItem item;

    @Before public void setup() {
        // Use the generated settings schema on the test classpath.
        Reseam.init(new ContextWrapper(RuntimeEnvironment.getApplication()) {
            @Override public Context getApplicationContext() { return this; }
            @Override public AssetManager getAssets() { return null; }
        });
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

    @Test public void hidesCustomActionViewWithoutHidingOtherButtons() {
        var context = RuntimeEnvironment.getApplication();
        var toolbar = new FrameLayout(context);
        var button = new FrameLayout(context);
        var icon = new ImageView(context);
        toolbar.addView(button);
        button.addView(icon);

        GeneralToolbarSettings.hideToolbarMessagesButton.setValue(false);
        ToolBarPatch.hookToolBar(Icon.MESSAGE_BUBBLE_OVERLAP, icon);
        assertEquals(View.VISIBLE, button.getVisibility());

        GeneralToolbarSettings.hideToolbarMessagesButton.setValue(true);
        ToolBarPatch.hookToolBar(Icon.SEARCH, icon);
        assertEquals(View.VISIBLE, button.getVisibility());
        ToolBarPatch.hookToolBar(Icon.MESSAGE_BUBBLE_OVERLAP, icon);
        assertEquals(View.GONE, button.getVisibility());
        assertEquals(View.VISIBLE, toolbar.getVisibility());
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
