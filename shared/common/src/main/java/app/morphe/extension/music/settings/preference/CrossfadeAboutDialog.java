/*
 * Copyright 2026 Morphe.
 * https://github.com/MorpheApp/morphe-patches/pull/1065
 * https://github.com/MorpheApp/morphe-patches/pull/3635
 *
 * See the included NOTICE file for GPLv3 Section 7 terms that apply to this code.
 */

package app.morphe.extension.music.settings.preference;

import app.morphe.extension.music.settings.MusicSettingsStrings;

import android.content.Context;

import java.util.ArrayList;
import java.util.List;

import app.morphe.extension.shared.ui.BrandUi;
import app.reseam.runtime.Export;
import app.reseam.runtime.ui.ListItem;
import app.reseam.runtime.ui.Ui;

/**
 * What track crossfade does, where it works and who made it.
 */
public final class CrossfadeAboutDialog {

    @Export
    public static void show(Context context) {
        Ui ui = BrandUi.of(context);
        List<ListItem> rows = new ArrayList<>();
        rows.add(ui.listItem(MusicSettingsStrings.INSTANCE.getRevancedMusicCrossfadeAboutHowTitle())
                .supporting(MusicSettingsStrings.INSTANCE.getRevancedMusicCrossfadeAboutHowSummary()));
        rows.add(ui.listItem(MusicSettingsStrings.INSTANCE.getRevancedMusicCrossfadeAboutBestTitle())
                .supporting(MusicSettingsStrings.INSTANCE.getRevancedMusicCrossfadeAboutBestSummary()));
        rows.add(ui.listItem(MusicSettingsStrings.INSTANCE.getRevancedMusicCrossfadeAboutQuirksTitle())
                .supporting(MusicSettingsStrings.INSTANCE.getRevancedMusicCrossfadeAboutQuirksSummary()));
        rows.add(ui.listItem(MusicSettingsStrings.INSTANCE.getRevancedMusicCrossfadeAboutKnownTitle())
                .supporting(MusicSettingsStrings.INSTANCE.getRevancedMusicCrossfadeAboutKnownSummary()));
        rows.add(ui.listItem(MusicSettingsStrings.INSTANCE.getRevancedMusicCrossfadeAboutUnsupportedTitle())
                .supporting(MusicSettingsStrings.INSTANCE.getRevancedMusicCrossfadeAboutUnsupportedSummary()));
        rows.add(ui.listItem(MusicSettingsStrings.INSTANCE.getRevancedMusicCrossfadeAboutCreditTitle())
                .supporting(MusicSettingsStrings.INSTANCE.getRevancedMusicCrossfadeAboutCreditSummary()));
        ui.listScreen(MusicSettingsStrings.INSTANCE.getRevancedMusicCrossfadeAboutTitle(), null).group(null, rows).show();
    }
}
