/*
 * Copyright 2026 Morphe.
 * https://github.com/MorpheApp/morphe-patches/pull/2625
 *
 * See the included NOTICE file for GPLv3 Section 7 terms that apply to this code.
 */

package app.morphe.extension.music.settings.preference;

import app.morphe.extension.music.settings.MusicSettingsStrings;

import android.app.Activity;
import android.app.Dialog;
import android.content.Context;
import android.text.InputType;
import android.util.Pair;
import android.util.TypedValue;
import android.view.WindowManager;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.Nullable;

import app.morphe.extension.music.patches.lyrics.requests.AppleMusicProvider;
import app.morphe.extension.music.patches.lyrics.requests.CaptionsFetcher;
import app.morphe.extension.music.patches.lyrics.requests.DeezerProvider;
import app.morphe.extension.music.patches.lyrics.requests.MusixmatchProvider;
import app.morphe.extension.music.patches.lyrics.requests.SpotifyProvider;
import app.morphe.extension.music.settings.LyricsSettings;
import app.morphe.extension.shared.utils.Utils;
import app.reseam.runtime.TextValue;
import app.morphe.extension.shared.utils.BaseThemeUtils;
import app.morphe.extension.shared.ui.CustomDialog;
import app.morphe.extension.shared.ui.Dim;

/**
 * The sign in token of a lyrics provider: how to get it, a field for it, and a check that it works.
 */
public final class LyricsTokenDialog {

    public interface TokenValidator {
        boolean validate(String token);
    }

    private static final TokenValidator APPLE_VALIDATOR = AppleMusicProvider::validateToken;

    private final String titleText;
    private final String instructionText;
    private final String hintText;
    private final String toastSaved;
    private final String toastCleared;
    private final String toastInvalid;
    private final Context context;
    private final TextValue setting;
    private final String getTokenUrl;
    private final boolean multiline;
    private final TokenValidator validator;
    private final String belowHintText;
    /** Providers that cache credentials of their own have to drop them when the token changes. */
    private Runnable onTokenChanged;

    private LyricsTokenDialog(Context context, String titleText, String instructionText,
                                        String hintText, String toastSaved, String toastCleared, String toastInvalid,
                                        TextValue setting, String getTokenUrl,
                                        boolean multiline, TokenValidator validator,
                                        String belowHintText) {
        this.context = context;
        this.titleText = titleText;
        this.instructionText = instructionText;
        this.hintText = hintText;
        this.toastSaved = toastSaved;
        this.toastCleared = toastCleared;
        this.toastInvalid = toastInvalid;
        this.setting = setting;
        this.getTokenUrl = getTokenUrl;
        this.multiline = multiline;
        this.validator = validator;
        this.belowHintText = belowHintText;
    }

    @Nullable
    private static Dialog activeDialog;

    private void saveToken(String token) {
        setting.setValue(token);
        if (onTokenChanged != null) onTokenChanged.run();
    }

    private void clearToken() {
        setting.reset();
        if (onTokenChanged != null) onTokenChanged.run();
    }

    // --- Factory methods ---

    public static LyricsTokenDialog apple(Context context) {
        return new LyricsTokenDialog(context,
                MusicSettingsStrings.INSTANCE.getRevancedMusicAppleMusicTokenTitle(),
                MusicSettingsStrings.INSTANCE.getRevancedMusicAppleMusicTokenDialogInstruction(),
                MusicSettingsStrings.INSTANCE.getRevancedMusicAppleMusicTokenDialogHint(),
                MusicSettingsStrings.INSTANCE.getRevancedMusicAppleMusicTokenToastSaved(),
                MusicSettingsStrings.INSTANCE.getRevancedMusicAppleMusicTokenToastCleared(),
                MusicSettingsStrings.INSTANCE.getRevancedMusicAppleMusicTokenToastInvalid(),
                LyricsSettings.appleMusicToken,
                "https://music.apple.com",
                false,
                APPLE_VALIDATOR,
                MusicSettingsStrings.INSTANCE.getRevancedMusicAppleTokenOptionalHint());
    }

