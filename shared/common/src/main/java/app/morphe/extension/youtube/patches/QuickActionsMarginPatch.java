/*
 * Copyright 2026 Morphe.
 * https://github.com/MorpheApp/morphe-patches
 *
 * See the included NOTICE file for GPLv3 Section 7 terms that apply to Morphe contributions.
 */

package app.morphe.extension.youtube.patches;

import app.morphe.extension.youtube.settings.PlayerFullscreenSettings;
import app.morphe.extension.shared.settings.SettingValues;
import android.view.View;
import android.view.ViewGroup;

import app.reseam.runtime.Export;

@SuppressWarnings("unused")
public class QuickActionsMarginPatch {

    /**
     * Injection point.
     * Sets the top margin of the quick actions container view in dp units.
     */
    @Export
    public static void setQuickActionsMargin(View view) {
        final int marginDp = SettingValues.intValue(PlayerFullscreenSettings.quickActionsTopMargin);
        if (marginDp == 0) {
            return;
        }

        if (view.getLayoutParams() instanceof ViewGroup.MarginLayoutParams params) {
            params.topMargin = Math.round(marginDp * view.getResources().getDisplayMetrics().density);
            view.requestLayout();
        }
    }
}
