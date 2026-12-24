/*
 * Portions of this file are ported from Morphe:
 * Copyright 2026 Morphe.
 * https://github.com/MorpheApp/morphe-patches
 *
 * See the included NOTICE file for GPLv3 Section 7 terms that apply to Morphe contributions.
 *
 * Modified by lavinhoque33, 2026-10-13.
 */

package app.morphe.extension.youtube.patches.utils;

import app.morphe.extension.youtube.settings.PlayerButtonsSettings;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.InsetDrawable;
import android.graphics.drawable.LayerDrawable;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.ViewTreeObserver;
import android.widget.ImageView;

import androidx.annotation.Nullable;

import java.lang.ref.WeakReference;

import app.morphe.extension.shared.utils.Logger;
import app.morphe.extension.shared.utils.ResourceUtils;
import app.morphe.extension.shared.utils.Utils;
import app.morphe.extension.youtube.patches.player.MiniplayerPatch;
import app.morphe.extension.youtube.patches.player.PlayerPatch;
import app.morphe.extension.youtube.utils.ExtendedUtils;
import app.reseam.runtime.Export;

@SuppressWarnings("unused")
public class PlayerControlsPatch {

    public static WeakReference<ImageView> fullscreenButtonRef = new WeakReference<>(null);

    /** ConstantState of the fullscreen button background the opacity was last applied to. */
    @Nullable
    private static Drawable.ConstantState sourceButtonBackgroundSnapshot;

    /**
     * The app assigns the circle background after the view exists, so this re-checks on every
     * pre-draw pass and only does work when the drawable is actually replaced.
     */
    private static void styleSourceButtonBackground(View sourceButton) {
        Drawable background = sourceButton.getBackground();
        if (background == null) return;

        // A null state cannot be tracked, so fall through and rely on mutate() being idempotent.
        Drawable.ConstantState state = background.getConstantState();
        if (state != null && state == sourceButtonBackgroundSnapshot) return;

        Drawable styled = background;
        if (background instanceof InsetDrawable inset
                && sourceButton.getParent() instanceof ViewGroup container) {
            View row = container.findViewById(ResourceUtils.getIdIdentifier("revanced_overlay_buttons_scroll_view"));
            if (isOverlayButtonsRow(row)) {
                LayerDrawable circle = new LayerDrawable(new Drawable[]{inset.getDrawable()});
                int diameter = Utils.dipToPixels(36);
                circle.setLayerSize(0, diameter, diameter);
                circle.setLayerGravity(0, Gravity.CENTER);
                int horizontalOffset = sourceButton.getPaddingLeft() - sourceButton.getPaddingRight();
                int verticalOffset = sourceButton.getPaddingTop() - sourceButton.getPaddingBottom();
                circle.setLayerInset(0, Math.max(horizontalOffset, 0), Math.max(verticalOffset, 0),
                        Math.max(-horizontalOffset, 0), Math.max(-verticalOffset, 0));
                styled = circle;
            }
        }
        styled = PlayerPatch.applyControlButtonsBackgroundOpacity(styled);
        if (styled != background) {
            // Layer insets can supply drawable padding. Keep the native icon and touch slot.
            int left = sourceButton.getPaddingLeft();
            int top = sourceButton.getPaddingTop();
            int right = sourceButton.getPaddingRight();
            int bottom = sourceButton.getPaddingBottom();
            sourceButton.setBackground(styled);
            sourceButton.setPadding(left, top, right, bottom);
        }
        sourceButtonBackgroundSnapshot = styled.getConstantState();
    }

    private static boolean isOverlayButtonsRow(@Nullable View row) {
        return row != null && ("revanced_modern_overlay".equals(row.getTag())
                || "revanced_legacy_overlay".equals(row.getTag()));
    }

