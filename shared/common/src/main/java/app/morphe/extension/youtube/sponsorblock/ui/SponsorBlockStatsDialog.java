package app.morphe.extension.youtube.sponsorblock.ui;

import app.morphe.extension.youtube.settings.YouTubeSettingsStrings;
import static android.text.Html.FROM_HTML_MODE_COMPACT;
import static android.text.Html.fromHtml;

import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.widget.EditText;

import androidx.annotation.Nullable;

import java.util.ArrayList;
import java.util.List;

import app.morphe.extension.shared.settings.SettingValues;
import app.morphe.extension.shared.ui.CustomDialog;
import app.morphe.extension.shared.ui.BrandUi;
import app.morphe.extension.shared.utils.Logger;
import app.morphe.extension.shared.utils.Utils;
import app.morphe.extension.youtube.settings.SbSettings;
import app.morphe.extension.youtube.sponsorblock.SponsorBlockSettings;
import app.morphe.extension.youtube.sponsorblock.SponsorBlockUtils;
import app.morphe.extension.youtube.sponsorblock.objects.UserStats;
import app.morphe.extension.youtube.sponsorblock.requests.SBRequester;
import app.reseam.runtime.Export;
import app.reseam.runtime.ui.ListItem;
import app.reseam.runtime.ui.ListScreen;
import app.reseam.runtime.ui.Ui;

/**
 * User skip stats.
 */
public final class SponsorBlockStatsDialog {

    private final Context context;
    private final Ui ui;
    private final List<ListItem> items = new ArrayList<>();

    private SponsorBlockStatsDialog(Context context) {
        this.context = context;
        ui = BrandUi.of(context);
    }

    @Export
    public static void show(Context context) {
        SponsorBlockStatsDialog stats = new SponsorBlockStatsDialog(context);
        if (!SponsorBlockSettings.userHasSBPrivateId()) {
            stats.addLocalUserStats();
            stats.showScreen();
            return;
        }
        if (!SbSettings.sbEnabled.getValue()) {
            stats.items.add(stats.ui.listItem(YouTubeSettingsStrings.INSTANCE.getRevancedSbStatsSbDisabled()));
            stats.showScreen();
            return;
        }
        ListScreen screen = stats.ui.listScreen(YouTubeSettingsStrings.INSTANCE.getRevancedSbStats(), null)
                .group(null, List.of(stats.ui.listItem(YouTubeSettingsStrings.INSTANCE.getRevancedGeminiLoadingDefault())));
        screen.show();
        Utils.runOnBackgroundThread(() -> {
            UserStats userStats = SBRequester.retrieveUserStats();
            Utils.runOnMainThread(() -> { // get back on main thread to modify UI elements
                stats.addUserStats(userStats);
                stats.addLocalUserStats();
                screen.clear().group(null, stats.items);
            });
        });
    }

    private void showScreen() {
        ui.listScreen(YouTubeSettingsStrings.INSTANCE.getRevancedSbStats(), null).group(null, items).show();
    }