    public static LyricsTokenDialog spotify(Context context) {
        LyricsTokenDialog preference = new LyricsTokenDialog(context,
                MusicSettingsStrings.INSTANCE.getRevancedMusicSpotifyTokenTitle(),
                MusicSettingsStrings.INSTANCE.getRevancedMusicSpotifyTokenDialogInstruction(),
                MusicSettingsStrings.INSTANCE.getRevancedMusicSpotifyTokenDialogHint(),
                MusicSettingsStrings.INSTANCE.getRevancedMusicSpotifyTokenToastSaved(),
                MusicSettingsStrings.INSTANCE.getRevancedMusicSpotifyTokenToastCleared(),
                MusicSettingsStrings.INSTANCE.getRevancedMusicSpotifyTokenToastInvalid(),
                LyricsSettings.spotifyToken,
                "https://open.spotify.com",
                false,
                SpotifyProvider::validateToken,
                null);
        preference.onTokenChanged = SpotifyProvider::invalidateToken;
        return preference;
    }

    public static LyricsTokenDialog youtube(Context context) {
        return new LyricsTokenDialog(context,
                MusicSettingsStrings.INSTANCE.getRevancedMusicYoutubeCookiesTitle(),
                MusicSettingsStrings.INSTANCE.getRevancedMusicYoutubeCookiesDialogInstruction(),
                MusicSettingsStrings.INSTANCE.getRevancedMusicYoutubeCookiesDialogHint(),
                MusicSettingsStrings.INSTANCE.getRevancedMusicYoutubeCookiesToastSaved(),
                MusicSettingsStrings.INSTANCE.getRevancedMusicYoutubeCookiesToastCleared(),
                MusicSettingsStrings.INSTANCE.getRevancedMusicYoutubeCookiesToastInvalid(),
                LyricsSettings.lyricsCaptionCookies,
                "https://youtube.com",
                true,
                CaptionsFetcher::validateYouTubeCookies,
                null);
    }

    public static LyricsTokenDialog deezer(Context context) {
        return new LyricsTokenDialog(context,
                MusicSettingsStrings.INSTANCE.getRevancedMusicDeezerArlTitle(),
                MusicSettingsStrings.INSTANCE.getRevancedMusicDeezerArlDialogInstruction(),
                MusicSettingsStrings.INSTANCE.getRevancedMusicDeezerArlDialogHint(),
                MusicSettingsStrings.INSTANCE.getRevancedMusicDeezerArlToastSaved(),
                MusicSettingsStrings.INSTANCE.getRevancedMusicDeezerArlToastCleared(),
                MusicSettingsStrings.INSTANCE.getRevancedMusicDeezerArlToastInvalid(),
                LyricsSettings.deezerArl,
                "https://www.deezer.com",
                false,
                DeezerProvider::validateArl,
                null);
    }

    public static LyricsTokenDialog musixmatch(Context context) {
        LyricsTokenDialog preference = new LyricsTokenDialog(context,
                MusicSettingsStrings.INSTANCE.getRevancedMusicMusixmatchTokenTitle(),
                MusicSettingsStrings.INSTANCE.getRevancedMusicMusixmatchTokenDialogInstruction(),
                MusicSettingsStrings.INSTANCE.getRevancedMusicMusixmatchTokenDialogHint(),
                MusicSettingsStrings.INSTANCE.getRevancedMusicMusixmatchTokenToastSaved(),
                MusicSettingsStrings.INSTANCE.getRevancedMusicMusixmatchTokenToastCleared(),
                MusicSettingsStrings.INSTANCE.getRevancedMusicMusixmatchTokenToastInvalid(),
                LyricsSettings.musixmatchToken,
                "https://www.musixmatch.com",
                false,
                MusixmatchProvider::validateToken,
                MusicSettingsStrings.INSTANCE.getRevancedMusicMusixmatchTokenOptionalHint());
        preference.onTokenChanged = MusixmatchProvider::invalidateToken;
        return preference;
    }