    /** The optional overlay mute button replaces YouTube's differently sized native control. */
    private static void hideNativeMuteButton(View fullscreenButton) {
        if (!(fullscreenButton.getParent() instanceof ViewGroup container)) return;
        View row = container.findViewById(ResourceUtils.getIdIdentifier("revanced_overlay_buttons_scroll_view"));
        if (!isOverlayButtonsRow(row)) return;

        int muteId = ResourceUtils.getIdIdentifier("mute_toggle_button");
        if (muteId == 0) return; // Not present on older YouTube versions.
        View muteButton = container.findViewById(muteId);
        if (muteButton != null && muteButton.getVisibility() != View.GONE) {
            muteButton.setVisibility(View.GONE);
        }
    }

    /**
     * Only the modern layout marks these views. Preserve their full content height and match
     * the native icon's center without copying its insets into the scrollable button row.
     */
    private static void centerModernOverlay(View fullscreenButton) {
        if (!(fullscreenButton.getParent() instanceof ViewGroup container)) return;

        float offset = (fullscreenButton.getPaddingTop() - fullscreenButton.getPaddingBottom()) / 2f;
        for (String name : new String[]{"revanced_overlay_buttons_scroll_view", "timestamps_container", "time_bar_chapter_title_container"}) {
            View view = container.findViewById(ResourceUtils.getIdIdentifier(name));
            if (view != null && "revanced_modern_overlay".equals(view.getTag())) {
                view.setTranslationY(offset);
            }
        }
    }

    /**
     * YouTube can re-anchor the legacy fullscreen control after inflation when spoofing an
     * older version. Keep its icon centered on the configured overlay row after each layout.
     */
    private static void centerLegacyFullscreenButton(View fullscreenButton) {
        if (!(fullscreenButton.getParent() instanceof ViewGroup container)) return;

        View row = container.findViewById(ResourceUtils.getIdIdentifier("revanced_overlay_buttons_scroll_view"));
        if (row == null || !"revanced_legacy_overlay".equals(row.getTag())) return;

        float rowCenter = row.getY() + row.getHeight() / 2f;
        float iconCenter = fullscreenButton.getTop() + (fullscreenButton.getHeight()
                + fullscreenButton.getPaddingTop() - fullscreenButton.getPaddingBottom()) / 2f;
        fullscreenButton.setTranslationY(rowCenter - iconCenter);
    }

    /**
     * Use one custom-button slot between icon centers, including the wider native fullscreen
     * slot. Translate the row as a unit so scrolling and internal button spacing stay intact.
     * When fullscreen is hidden, reclaim its slot even if the button remains offscreen for
     * draw callbacks, and align the row with the container's right content edge instead.
     */
    private static void spaceOverlayButtons(View fullscreenButton) {
        if (!(fullscreenButton.getParent() instanceof ViewGroup container)) return;

        float fullscreenCenter = fullscreenButton.getX() + (fullscreenButton.getWidth()
                + fullscreenButton.getPaddingLeft() - fullscreenButton.getPaddingRight()) / 2f;
        View row = container.findViewById(ResourceUtils.getIdIdentifier("revanced_overlay_buttons_scroll_view"));
        if (row != null && PlayerButtonsSettings.hidePlayerFullscreenButton.getValue()) {
            row.setTranslationX(container.getWidth() - container.getPaddingRight() - row.getRight());
            return;
        }
        if (row instanceof ViewGroup scroll && scroll.getChildCount() > 0
                && scroll.getChildAt(0) instanceof ViewGroup buttons) {
            for (int i = buttons.getChildCount() - 1; i >= 0; i--) {
                View button = buttons.getChildAt(i);
                if (button.getVisibility() == View.GONE || button.getWidth() == 0) continue;

                row.setTranslationX(fullscreenCenter - button.getWidth() / 2f - row.getRight());
                break;
            }
        }
    }

    @Export
    private static boolean fullscreenButtonVisibilityCallbacksExist() {
        return false; // Modified during patching if needed.
    }

