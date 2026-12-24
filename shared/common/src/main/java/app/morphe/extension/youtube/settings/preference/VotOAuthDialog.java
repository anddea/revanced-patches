/*
 * Copyright (C) 2026 anddea
 *
 * This file is part of the revanced-patches project:
 * https://github.com/anddea/revanced-patches
 *
 * Original author(s):
 * - Jav1x (https://github.com/Jav1x)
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

package app.morphe.extension.youtube.settings.preference;

import app.morphe.extension.youtube.settings.YouTubeSettingsStrings;
import app.morphe.extension.youtube.settings.VoiceOverTranslationYandexSettings;
import app.morphe.extension.shared.requests.Requester;
import app.morphe.extension.shared.settings.SettingValues;

import android.app.Dialog;
import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.text.InputType;
import android.util.Pair;
import android.view.Gravity;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.lang.ref.WeakReference;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;

import app.morphe.extension.shared.ui.CustomDialog;
import app.morphe.extension.shared.utils.BaseThemeUtils;
import app.morphe.extension.shared.utils.Logger;
import app.morphe.extension.shared.utils.Utils;
import app.morphe.extension.youtube.patches.voiceovertranslation.VotApiClient;
import app.morphe.extension.youtube.patches.voiceovertranslation.VotAuthWebViewDialog;
import app.reseam.runtime.Export;

/**
 * Custom preference for managing the Yandex OAuth token used by Voice Over Translation.
 * <p>
 * When the user is not signed in, clicking shows a dialog with two options:
 * "Sign in with Yandex" (opens a WebView OAuth flow) or "Enter token manually".
 * When signed in, clicking shows account info with options to sign out or switch token.
 */
public final class VotOAuthDialog {

    /** Cached profile display name (static to survive preference recreation). */
    @Nullable
    private static String cachedDisplayName;

    /** Cached avatar URL (static to survive preference recreation). */
    @Nullable
    private static String cachedAvatarUrl;

    /** Cached avatar bitmap (static to survive preference recreation). */
    @Nullable
    private static Bitmap cachedAvatarBitmap;

    /** Timeout values for profile fetch. */
    private static final int CONNECT_TIMEOUT_MS = 10000;
    private static final int READ_TIMEOUT_MS = 10000;

    //region UI update ------------------------------------------------------------------

    /**
     * Returns {@code true} if a non-empty OAuth token is currently saved.
     */
    private boolean isSignedIn() {
        String token = VoiceOverTranslationYandexSettings.votOauthToken.getValue();
        return !token.isEmpty();
    }

    //endregion

    //region Click handling -------------------------------------------------------------

    private final Context context;

    private VotOAuthDialog(Context context) {
        this.context = context;
    }

    @Export
    public static void show(Context context) {
        new VotOAuthDialog(context).showDialog();
    }

    /**
     * Whether the user is signed in, and until when, as the row's summary.
     */
    @Export
    public static String summary() {
        if (VoiceOverTranslationYandexSettings.votOauthToken.getValue().isEmpty()) {
            cachedDisplayName = null;
            return YouTubeSettingsStrings.INSTANCE.getRevancedVotOauthNotSignedInSummary();
        }
        long expiresAt = SettingValues.longValue(VoiceOverTranslationYandexSettings.votOauthTokenExpiresAt);
        if (expiresAt > 0 && System.currentTimeMillis() > expiresAt) {
            return YouTubeSettingsStrings.INSTANCE.getRevancedVotOauthExpiredSummary();
        }
        String name = cachedDisplayName != null && !cachedDisplayName.isEmpty()
                ? cachedDisplayName
                : "Yandex";
        if (expiresAt > 0) {
            long remainingMs = expiresAt - System.currentTimeMillis();
            int daysRemaining = (int) Math.max(1, (remainingMs + 86_399_999L) / 86_400_000L);
            return YouTubeSettingsStrings.INSTANCE.revancedVotOauthSignedInExpires(name, daysRemaining);
        }
        return YouTubeSettingsStrings.INSTANCE.revancedVotOauthSignedInSummary(name);
    }