    public void showDialog(@Nullable Runnable onDismissed) {
        if (context instanceof Activity activity
                && (activity.isFinishing() || activity.isDestroyed())) {
            if (onDismissed != null) {
                onDismissed.run();
            }
            return;
        }
        if (activeDialog != null && activeDialog.isShowing()) {
            return;
        }

        final String storedToken = setting.getValue();
        final boolean configured = storedToken != null && !storedToken.isBlank();

        LinearLayout content = new LinearLayout(context);
        content.setOrientation(LinearLayout.VERTICAL);

        TextView instruction = new TextView(context);
        instruction.setText(instructionText);
        instruction.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14);
        instruction.setTextColor(BaseThemeUtils.getAppForegroundColor());
        LinearLayout.LayoutParams instructionParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT);
        instructionParams.bottomMargin = Dim.dp12;
        content.addView(instruction, instructionParams);

        EditText tokenInput = ThemedInput.create(context);
        tokenInput.setHint(hintText);
        tokenInput.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_PASSWORD);
        if (multiline) {
            tokenInput.setSingleLine(false);
            tokenInput.setMinLines(3);
            // A full cookie string is long. Scroll inside the field
            // so the dialog buttons are not pushed off the screen.
            tokenInput.setMaxLines(6);
            tokenInput.setVerticalScrollBarEnabled(true);
        }
        if (configured) {
            tokenInput.setText(storedToken);
            tokenInput.setSelection(storedToken.length());
        }
        content.addView(tokenInput, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT));

        if (belowHintText != null) {
            TextView belowHint = new TextView(context);
            belowHint.setText(belowHintText);
            belowHint.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12);
            belowHint.setTextColor(BaseThemeUtils.getAppForegroundColor() & 0xAAFFFFFF);
            LinearLayout.LayoutParams belowHintParams = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT);
            belowHintParams.topMargin = Dim.dp8;
            content.addView(belowHint, belowHintParams);
        }

        Pair<Dialog, LinearLayout> dialogPair = CustomDialog.create(
                context,
                titleText,
                null,
                null,
                MusicSettingsStrings.INSTANCE.getRevancedSettingsSave(),
                () -> {
                    String token = tokenInput.getText().toString().trim();
                    if (token.isEmpty()) {
                        clearToken();
                        Utils.showToastShort(toastCleared);
                        if (onDismissed != null) onDismissed.run();
                    } else if (validator != null) {
                        Utils.runOnBackgroundThread(() -> {
                            boolean valid = validator.validate(token);
                            Utils.runOnMainThread(() -> {
                                if (!valid) {
                                    Utils.showToastShort(toastInvalid);
                                    if (onDismissed != null) onDismissed.run();
                                    return;
                                }
                                saveToken(token);
                                Utils.showToastShort(toastSaved);
                                if (onDismissed != null) onDismissed.run();
                            });
                        });
                    } else {
                        saveToken(token);
                        Utils.showToastShort(toastSaved);
                        if (onDismissed != null) onDismissed.run();
                    }
                },
                null,
                MusicSettingsStrings.INSTANCE.getRevancedMusicScrobblingLogOut(),
                configured ? () -> {
                    clearToken();
                    Utils.showToastShort(toastCleared);
                    if (onDismissed != null) onDismissed.run();
                } : null,
                true
        );

        Dialog dialog = dialogPair.first;
        LinearLayout mainLayout = dialogPair.second;

        if (getTokenUrl != null) {
            Button getTokenBtn = CustomDialog.createButton(context, null,
                    MusicSettingsStrings.INSTANCE.getRevancedMusicTokenDialogGetToken(),
                    () -> ThemedInput.openInBrowser(context, getTokenUrl, "Get token button"),
                    false, false);

            LinearLayout.LayoutParams getTokenParams = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, Dim.dp36);
            getTokenParams.topMargin = Dim.dp12;
            content.addView(getTokenBtn, getTokenParams);
        }

        mainLayout.addView(content, mainLayout.getChildCount() - 1,
                new LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT,
                        LinearLayout.LayoutParams.WRAP_CONTENT));

        activeDialog = dialog;
        dialog.setOnDismissListener(d -> {
            if (activeDialog == d) {
                activeDialog = null;
            }
        });
        try {
            dialog.show();
        } catch (WindowManager.BadTokenException ignored) {
            activeDialog = null;
        }
    }
}
