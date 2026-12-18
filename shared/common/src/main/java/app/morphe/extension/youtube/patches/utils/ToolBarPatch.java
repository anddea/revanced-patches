package app.morphe.extension.youtube.patches.utils;

import android.view.MenuItem;
import android.view.View;
import android.widget.ImageView;

import app.morphe.extension.shared.utils.Logger;
import app.morphe.extension.shared.utils.Utils;
import app.morphe.extension.youtube.settings.GeneralToolbarSettings;
import app.reseam.runtime.Export;

@SuppressWarnings("unused")
public class ToolBarPatch {

    private static boolean shouldHideMessages(Enum<?> icon) {
        return icon != null && "MESSAGE_BUBBLE_OVERLAP".equals(icon.name())
                && GeneralToolbarSettings.hideToolbarMessagesButton.getValue();
    }

    @Export
    public static void hideToolbarMessagesButton(Enum<?> icon, MenuItem item) {
        if (item != null && shouldHideMessages(icon)) {
            item.setVisible(false);
        }
    }

    @Export(name = "hookToolBarButton")
    public static void hookToolBar(Enum<?> buttonEnum, ImageView imageView) {
        final String enumString = buttonEnum.name();
        if (enumString.isEmpty() ||
                imageView == null ||
                !(imageView.getParent() instanceof View view)) {
            return;
        }

        Logger.printDebug(() -> "enumString: " + enumString);

        Utils.hideViewUnderCondition(shouldHideMessages(buttonEnum), view);

        hookToolBar(enumString, view);
        hookToolBarWithImageView(enumString, view, imageView);
    }

    @Export
    private static void hookToolBar(String enumString, View parentView) {
    }

    @Export
    private static void hookToolBarWithImageView(
            String enumString, View parentView, ImageView imageView) {
    }
}
