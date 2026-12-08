/*
 * Copyright 2026 Morphe.
 * https://github.com/MorpheApp/morphe-patches
 *
 * See the included NOTICE file for GPLv3 Section 7 terms that apply to this code.
 */

package app.morphe.extension.music.patches.lyrics.ui;

import app.morphe.extension.music.settings.MusicSettingsStrings;
import app.morphe.extension.music.settings.LyricsSettings;

import android.app.Dialog;
import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.util.Pair;
import android.view.Window;
import android.view.WindowManager;
import android.widget.AutoCompleteTextView;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.Nullable;

import java.util.List;

import app.morphe.extension.music.patches.lyrics.LyricsManager;
import app.morphe.extension.music.patches.lyrics.QuickLrcClient;
import app.morphe.extension.music.patches.lyrics.SectionDetector;
import app.morphe.extension.music.patches.lyrics.Lyrics;
import app.morphe.extension.music.patches.lyrics.LyricsLine;
import app.morphe.extension.music.patches.lyrics.TrackInfo;
import app.morphe.extension.music.patches.lyrics.requests.LyricsRequests;
import app.morphe.extension.music.shared.VideoInformation;
import app.morphe.extension.shared.utils.Logger;
import app.morphe.extension.shared.utils.Utils;
import app.morphe.extension.shared.ui.CustomDialog;
import app.morphe.extension.shared.ui.Dim;

/**
 * The dialog opened by long-pressing the refresh button. It edits the search terms and can
 * either hand them to the enabled providers or open them as a Google web search, so it lives on
 * its own rather than as another block inside the panel view.
 */
final class LyricsSearchDialog {

    /**
     * The panel operations the dialog reaches back for, since the transcribe and section buttons
     * act on the panel's current lyrics and transcription state rather than on the dialog itself.
     */
    interface Callbacks {
        Lyrics getCurrentLyrics();

        Lyrics getPendingAlignment();

        void applyPendingAlignment();

        void cancelTranscription(boolean announce);

        void startTranscription(@Nullable String lyricsText);

        void setDialogAlignButton(TextView button);

        void setDialogSectionButton(TextView button);

        void updateSectionButton();

        void onSearchDialogDismiss();

        void styleButton(TextView button);

        void toastError(String message);

        void onConfirmSearch(String title, String artist, boolean defaultTerms);
    }

    private LyricsSearchDialog() {
    }

