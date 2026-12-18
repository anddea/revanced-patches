package app.morphe.extension.youtube.settings.preference;

import app.morphe.extension.youtube.settings.YouTubeSettingsStrings;

import android.app.Activity;
import android.app.Dialog;
import android.content.Intent;
import android.net.Uri;
import android.util.Pair;
import android.widget.LinearLayout;

import app.morphe.extension.shared.ui.CustomDialog;
import app.morphe.extension.youtube.settings.AlternativeThumbnailsSettings;
import app.morphe.extension.youtube.settings.SbSettings;
import app.reseam.runtime.Export;
import app.reseam.runtime.ToggleValue;

/**
 * The guidelines shown the first time the user turns on submitting to SponsorBlock or DeArrow.
 */
public final class GuidelinesPopup {

    @Export
    public static void sponsorBlock(Activity activity) {
        show(activity, SbSettings.sbCreateNewSegment, SbSettings.sbSeenGuidelines,
                YouTubeSettingsStrings.INSTANCE.getRevancedSbGuidelinesPopupContent(),
                YouTubeSettingsStrings.INSTANCE.getRevancedSbGuidelinesPopupOpen(),
                YouTubeSettingsStrings.INSTANCE.getRevancedSbGuidelinesPopupAlreadyRead(),
                "https://wiki.sponsor.ajay.app/w/Guidelines");
    }

    @Export
    public static void deArrow(Activity activity) {
        show(activity, AlternativeThumbnailsSettings.dearrowVoteButton, AlternativeThumbnailsSettings.dearrowSeenGuidelines,
                "revanced_dearrow_guidelines_popup_content",
                "revanced_dearrow_guidelines_popup_open",
                "revanced_dearrow_guidelines_popup_already_read",
                "https://wiki.sponsor.ajay.app/w/DeArrow/Guidelines");
    }

    private static void show(Activity activity, ToggleValue setting, ToggleValue seen, String content, String open,
                             String alreadyRead, String url) {
        if (!setting.getValue() || seen.getValue()) return;
        Pair<Dialog, LinearLayout> dialogPair = CustomDialog.create(
                activity,
                YouTubeSettingsStrings.INSTANCE.getRevancedSbGuidelinesPopupTitle(),
                content,
                null,
                open,
                () -> activity.startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(url))),
                null,
                alreadyRead,
                () -> {},
                true
        );
        dialogPair.first.setCancelable(false);
        dialogPair.first.setOnDismissListener(d -> seen.setValue(true));
        dialogPair.first.show();
    }
}