    private void addUserStats(@Nullable UserStats stats) {
        try {
            if (stats == null) {
                items.add(ui.listItem(YouTubeSettingsStrings.INSTANCE.getRevancedSbStatsConnectionFailure()));
                return;
            }

            if (stats.totalSegmentCountIncludingIgnored > 0) {
                ListItem userName = ui.listItem(fromHtml(YouTubeSettingsStrings.INSTANCE.revancedSbStatsUsername(stats.userName), FROM_HTML_MODE_COMPACT))
                        .supporting(YouTubeSettingsStrings.INSTANCE.getRevancedSbStatsUsernameChange());
                userName.onClick(v -> changeUserName(userName, stats.userName));
                items.add(userName);
            }

            String submissions = SponsorBlockUtils.getNumberOfSkipsString(stats.segmentCount);
            ListItem submissionsItem = ui.listItem(fromHtml(YouTubeSettingsStrings.INSTANCE.revancedSbStatsSubmissions(submissions), FROM_HTML_MODE_COMPACT))
                    .supporting(YouTubeSettingsStrings.INSTANCE.getRevancedSbStatsSubmissionsSum());
            if (stats.totalSegmentCountIncludingIgnored > 0) {
                submissionsItem.onClick(v -> open("https://sb.ltn.fi/userid/" + stats.publicUserId));
            }
            items.add(submissionsItem);

            if (stats.reputation != 0) {
                items.add(ui.listItem(fromHtml(YouTubeSettingsStrings.INSTANCE.revancedSbStatsReputation(stats.reputation), FROM_HTML_MODE_COMPACT)));
            }

            String statsSaved;
            String statsSavedSum;
            if (stats.totalSegmentCountIncludingIgnored == 0) {
                statsSaved = YouTubeSettingsStrings.INSTANCE.getRevancedSbStatsSavedZero();
                statsSavedSum = YouTubeSettingsStrings.INSTANCE.getRevancedSbStatsSavedSumZero();
            } else {
                statsSaved = YouTubeSettingsStrings.INSTANCE.revancedSbStatsSaved(SponsorBlockUtils.getNumberOfSkipsString(stats.viewCount));
                statsSavedSum = YouTubeSettingsStrings.INSTANCE.revancedSbStatsSavedSum(SponsorBlockUtils.getTimeSavedString((long) (60 * stats.minutesSaved)));
            }
            items.add(ui.listItem(fromHtml(statsSaved, FROM_HTML_MODE_COMPACT))
                    .supporting(fromHtml(statsSavedSum, FROM_HTML_MODE_COMPACT))
                    .onClick(v -> open("https://sponsor.ajay.app/stats/")));
        } catch (Exception ex) {
            Logger.printException(() -> "addUserStats failure", ex);
        }
    }

    private void changeUserName(ListItem row, String userName) {
        EditText editText = new EditText(context);
        editText.setText(userName);
        editText.setSelection(userName.length());
        CustomDialog.create(context, YouTubeSettingsStrings.INSTANCE.getRevancedSbStatsUsernameChange(), null, editText, null, () -> {
            String newUserName = editText.getText().toString();
            Utils.runOnBackgroundThread(() -> {
                String errorMessage = SBRequester.setUsername(newUserName);
                Utils.runOnMainThread(() -> {
                    if (errorMessage == null) {
                        row.title(fromHtml(YouTubeSettingsStrings.INSTANCE.revancedSbStatsUsername(newUserName), FROM_HTML_MODE_COMPACT));
                        Utils.showToastLong(YouTubeSettingsStrings.INSTANCE.getRevancedSbStatsUsernameChanged());
                    } else {
                        SponsorBlockUtils.showErrorDialog(errorMessage);
                    }
                });
            });
        }, () -> { }, null, null, true).first.show();
    }

    private void addLocalUserStats() {
        ListItem row = ui.listItem(null);
        updateLocalUserStats(row);
        row.onClick(v -> CustomDialog.create(
                context,
                YouTubeSettingsStrings.INSTANCE.getRevancedSbStatsSelfSavedResetTitle(), // Title.
                null, // No message.
                null, // No EditText.
                null, // OK button text.
                () -> {
                    SbSettings.sbLocalTimeSavedNumberSegments.reset();
                    SbSettings.sbLocalTimeSavedMilliseconds.reset();
                    updateLocalUserStats(row);
                },
                () -> {
                }, // Cancel button action (dismiss only).
                null, // No neutral button.
                null, // No neutral button action.
                true  // Dismiss dialog when onNeutralClick.
        ).first.show());
        items.add(row);
    }

    private static void updateLocalUserStats(ListItem row) {
        String formatted = SponsorBlockUtils.getNumberOfSkipsString(
                SettingValues.intValue(SbSettings.sbLocalTimeSavedNumberSegments));
        row.title(fromHtml(YouTubeSettingsStrings.INSTANCE.revancedSbStatsSelfSaved(formatted), FROM_HTML_MODE_COMPACT));
        String formattedSaved = SponsorBlockUtils.getTimeSavedString(
                SettingValues.longValue(SbSettings.sbLocalTimeSavedMilliseconds) / 1000);
        row.supporting(fromHtml(YouTubeSettingsStrings.INSTANCE.revancedSbStatsSelfSavedSum(formattedSaved), FROM_HTML_MODE_COMPACT));
    }

    private void open(String url) {
        context.startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(url)));
    }
}