    static void show(Context context, LyricsManager manager, Callbacks callbacks) {
        TrackInfo track = manager.getCurrentTrack();
        if (track == null) {
            return;
        }
        if (!manager.hasSearchProviders()) {
            callbacks.toastError(MusicSettingsStrings.INSTANCE.getRevancedMusicLyricsSearchNoProviders());
            return;
        }
        if (context == null) {
            return;
        }

        AutoCompleteTextView titleInput = LyricsSearchUI.createSearchInput(context,
                MusicSettingsStrings.INSTANCE.getRevancedMusicLyricsSearchTitleHint());
        AutoCompleteTextView artistInput = LyricsSearchUI.createSearchInput(context,
                MusicSettingsStrings.INSTANCE.getRevancedMusicLyricsSearchArtistHint());

        String rawTitle = manager.getCurrentRawTitle();
        String rawArtist = manager.getCurrentRawArtist();
        String defaultTitle = rawTitle != null && !rawTitle.trim().isEmpty()
                ? rawTitle.trim() : track.title();
        String defaultArtist = rawArtist != null && !rawArtist.trim().isEmpty()
                ? rawArtist.trim() : track.artist();
        String[] remembered = manager.rememberedSearchTerms();
        String initialTitle = remembered != null && remembered[0] != null
                ? remembered[0] : defaultTitle;
        String initialArtist = remembered != null && remembered[1] != null
                ? remembered[1] : defaultArtist;
        titleInput.setText(initialTitle);
        titleInput.setSelection(initialTitle.length());
        artistInput.setText(initialArtist);
        artistInput.setSelection(initialArtist.length());

        LinearLayout content = new LinearLayout(context);
        content.setOrientation(LinearLayout.VERTICAL);
        content.addView(titleInput, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT));
        LinearLayout.LayoutParams artistParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT);
        artistParams.topMargin = Dim.dp8;
        content.addView(artistInput, artistParams);

        // Opens the terms as a Google web search, so the user can hunt for lyrics no provider found.
        TextView googleButton = new TextView(context);
        callbacks.styleButton(googleButton);
        LinearLayout.LayoutParams googleParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT);
        googleParams.topMargin = Dim.dp16;
        content.addView(googleButton, googleParams);

        googleButton.setText(MusicSettingsStrings.INSTANCE.getRevancedMusicLyricsSearchGoogle());
        googleButton.setOnClickListener(view -> {
            String title = titleInput.getText().toString().trim();
            String artist = artistInput.getText().toString().trim();
            if (title.isEmpty() || artist.isEmpty()) {
                Utils.showToastShort(MusicSettingsStrings.INSTANCE.getRevancedMusicLyricsSearchEmpty());
                return;
            }
            try {
                String url = "https://www.google.com/search?q="
                        + Uri.encode(title + " by " + artist + " lyrics");
                Intent intent = new Intent(Intent.ACTION_VIEW, Uri.parse(url));
                intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                context.startActivity(intent);
            } catch (Exception ex) {
                Logger.printDebug(() -> "Google search failure", ex);
            }
        });

        final Dialog[] dialogRef = new Dialog[1];

        // Sits with the terms rather than in the button row, which this dialog leaves empty: it
        // reuses the same two fields rather than searching on its own. Read at open time, so the
        // button follows the key on disk rather than whatever was there when the class loaded.
        // Transcribe needs a video id to align against.
        if (QuickLrcClient.isConfigured() && !VideoInformation.getVideoId().isEmpty()) {
            TextView transcribeButton = new TextView(context);
            callbacks.styleButton(transcribeButton);
            LinearLayout.LayoutParams transcribeParams = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT);
            transcribeParams.topMargin = Dim.dp16;
            content.addView(transcribeButton, transcribeParams);

            Lyrics pendingAlignment = callbacks.getPendingAlignment();
            transcribeButton.setText(pendingAlignment != null
                    ? MusicSettingsStrings.INSTANCE.getRevancedMusicLyricsTranscribeApplyAlign()
                    : QuickLrcClient.isRunning()
                      ? MusicSettingsStrings.INSTANCE.getRevancedMusicLyricsTranscribeAligning()
                      : MusicSettingsStrings.INSTANCE.getRevancedMusicLyricsTranscribeAlign());
            callbacks.setDialogAlignButton(transcribeButton);

            transcribeButton.setOnClickListener(view -> {
                if (pendingAlignment != null) {
                    callbacks.applyPendingAlignment();
                    if (dialogRef[0] != null) dialogRef[0].dismiss();
                    return;
                }
                if (QuickLrcClient.isRunning()) {
                    callbacks.cancelTranscription(true);
                    return;
                }
                Lyrics current = callbacks.getCurrentLyrics();
                String text = null;
                if (current != null && !current.isEmpty() && current != Lyrics.NOT_FOUND) {
                    StringBuilder joined = createJoined(current);
                    text = joined.toString();
                }
                if (text == null || text.trim().isEmpty()) {
                    Utils.showToastShort(MusicSettingsStrings.INSTANCE.getRevancedMusicLyricsTranscribeNoText());
                    text = null;
                }
                callbacks.startTranscription(text);
            });
        }

        // Lets the user detect sections when automatic detection missed them or was off when the track loaded.
        if (LyricsSettings.lyricsUseAiSection.getValue()
                && SectionDetector.needsDetection(callbacks.getCurrentLyrics())) {
            TextView sectionButton = new TextView(context);
            callbacks.styleButton(sectionButton);
            LinearLayout.LayoutParams sectionParams = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT);
            sectionParams.topMargin = Dim.dp16;
            content.addView(sectionButton, sectionParams);

            callbacks.setDialogSectionButton(sectionButton);
            callbacks.updateSectionButton();

            sectionButton.setOnClickListener(view -> {
                if (manager.hasPendingSections()) {
                    manager.applyPendingSections();
                    if (dialogRef[0] != null) dialogRef[0].dismiss();
                } else {
                    Lyrics current = callbacks.getCurrentLyrics();
                    if (current == null || current.isEmpty() || current == Lyrics.NOT_FOUND) {
                        Utils.showToastShort(MusicSettingsStrings.INSTANCE.getRevancedMusicLyricsAiSectionNoText());
                    } else {
                        manager.requestSectionDetection();
                    }
                }
            });
        }

        Pair<Dialog, LinearLayout> dialogPair = CustomDialog.create(
                context,
                MusicSettingsStrings.INSTANCE.getRevancedMusicLyricsSearchDialogTitle(),
                null,
                null,
                null,
                () -> {
                    String title = titleInput.getText().toString().trim();
                    String artist = artistInput.getText().toString().trim();
                    if (title.isEmpty() || artist.isEmpty()) {
                        Utils.showToastShort(MusicSettingsStrings.INSTANCE.getRevancedMusicLyricsSearchEmpty());
                        return;
                    }
                    boolean defaultTerms = title.equals(defaultTitle)
                            && artist.equals(defaultArtist);
                    callbacks.onConfirmSearch(title, artist, defaultTerms);
                },
                () -> {
                },
                null,
                null,
                false
        );

        Dialog dialog = dialogPair.first;
        dialogRef[0] = dialog;
        LinearLayout mainLayout = dialogPair.second;
        // Dropped first so nothing touches a detached view. Only a run still going is cut: a
        // result already back is kept, since reopening the dialog still offers it.
        dialog.setOnDismissListener(d -> callbacks.onSearchDialogDismiss());
        mainLayout.addView(content, mainLayout.getChildCount() - 1,
                new LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT,
                        LinearLayout.LayoutParams.WRAP_CONTENT));
        Window window = dialog.getWindow();
        if (window != null) {
            window.setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE);
        }
        dialog.show();

        // One round per dialog, fetched once it is on screen so the first keystroke never
        // waits for MusicBrainz.
        String titleSuggestion = titleInput.getText().toString();
        String artistSuggestion = artistInput.getText().toString();
        Utils.runOnBackgroundThread(() -> {
            List<String> titles = LyricsRequests.MusicBrainzClient.suggestTitles(titleSuggestion);
            List<String> artists = LyricsRequests.MusicBrainzClient.suggestArtists(artistSuggestion);
            Utils.runOnMainThread(() -> {
                if (titles.isEmpty() && artists.isEmpty()) {
                    return;
                }
                if (!dialog.isShowing()) {
                    return;
                }
                if (!titles.isEmpty()) {
                    LyricsSearchUI.setSuggestionAdapter(context, titleInput, titles);
                }
                if (!artists.isEmpty()) {
                    LyricsSearchUI.setSuggestionAdapter(context, artistInput, artists);
                }
            });
        });
    }

    private static StringBuilder createJoined(Lyrics current) {
        StringBuilder joined = new StringBuilder();
        for (LyricsLine line : current.lines()) {
            if (line.isBG()) {
                continue;
            }
            String lineText = line.text();
            if (lineText != null && !lineText.trim().isEmpty()) {
                joined.append(lineText).append('\n');
            }
        }
        return joined;
    }
}
