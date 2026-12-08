/*
 * Copyright 2026 Morphe.
 * https://github.com/MorpheApp/morphe-patches/pull/4840
 *
 * See the included NOTICE file for GPLv3 Section 7 terms that apply to this code.
 */

package app.morphe.extension.youtube.settings.preference;

import app.morphe.extension.youtube.settings.YouTubeSettingsStrings;

import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.text.Html;
import android.widget.EditText;

import androidx.annotation.Nullable;

import java.text.NumberFormat;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;

import app.morphe.extension.shared.ui.CustomDialog;
import app.morphe.extension.shared.ui.BrandUi;
import app.morphe.extension.shared.utils.Logger;
import app.morphe.extension.shared.utils.Utils;
import app.morphe.extension.youtube.patches.dearrow.DeArrowAccountRequest;
import app.morphe.extension.youtube.patches.dearrow.DeArrowAccountRequest.AccountInfo;
import app.reseam.runtime.Export;
import app.reseam.runtime.ui.ListItem;
import app.reseam.runtime.ui.ListScreen;
import app.reseam.runtime.ui.Ui;

/**
 * DeArrow account of the user: the username and number of submissions, loaded from the server.
 */
public final class DeArrowAccountDialog {

    private static final String SB_BROWSER_USER_URL = "https://sb.ltn.fi/userid/";

    private final Context context;
    private final Ui ui;
    private final List<ListItem> items = new ArrayList<>();

    private DeArrowAccountDialog(Context context) {
        this.context = context;
        ui = BrandUi.of(context);
    }

    @Export
    public static void show(Context context) {
        DeArrowAccountDialog account = new DeArrowAccountDialog(context);
        if (!DeArrowAccountRequest.userHasPrivateUserId()) {
            account.showScreen();
            return;
        }
        ListScreen screen = account.ui.listScreen(YouTubeSettingsStrings.INSTANCE.getRevancedSbStats(), null)
                .group(null, List.of(account.ui.listItem(YouTubeSettingsStrings.INSTANCE.getRevancedDearrowVoteLoading())));
        screen.show();
        Utils.runOnBackgroundThread(() -> {
            AccountInfo info = DeArrowAccountRequest.fetchAccountInfo();
            Utils.runOnMainThread(() -> {
                account.addAccountInfo(info);
                screen.clear().group(null, account.items);
            });
        });
    }

    private void showScreen() {
        ui.listScreen(YouTubeSettingsStrings.INSTANCE.getRevancedSbStats(), null).group(null, items).show();
    }

    private void addAccountInfo(@Nullable AccountInfo info) {
        try {
            if (info == null) {
                items.add(ui.listItem(YouTubeSettingsStrings.INSTANCE.getRevancedDearrowAccountConnectionFailure()));
                return;
            }
            if (info.hasUserName() || info.titleSubmissions() > 0 || info.thumbnailSubmissions() > 0) {
                ListItem userName = ui.listItem(Html.fromHtml(YouTubeSettingsStrings.INSTANCE.revancedSbStatsUsername(info.userName()), Html.FROM_HTML_MODE_COMPACT))
                        .supporting(YouTubeSettingsStrings.INSTANCE.getRevancedDearrowAccountUsernameChange());
                userName.onClick(v -> changeUserName(userName, info.userName()));
                items.add(userName);
            }
            addSubmissions(info, info.titleSubmissions(), YouTubeSettingsStrings.INSTANCE::revancedDearrowAccountTitles,
                    YouTubeSettingsStrings.INSTANCE.getRevancedDearrowAccountTitlesSummary(), "titles");
            addSubmissions(info, info.thumbnailSubmissions(), YouTubeSettingsStrings.INSTANCE::revancedDearrowAccountThumbnails,
                    YouTubeSettingsStrings.INSTANCE.getRevancedDearrowAccountThumbnailsSummary(), "thumbnails");
        } catch (Exception ex) {
            Logger.printException(() -> "showAccountInfo failure", ex);
        }
    }

    private void changeUserName(ListItem row, String userName) {
        EditText editText = new EditText(context);
        editText.setText(userName);
        editText.setSelection(userName.length());
        CustomDialog.create(context, YouTubeSettingsStrings.INSTANCE.getRevancedDearrowAccountUsernameChange(), null, editText, null, () -> {
            String newUserName = editText.getText().toString();
            Utils.runOnBackgroundThread(() -> {
                String errorMessage = DeArrowAccountRequest.setUsername(newUserName);
                Utils.runOnMainThread(() -> {
                    if (errorMessage == null) {
                        row.title(Html.fromHtml(YouTubeSettingsStrings.INSTANCE.revancedSbStatsUsername(newUserName), Html.FROM_HTML_MODE_COMPACT));
                        Utils.showToastLong(YouTubeSettingsStrings.INSTANCE.getRevancedSbStatsUsernameChanged());
                    } else {
                        showErrorDialog(errorMessage);
                    }
                });
            });
        }, () -> { }, null, null, true).first.show();
    }

    /**
     * @param view The tab of the sb.ltn.fi user page that lists the submissions.
     */
    private void addSubmissions(AccountInfo info, int count, Function<String, String> title, String summary,
                                String view) {
        String formatted = NumberFormat.getNumberInstance().format(count);
        ListItem row = ui.listItem(Html.fromHtml(title.apply(formatted), Html.FROM_HTML_MODE_COMPACT));
        if (count > 0) {
            row.supporting(summary).onClick(v -> context.startActivity(new Intent(Intent.ACTION_VIEW,
                    Uri.parse(SB_BROWSER_USER_URL + info.publicUserId() + "?view=" + view))));
        }
        items.add(row);
    }

    private void showErrorDialog(String message) {
        CustomDialog.create(
                context,
                null,
                message,
                null,
                null,
                () -> {},
                null,
                null,
                null,
                true
        ).first.show();
    }
}