    private void showDialog() {
        if (isSignedIn()) {
            showAccountManagementDialog();
        } else {
            showAuthMethodDialog();
        }
    }

    //endregion

    //region Dialogs --------------------------------------------------------------------

    /**
     * Dialog shown when the user is NOT signed in.
     * Offers two options: "Sign in with Yandex" (WebView) or "Enter token manually".
     */
    private void showAuthMethodDialog() {

        CustomDialog.create(
                context,
                YouTubeSettingsStrings.INSTANCE.getRevancedVotOauthAuthMethodTitle(),
                YouTubeSettingsStrings.INSTANCE.getRevancedVotOauthAuthMethodMessage(),
                null,
                YouTubeSettingsStrings.INSTANCE.getRevancedVotOauthSignInButton(),
                () -> openWebViewAuth(context),
                () -> { /* Cancel — do nothing */ },
                YouTubeSettingsStrings.INSTANCE.getRevancedVotOauthEnterManuallyButton(),
                () -> showManualTokenDialog(context),
                false
        ).first.show();
    }

    /**
     * Dialog shown when the user IS signed in.
     * Shows account info and offers "Sign out" or "Use another token".
     */
    private void showAccountManagementDialog() {

        String displayName = cachedDisplayName != null
                ? cachedDisplayName
                : "Yandex";

        // Pass null as message — we add our own account layout below.
        Pair<Dialog, LinearLayout> pair = CustomDialog.create(
                context,
                YouTubeSettingsStrings.INSTANCE.getRevancedVotOauthAccountManagementTitle(),
                null,
                null,
                YouTubeSettingsStrings.INSTANCE.getRevancedSpoofVideoStreamsSignInAndroidVrDialogReset(),
                this::signOut,
                () -> { /* Cancel — do nothing */ },
                YouTubeSettingsStrings.INSTANCE.getRevancedVotOauthSwitchTokenButton(),
                this::showAuthMethodDialog,
                false
        );
        Dialog dialog = pair.first;
        LinearLayout mainLayout = pair.second;

        // Build horizontal account row: circular avatar (left) + display name (right)
        LinearLayout accountLayout = new LinearLayout(context);
        accountLayout.setOrientation(LinearLayout.HORIZONTAL);
        accountLayout.setGravity(Gravity.CENTER_VERTICAL);
        LinearLayout.LayoutParams accountParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT);
        accountParams.setMargins(0, Utils.dipToPixels(8), 0, Utils.dipToPixels(12));
        accountLayout.setLayoutParams(accountParams);

        boolean hasAvatar = cachedAvatarUrl != null && !cachedAvatarUrl.isEmpty();

        // Circular avatar on the left
        if (hasAvatar) {
            int avatarSize = Utils.dipToPixels(48);
            ImageView avatarView = new ImageView(context);
            avatarView.setLayoutParams(new LinearLayout.LayoutParams(avatarSize, avatarSize));
            avatarView.setOutlineProvider(new android.view.ViewOutlineProvider() {
                @Override
                public void getOutline(android.view.View view, android.graphics.Outline outline) {
                    int s = Math.min(view.getWidth(), view.getHeight());
                    outline.setOval(0, 0, s, s);
                }
            });
            avatarView.setClipToOutline(true);
            avatarView.setScaleType(ImageView.ScaleType.CENTER_CROP);

            if (cachedAvatarBitmap != null) {
                avatarView.setImageBitmap(cachedAvatarBitmap);
            } else {
                loadAvatarAsync(avatarView);
            }
            accountLayout.addView(avatarView);
        }

        // Display name on the right
        TextView nameView = new TextView(context);
        nameView.setText(displayName);
        nameView.setTextSize(16);
        nameView.setTextColor(BaseThemeUtils.getAppForegroundColor());
        LinearLayout.LayoutParams nameParams = hasAvatar
                ? new LinearLayout.LayoutParams(
                        0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
                : new LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT,
                        LinearLayout.LayoutParams.WRAP_CONTENT);
        if (hasAvatar) {
            nameParams.setMargins(Utils.dipToPixels(16), 0, 0, 0);
        }
        nameView.setLayoutParams(nameParams);
        accountLayout.addView(nameView);

