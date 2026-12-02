/*
 * Copyright (C) 2022-2026 anddea
 *
 * This file is part of the revanced-patches project:
 * https://github.com/anddea/revanced-patches
 *
 * Original author(s):
 * - anddea (https://github.com/anddea)
 * - inotia00 (https://github.com/inotia00)
 * - COOLak (https://github.com/COOLak)
 *
 * Licensed under the GNU General Public License v3.0.
 *
 * ------------------------------------------------------------------------
 * GPLv3 Section 7 – Additional Terms & Attribution Requirements
 * ------------------------------------------------------------------------
 *
 * This file contains substantial original work by the author(s) listed above.
 *
 * In accordance with Section 7 of the GNU General Public License v3.0,
 * the following additional terms apply to this file:
 *
 * 1. Source Credit Preservation (Section 7(b)): This specific copyright notice
 *    and the list of original authors above must be preserved in any copy
 *    or derivative work. You may add your own copyright notice below it,
 *    but you may not remove the original one.
 *
 * 2. Origin & Modification Marking (Section 7(c)): Modified versions must be
 *    clearly marked as such (e.g., by adding a "Modified by" line or a new
 *    copyright notice) and must not be misrepresented as the original work.
 *
 * 3. Version Control Attribution (Section 7(b)): Any ports or substantial
 *    modifications must retain historical authorship credit in version control
 *    systems (e.g., Git), listing original author(s) appropriately and
 *    modifiers as committers or co-authors.
 *
 * 4. User Interface Attribution (Section 7(b)): Any works containing or
 *    derived from this material must maintain a visible credit or
 *    acknowledgment to the original author(s) within the application's
 *    user interface (e.g., in an "About" or "Credits" section).
 */

/*
 * Copyright 2026 Morphe.
 * https://github.com/MorpheApp/morphe-patches
 *
 * Original hard forked code:
 * https://github.com/ReVanced/revanced-patches/commit/724e6d61b2ecd868c1a9a37d465a688e83a74799
 *
 * See the included NOTICE file for GPLv3 Section 7 terms that apply to Morphe contributions.
 */

package app.morphe.extension.shared.ui;

import app.morphe.extension.shared.settings.SharedSettingsStrings;

import android.app.AlertDialog;
import android.app.Dialog;
import android.content.Context;
import android.util.Pair;
import android.widget.LinearLayout;

import androidx.annotation.NonNull;

import app.morphe.extension.shared.utils.BaseThemeUtils;
import app.morphe.extension.shared.utils.Logger;
import app.morphe.extension.shared.utils.Utils;

/**
 * Asks to restart the app, and restarts it when the dialog closes.
 */
public final class RestartDialog {

    private static boolean showingRestartDialog;

    public static Dialog show(@NonNull Context context, String message, long delay, boolean cancelable) {
        Utils.verifyOnMainThread();
        if (showingRestartDialog) {
            Logger.printDebug(() -> "Ignoring show restart dialog as restart dialog is already shown");
            return null;
        }

        showingRestartDialog = true;

        if (BaseThemeUtils.isSupportModernDialog) {
            Pair<Dialog, LinearLayout> dialogPair = CustomDialog.create(
                    context,
                    // Title.
                    SharedSettingsStrings.INSTANCE.getRevancedRestartTitle(),
                    // Message.
                    message == null ? SharedSettingsStrings.INSTANCE.getRevancedRestartDialogMessage() : message,
                    // EditText.
                    null,
                    // OK button text.
                    SharedSettingsStrings.INSTANCE.getRevancedRestart(),
                    // OK button action (dismiss restarts).
                    () -> {},
                    // No Cancel button.
                    null,
                    // Neutral button text.
                    null,
                    // Neutral button action.
                    null,
                    // Dismiss dialog when onNeutralClick.
                    true
            );

            dialogPair.first.setOnDismissListener(d -> {
                showingRestartDialog = false;
                Utils.runOnMainThreadDelayed(() -> Utils.restartApp(context), delay);
            });
            if (!cancelable) {
                dialogPair.first.setCancelable(false);
                dialogPair.first.setCanceledOnTouchOutside(false);
            }

            // Show the dialog.
            dialogPair.first.show();
            return dialogPair.first;
        } else {
            AlertDialog.Builder builder = new AlertDialog.Builder(context)
                    .setTitle(SharedSettingsStrings.INSTANCE.getRevancedRestartTitle())
                    .setMessage(message == null ? SharedSettingsStrings.INSTANCE.getRevancedRestartDialogMessage() : message)
                    .setPositiveButton(android.R.string.ok, (dialog, id) -> {});
            if (!cancelable) {
                builder.setCancelable(false);
            }
            return builder.setOnDismissListener(d -> {
                showingRestartDialog = false;
                Utils.runOnMainThreadDelayed(() -> Utils.restartApp(context), delay);
            }).show();
        }
    }
}
