/*
 * Copyright 2026 Morphe.
 * https://github.com/MorpheApp/morphe-patches
 *
 * See the included NOTICE file for GPLv3 Section 7 terms that apply to this code.
 */

package app.morphe.extension.music.settings.preference;

import app.morphe.extension.music.settings.MusicSettingsStrings;

import android.content.Context;

import app.morphe.extension.music.patches.MusicGlassNavigationBar;
import app.morphe.extension.music.settings.NavigationBarSettings;
import app.morphe.extension.shared.settings.preference.GlassNavigationBarSizeDialog;
import app.morphe.extension.shared.settings.preference.SeekBarSize;
import app.reseam.runtime.Export;

/**
 * Sets the height, the width, the button spacing, the opacity and the rim brightness of the glass navigation bar,
 * with a preview of the bar that follows the sliders.
 */
public final class MusicGlassNavigationBarDialog extends GlassNavigationBarSizeDialog {

    private static final SeekBarSize[] SIZES = {
            new SeekBarSize(NavigationBarSettings.navigationBarGlassHeight, 60, 160, 5, "%"),
            new SeekBarSize(NavigationBarSettings.navigationBarGlassWidth, 50, 100, 5, "%"),
            new SeekBarSize(NavigationBarSettings.navigationBarGlassButtonSpacing, 8, 96, 4, "dp"),
            new SeekBarSize(NavigationBarSettings.navigationBarGlassBottomSpacing, 0, 96, 2, "dp"),
            new SeekBarSize(NavigationBarSettings.navigationBarGlassOpacity, 0, 100, 1, "%"),
            new SeekBarSize(NavigationBarSettings.navigationBarGlassRim, 0, 100, 5, "%")
    };

    private static final int INDEX_OPACITY = 4;
    private static final int INDEX_RIM = 5;

    private MusicGlassNavigationBarDialog() {
    }

    @Export
    public static void show(Context context) {
        new MusicGlassNavigationBarDialog().show(context, MusicSettingsStrings.INSTANCE.getRevancedMusicNavigationBarGlassSizeTitle());
    }

    @Override
    protected SeekBarSize[] getSizes() {
        return SIZES;
    }

    @Override
    protected String[] getTitles() {
        return new String[]{
                MusicSettingsStrings.INSTANCE.getRevancedMusicNavigationBarGlassSizeHeight(),
                MusicSettingsStrings.INSTANCE.getRevancedMusicNavigationBarGlassSizeWidth(),
                MusicSettingsStrings.INSTANCE.getRevancedMusicNavigationBarGlassSizeButtonSpacing(),
                MusicSettingsStrings.INSTANCE.getRevancedMusicMiniplayerGlassBottomSpacingTitle(),
                MusicSettingsStrings.INSTANCE.getRevancedMusicMiniplayerGlassOpacityTitle(),
                MusicSettingsStrings.INSTANCE.getRevancedMusicMiniplayerGlassRimTitle()
        };
    }

    @Override
    protected String buttonsShown(int shown, int total) {
        return MusicSettingsStrings.INSTANCE.revancedMusicNavigationBarGlassSizeButtonsShown(
                String.valueOf(shown), String.valueOf(total));
    }

    @Override
    protected int getHorizontalMargin() {
        return MusicGlassNavigationBar.MARGIN_HORIZONTAL;
    }

    @Override
    protected int getBottomSpacing(int[] values) {
        return values[3];
    }

    @Override
    protected float getOpacityScale(int[] values) {
        return values[INDEX_OPACITY] / 50f;
    }

    @Override
    protected float getRimScale(int[] values) {
        return values[INDEX_RIM] / 50f;
    }

    @Override
    protected boolean isLightTint() {
        return NavigationBarSettings.navigationBarGlassLight.getValue();
    }

    @Override
    protected int getTintColor() {
        return NavigationBarSettings.navigationBarGlassAlbumTint.getValue() ? MusicGlassNavigationBar.getAlbumColor() : 0;
    }

    @Override
    protected boolean isIndicatorShown() {
        return !NavigationBarSettings.navigationBarGlassHideIndicator.getValue();
    }

    @Override
    protected PreviewButtons getButtons() {
        // The icons, the labels and the selected button of the last glass navigation bar.
        PreviewButtons buttons = PreviewButtons.fromLastBar(
                MusicGlassNavigationBar.BUTTON_ICONS, MusicGlassNavigationBar.BUTTON_LABEL);
        if (!buttons.isEmpty()) return buttons;

        // The usual buttons, if no navigation bar with the glass was shown yet.
        buttons.add(MusicSettingsStrings.INSTANCE.getRevancedMusicNavigationBarGlassPreviewHome());
        buttons.add(MusicSettingsStrings.INSTANCE.getRevancedChangeStartPageEntrySamples());
        buttons.add(MusicSettingsStrings.INSTANCE.getRevancedChangeStartPageEntryExplore());
        buttons.add(MusicSettingsStrings.INSTANCE.getRevancedChangeStartPageEntryLibrary());
        buttons.setShowLabels(!NavigationBarSettings.hideNavigationLabel.getValue());
        return buttons;
    }
}