    /**
     * Injection point.
     */
    @Export
    public static void setFullscreenCloseButton(ImageView imageButton) {
        fullscreenButtonRef = new WeakReference<>(imageButton);
        if (!ExtendedUtils.IS_21_29_OR_GREATER) {
            MiniplayerPatch.fixMinimalMiniplayerFullscreenButtonTint(imageButton);
        }
        Logger.printDebug(() -> "Fullscreen button set");

        imageButton.getViewTreeObserver().addOnPreDrawListener(() -> {
            try {
                styleSourceButtonBackground(imageButton);
                hideNativeMuteButton(imageButton);
                centerModernOverlay(imageButton);
                centerLegacyFullscreenButton(imageButton);
                spaceOverlayButtons(imageButton);
            } catch (Exception ex) {
                Logger.printDebug(() -> "Could not update fullscreen button styling", ex);
            }
            return true;
        });

        if (!fullscreenButtonVisibilityCallbacksExist()) {
            return;
        }

        // Add a global listener, since the protected method
        // View#onVisibilityChanged() does not have any call backs.
        imageButton.getViewTreeObserver().addOnGlobalLayoutListener(new ViewTreeObserver.OnGlobalLayoutListener() {
            int lastVisibility = View.VISIBLE;

            @Override
            public void onGlobalLayout() {
                try {
                    final int visibility = imageButton.getVisibility();
                    if (lastVisibility != visibility) {
                        lastVisibility = visibility;

                        Logger.printDebug(() -> "fullscreen button visibility: "
                                + (visibility == View.VISIBLE ? "VISIBLE" :
                                visibility == View.GONE ? "GONE" : "INVISIBLE"));

                        fullscreenButtonVisibilityChanged(visibility == View.VISIBLE);
                    }
                } catch (Exception ex) {
                    Logger.printDebug(() -> "OnGlobalLayoutListener failure", ex);
                }
            }
        });
    }

    // noinspection EmptyMethod
    @Export
    private static void fullscreenButtonVisibilityChanged(boolean isVisible) {
        // Code added during patching.
    }

    /**
     * Injection point.
     */
    @Export
    public static String getPlayerTopControlsLayoutResourceName(String original) {
        return "default";
    }

    /**
     * Injection point.
     */
    @Export
    public static boolean forcePlayerSeekbar(boolean original) {
        if (!original) {
            Logger.printDebug(() -> "Player seekbar feature flag is off");
        }
        return true;
    }

    // Ported from Morphe c3431a3 (#3649).
    /**
     * The value the app has for the new player overlays flag, before it is forced off.
     */
    private static volatile boolean newPlayerOverlaysOriginal;

    /**
     * Injection point.
     */
    @Export
    public static boolean disableNewPlayerOverlays(boolean original) {
        newPlayerOverlaysOriginal = original;
        return false;
    }

    /**
     * Injection point.
     * Called right after the flag is read, so the value is the one just stored.
     */
    @Export
    public static boolean getOriginalNewPlayerOverlays(boolean overridden) {
        return newPlayerOverlaysOriginal;
    }

    /**
     * Injection point for player feature flags that select the modern layout.
     *
     * <p>The setting is only exposed by the patch on supported YouTube versions, but keeping the
     * method safe on every version lets the same extension code be shared by all patched builds.</p>
     */
    public static boolean useModernPlayerLayout(boolean original) {
        return !restoreOldPlayerButtons() && original;
    }

    /** Injection point for modern top-control layout feature flags. */
    @Export
    public static boolean useModernPlayerTopControls(boolean original) {
        return !restoreOldPlayerButtons() && original;
    }

    /** Injection point for layout flags that are incompatible with the old player controls. */
    @Export
    public static boolean allowModernPlayerLayoutFlags(boolean original) {
        return !restoreOldPlayerButtons() && original;
    }

    /**
     * Injection point for feature flags selecting YouTube's alternate bottom-controls layout.
     *
     * <p>The alternate layout is required for bold player controls. When bold icons are disabled,
     * or the user explicitly requests the old player buttons, keep the legacy layout.</p>
     */
    @Export
    public static boolean usePlayerBottomControlsExploderLayout(boolean original) {
        return !restoreOldPlayerButtons();
    }

    @SuppressWarnings("BooleanMethodIsAlwaysInverted")
    private static boolean restoreOldPlayerButtons() {
        return PlayerButtonsSettings.restoreOldPlayerButtons.getValue()
                || !ExtendedUtils.IS_20_31_OR_GREATER
                || ExtendedUtils.isSpoofingToLessThan("20.31.00");
    }
}