        // Insert at position 1 (after title, before buttons)
        mainLayout.addView(accountLayout, 1);

        dialog.show();
    }

    /**
     * Shows the manual token entry dialog with an EditText.
     */
    private void showManualTokenDialog(Context context) {
        EditText editText = new EditText(context);
        editText.setInputType(InputType.TYPE_CLASS_TEXT);
        editText.setHint("y0_AgAAAAB...");
        // Pre-fill with current token if any
        String currentToken = VoiceOverTranslationYandexSettings.votOauthToken.getValue();
        if (!currentToken.isEmpty()) {
            editText.setText(currentToken);
            editText.setSelection(currentToken.length());
        }

        CustomDialog.create(
                context,
                YouTubeSettingsStrings.INSTANCE.getRevancedVotOauthEnterManuallyButton(),
                null,
                editText,
                null,
                () -> {
                    String token = editText.getText().toString().trim();
                    if (token.isEmpty()) {
                        return;
                    }
                    onTokenObtained(token, 0);
                },
                () -> { /* Cancel — do nothing */ },
                null,
                null,
                true
        ).first.show();
    }

    //endregion

    //region WebView OAuth flow ---------------------------------------------------------

    /**
     * Opens the fullscreen WebView dialog for the Yandex OAuth flow.
     */
    private void openWebViewAuth(Context context) {
        try {
            VotAuthWebViewDialog dialog = new VotAuthWebViewDialog(context,
                    new VotAuthWebViewDialog.OnTokenReceivedListener() {
                        @Override
                        public void onTokenReceived(@NonNull String token, long expiresIn) {
                            onTokenObtained(token, expiresIn);
                        }

                        @Override
                        public void onCancelled() {
                            Logger.printDebug(() -> "VotOAuthDialog: WebView auth cancelled");
                        }
                    });
            dialog.show();
        } catch (Exception e) {
            Logger.printException(() -> "VotOAuthDialog: failed to open WebView", e);
            Utils.showToastLong(YouTubeSettingsStrings.INSTANCE.getRevancedVotOauthNoNetwork());
        }
    }

    //endregion

    //region Token handling -------------------------------------------------------------

    /**
     * Called when a token is obtained (from WebView or manual entry).
     * Validates the token, loads profile info, saves it, and updates UI.
     */
    private void onTokenObtained(@NonNull String token, long expiresIn) {
        Utils.runOnBackgroundThread(() -> {
            // Validate the token first
            if (!VotApiClient.isValidOAuthToken(token)) {
                Utils.runOnMainThread(() -> Utils.showToastLong(YouTubeSettingsStrings.INSTANCE.getRevancedVotOauthInvalidToken()));
                return;
            }

            // Save the token
            VoiceOverTranslationYandexSettings.votOauthToken.setValue(token);

            // Save expiry timestamp
            if (expiresIn > 0) {
                long expiresAt = System.currentTimeMillis() + Math.max(0, expiresIn - 60) * 1000L;
                SettingValues.save(VoiceOverTranslationYandexSettings.votOauthTokenExpiresAt, expiresAt);
            } else {
                SettingValues.save(VoiceOverTranslationYandexSettings.votOauthTokenExpiresAt, 0L);
            }

            // Load profile info
            String displayName = fetchDisplayName(token);

            Utils.runOnMainThread(() -> cachedDisplayName = displayName);
        });
    }

    /**
     * Signs out: clears the token and cached profile, resets validation cache.
     */
    private void signOut() {
        VoiceOverTranslationYandexSettings.votOauthToken.setValue("");
        SettingValues.save(VoiceOverTranslationYandexSettings.votOauthTokenExpiresAt, 0L);
        VotApiClient.clearTokenValidationCache();
        cachedDisplayName = null;
        cachedAvatarUrl = null;
        cachedAvatarBitmap = null;
    }

    //endregion

    //region Profile loading ------------------------------------------------------------

    /**
     * Fetches the display name and avatar URL for a Yandex OAuth token.
     *
     * @param token valid OAuth token
     * @return display name, or {@code null} on failure
     */
    @Nullable
    private static String fetchDisplayName(@NonNull String token) {
        try {
            String url = "https://login.yandex.ru/info?format=json";
            HttpURLConnection conn = Requester.openHttpConnection(url);
            try {
                conn.setRequestMethod("GET");
                conn.setRequestProperty("Authorization", "OAuth " + token);
                conn.setConnectTimeout(CONNECT_TIMEOUT_MS);
                conn.setReadTimeout(READ_TIMEOUT_MS);

                int code = conn.getResponseCode();
                if (code != 200) {
                    Logger.printDebug(() -> "VotOAuthDialog: profile fetch returned HTTP " + code);
                    return null;
                }

                StringBuilder sb = new StringBuilder();
                try (BufferedReader reader = new BufferedReader(
                        new InputStreamReader(conn.getInputStream(), StandardCharsets.UTF_8))) {
                    String line;
                    while ((line = reader.readLine()) != null) {
                        sb.append(line);
                    }
                }

                JSONObject json = new JSONObject(sb.toString());

                // Parse avatar
                if (!json.optBoolean("is_avatar_empty", true)) {
                    String avatarId = json.optString("default_avatar_id", "");
                    if (!avatarId.isEmpty()) {
                        cachedAvatarUrl = "https://avatars.yandex.net/get-yapic/"
                                + avatarId + "/islands-200";
                    } else {
                        cachedAvatarUrl = null;
                    }
                } else {
                    cachedAvatarUrl = null;
                }

                String displayName = json.optString("login", "");
                if (displayName.isEmpty()) {
                    displayName = json.optString("display_name", "");
                }
                if (displayName.isEmpty()) {
                    displayName = json.optString("real_name", "");
                }
                final String finalDisplayName = displayName;
                final String finalAvatarUrl = cachedAvatarUrl;
                Logger.printDebug(() -> "VotOAuthDialog: fetched login="
                        + finalDisplayName + " avatar=" + finalAvatarUrl);
                return finalDisplayName;

            } finally {
                conn.disconnect();
            }
        } catch (Exception e) {
            Logger.printException(() -> "VotOAuthDialog: profile fetch failed", e);
            return null;
        }
    }

    /**
     * Loads the Yandex avatar bitmap from {@link #cachedAvatarUrl} on a background thread
     * and sets it on the given ImageView on the main thread.
     */
    private static void loadAvatarAsync(@NonNull ImageView avatarView) {
        final String avatarUrl = cachedAvatarUrl;
        if (avatarUrl == null || avatarUrl.isEmpty()) return;

        final WeakReference<ImageView> avatarRef = new WeakReference<>(avatarView);

        Utils.runOnBackgroundThread(() -> {
            try {
                URL url = new URL(avatarUrl);
                HttpURLConnection conn = Requester.openHttpConnection(url);
                try {
                    conn.setRequestMethod("GET");
                    conn.setConnectTimeout(CONNECT_TIMEOUT_MS);
                    conn.setReadTimeout(READ_TIMEOUT_MS);

                    if (conn.getResponseCode() != 200) return;

                    InputStream is = conn.getInputStream();
                    Bitmap bitmap = BitmapFactory.decodeStream(is);
                    is.close();

                    if (bitmap != null) {
                        cachedAvatarBitmap = bitmap;
                        Utils.runOnMainThread(() -> {
                            ImageView target = avatarRef.get();
                            if (target != null) {
                                target.setImageBitmap(bitmap);
                            }
                        });
                    }
                } finally {
                    conn.disconnect();
                }
            } catch (Exception e) {
                Logger.printDebug(() -> "VotOAuthDialog: avatar load failed: " + e.getMessage());
            }
        });
    }

    //endregion
}
