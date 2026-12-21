/*
 * Copyright (C) 2026 lavinhoque33
 *
 * This file is part of the revanced-patches project:
 * https://github.com/anddea/revanced-patches
 *
 * Licensed under the GNU General Public License v3.0.
 */

package app.morphe.extension.youtube.patches.general.offline;

import static app.morphe.extension.youtube.patches.general.offline.OfflineStrings.str;

import android.app.Activity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.Switch;
import android.widget.TextView;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import app.morphe.extension.shared.utils.Utils;

/** Compact picker controls; long language lists scroll in a separate, themed checkbox sheet. */
final class OfflineSubtitlePicker {
    private OfflineSubtitlePicker() {
    }

    static void add(Activity activity, LinearLayout parent, OfflineCaptions.Catalog catalog, int foreground) {
        boolean available = !catalog.tracks.isEmpty();
        Switch include = OfflineUi.toggleRow(activity, parent, "closed_captions",
                str("revanced_offline_subtitles_include"),
                available ? "" : str("revanced_offline_subtitles_none"), foreground, available, catalog.include);
        if (!available) {
            return;
        }

        LinearLayout options = new LinearLayout(activity);
        options.setOrientation(LinearLayout.VERTICAL);
        options.setVisibility(include.isChecked() ? View.VISIBLE : View.GONE);
        parent.addView(options);
        TextView languages = label(activity, "", foreground);
        Runnable updateCount = () -> languages.setText(str("revanced_offline_subtitles_languages",
                catalog.selected.size(), OfflineSubtitle.MAX_TRACKS));
        updateCount.run();
        languages.setOnClickListener(v -> showLanguages(activity, catalog, false, foreground, updateCount));
        options.addView(languages);

        boolean translated = catalog.tracks.stream().anyMatch(track -> !track.translation().isEmpty());
        if (translated) {
            TextView automatic = label(activity, str("revanced_offline_subtitles_translated"), foreground);
            automatic.setOnClickListener(v -> showLanguages(activity, catalog, true, foreground, updateCount));
            options.addView(automatic);
        }
        TextView format = label(activity, "", foreground);
        Runnable updateFormat = () -> format.setText(
                str("revanced_offline_subtitles_format", catalog.format.toUpperCase(Locale.ROOT)));
        updateFormat.run();
        format.setOnClickListener(v -> OfflineChoiceSheet.show(activity,
                str("revanced_offline_subtitles_format_title"), null, new String[]{"SRT", "VTT"},
                "vtt".equals(catalog.format) ? 1 : 0, foreground, false, which -> {
                    catalog.format = which == 1 ? "vtt" : "srt";
                    catalog.remember();
                    updateFormat.run();
                }));
        options.addView(format);
        include.setOnCheckedChangeListener((button, checked) -> {
            catalog.include = checked;
            catalog.remember();
            options.setVisibility(checked ? View.VISIBLE : View.GONE);
        });
    }

    private static TextView label(Activity activity, String text, int foreground) {
        TextView label = new TextView(activity);
        label.setText(text);
        label.setTextColor(foreground);
        label.setTextSize(14);
        int padding = Utils.dipToPixels(16);
        label.setPadding(padding, Utils.dipToPixels(10), padding, Utils.dipToPixels(10));
        label.setLayoutParams(new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT));
        return label;
    }

    private static void showLanguages(Activity activity, OfflineCaptions.Catalog catalog, boolean translated,
                                      int foreground, Runnable onChanged) {
        List<OfflineCaptionChoices.Track> choices = new ArrayList<>();
        for (OfflineCaptionChoices.Track track : catalog.tracks) {
            if (translated != track.translation().isEmpty()) choices.add(track);
        }

        String[] labels = new String[choices.size()];
        boolean[] checked = new boolean[choices.size()];
        for (int index = 0; index < labels.length; index++) {
            labels[index] = choices.get(index).name();
            checked[index] = catalog.selected.contains(choices.get(index).key());
        }

        String cap = str("revanced_offline_subtitles_cap", OfflineSubtitle.MAX_TRACKS);
        OfflineChecklistSheet.show(activity,
                str(translated ? "revanced_offline_subtitles_translated"
                        : "revanced_offline_subtitles_languages_title"),
                cap, labels, checked, foreground,
                (index, isChecked) -> toggleTrack(catalog, choices.get(index).key(), isChecked, cap, onChanged));
    }

    /** Applies a tap at once, so the Languages row counts it; a sixth track is refused with the cap. */
    private static boolean toggleTrack(OfflineCaptions.Catalog catalog, String key, boolean checked, String cap,
                                       Runnable onChanged) {
        if (!OfflineSubtitle.select(catalog.selected, key, checked)) {
            Utils.showToastShort(cap);
            return false;
        }

        catalog.remember();
        onChanged.run();
        return true;
    }
}
