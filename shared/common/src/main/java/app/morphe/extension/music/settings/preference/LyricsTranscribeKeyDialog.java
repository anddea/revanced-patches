/*
 * Copyright 2026 Morphe.
 * https://github.com/MorpheApp/morphe-patches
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

import app.morphe.extension.music.patches.lyrics.QuickLrcClient;
import app.morphe.extension.music.settings.LyricsSettings;
import app.morphe.extension.shared.utils.Logger;
import app.morphe.extension.shared.utils.Utils;
import app.morphe.extension.shared.utils.BaseThemeUtils;
import app.morphe.extension.shared.ui.CustomDialog;
import app.morphe.extension.shared.ui.Dim;

/**
 * The key for the service that transcribes or time-aligns the lyrics of the current track, opened
 * from its row in the lyrics service list.
 */
public final class LyricsTranscribeKeyDialog {

    private static final String DASHBOARD_URL = "https://quicklrc.com/dashboard";

    private LyricsTranscribeKeyDialog() {
    }

    @SuppressWarnings("ConstantValue")
    static void showKeyDialog(Context context, @Nullable Runnable onSaved) {
        if (!(context instanceof Activity activity)
                || activity.isFinishing() || activity.isDestroyed()) {
            return;
        }

        final String stored = LyricsSettings.lyricsTranscribeKey.getValue();
        final boolean configured = stored != null && !stored.trim().isEmpty();

        final LinearLayout content = new LinearLayout(context);
        content.setOrientation(LinearLayout.VERTICAL);

        final TextView instruction = new TextView(context);
        instruction.setText(MusicSettingsStrings.INSTANCE.getRevancedMusicLyricsTranscribeKeyDialogInstruction());
        instruction.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14);
        instruction.setTextColor(BaseThemeUtils.getAppForegroundColor());
        final LinearLayout.LayoutParams instructionParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT);
        instructionParams.bottomMargin = Dim.dp12;
        content.addView(instruction, instructionParams);

        final EditText keyInput = ThemedInput.create(context);
        keyInput.setHint("qlrc_...");
        keyInput.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_PASSWORD);
        if (configured) {
            keyInput.setText(stored);
            keyInput.setSelection(stored.length());
        }
        content.addView(keyInput, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT));

        final Button getKeyButton = CustomDialog.createButton(context, null,
                MusicSettingsStrings.INSTANCE.getRevancedMusicTokenDialogGetToken(),
                () -> ThemedInput.openInBrowser(context, DASHBOARD_URL, "QuickLRC dashboard button"),
                false, false);
        final LinearLayout.LayoutParams getKeyParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, Dim.dp36);
        getKeyParams.topMargin = Dim.dp12;
        content.addView(getKeyButton, getKeyParams);

        final Pair<Dialog, LinearLayout> dialogPair = CustomDialog.create(
                context,
                MusicSettingsStrings.INSTANCE.getRevancedMusicLyricsTranscribeKeyTitle(),
                null,
                null,
                MusicSettingsStrings.INSTANCE.getRevancedSettingsSave(),
                () -> {
                    final String key = keyInput.getText().toString().trim();
                    if (key.isEmpty()) {
                        // Saving nothing clears it, which is also what the reset button does.
                        LyricsSettings.lyricsTranscribeKey.reset();
                        Utils.showToastShort(MusicSettingsStrings.INSTANCE.getRevancedMusicLyricsTranscribeKeyCleared());
                        return;
                    }
                    // Checked before storing: a key that the service refuses is worth learning
                    // about now rather than at the next track, and the check costs no credit.
                    QuickLrcClient.checkKey(key, result -> {
                        if (result == QuickLrcClient.KeyCheck.REJECTED) {
                            Utils.showToastShort(
                                    MusicSettingsStrings.INSTANCE.getRevancedMusicLyricsTranscribeKeyRejected());
                            return;
                        }
                        LyricsSettings.lyricsTranscribeKey.setValue(key);
                        Utils.showToastShort(MusicSettingsStrings.INSTANCE.getRevancedMusicLyricsTranscribeKeySaved());
                        if (onSaved != null) {
                            onSaved.run();
                        }
                    });
                },
                null,
                MusicSettingsStrings.INSTANCE.getRevancedSettingsReset(),
                () -> {
                    LyricsSettings.lyricsTranscribeKey.reset();
                    keyInput.setText("");
                    Utils.showToastShort(MusicSettingsStrings.INSTANCE.getRevancedMusicLyricsTranscribeKeyCleared());
                },
                false
        );

        final Dialog dialog = dialogPair.first;
        final LinearLayout mainLayout = dialogPair.second;
        mainLayout.addView(content, mainLayout.getChildCount() - 1,
                new LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT,
                        LinearLayout.LayoutParams.WRAP_CONTENT));

        try {
            dialog.show();
        } catch (WindowManager.BadTokenException ex) {
            Logger.printDebug(() -> "Transcribe key dialog could not be shown", ex);
        }
    }
}
