package app.morphe.extension.music.patches.account;

import app.morphe.extension.shared.utils.ResourceUtils;
import app.reseam.runtime.Export;

import app.morphe.extension.music.settings.AccountSettings;
import static app.morphe.extension.shared.utils.Utils.isSDKAbove;

import android.view.View;
import android.widget.TextView;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Objects;


@SuppressWarnings("unused")
public class AccountPatch {

    private static String[] accountMenuBlockList;

    static {
        accountMenuBlockList = AccountSettings.hideAccountMenuFilterStrings.getValue().split("\\n");
        // Some settings should not be hidden.
        if (isSDKAbove(24)) {
            accountMenuBlockList = Arrays.stream(accountMenuBlockList)
                    .filter(item -> !Objects.equals(item, ResourceUtils.getString("settings")))
                    .toArray(String[]::new);
        } else {
            List<String> tmp = new ArrayList<>(Arrays.asList(accountMenuBlockList));
            tmp.remove(ResourceUtils.getString("settings")); // "Settings" should appear only once in the account menu
            accountMenuBlockList = tmp.toArray(new String[0]);
        }
    }

    @Export
    public static void hideAccountMenu(CharSequence charSequence, View view) {
        if (!AccountSettings.hideAccountMenu.getValue())
            return;

        if (charSequence == null) {
            if (AccountSettings.hideAccountMenuEmptyComponent.getValue())
                view.setVisibility(View.GONE);

            return;
        }

        for (String filter : accountMenuBlockList) {
            if (!filter.isEmpty() && charSequence.toString().equals(filter))
                view.setVisibility(View.GONE);
        }
    }

    @Export
    public static boolean hideHandle(boolean original) {
        return AccountSettings.hideHandle.getValue() || original;
    }

    @Export(name = "hideHandleView")
    public static void hideHandle(TextView textView, int visibility) {
        final int finalVisibility = AccountSettings.hideHandle.getValue()
                ? View.GONE
                : visibility;
        textView.setVisibility(finalVisibility);
    }

    @Export
    public static int hideTermsContainer() {
        return AccountSettings.hideTermsContainer.getValue() ? View.GONE : View.VISIBLE;
    }
}
