/*
 * Copyright 2026 Morphe.
 * Copyright (C) 2026 lavinhoque33
 * https://github.com/MorpheApp/morphe-patches/pull/5107
 * https://github.com/MorpheApp/morphe-patches/pull/5123
 * https://github.com/MorpheApp/morphe-patches/pull/5128
 * https://github.com/MorpheApp/morphe-patches/pull/5130
 *
 * See the included NOTICE file for GPLv3 Section 7 terms that apply to this code.
 * Licensed under the GNU General Public License v3.0.
 * Modified by lavinhoque33, 2026-11-25.
 * Modified by lavinhoque33, 2026-11-29.
 * Modified by lavinhoque33, 2026-11-30.
 * Modified by lavinhoque33, 2026-12-01.
 * Modified by lavinhoque33, 2026-12-05.
 */

package app.morphe.extension.shared.patches.glassmenus;

import app.morphe.extension.shared.settings.GlassMenusSettings;
import app.reseam.runtime.Export;

import android.app.Activity;
import android.app.Dialog;
import android.content.Context;
import android.content.res.Configuration;
import android.graphics.Color;
import android.graphics.drawable.Drawable;
import android.os.Build;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.view.WindowManager;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ListPopupWindow;
import android.widget.PopupWindow;

import androidx.annotation.ChecksSdkIntAtLeast;
import androidx.annotation.ColorInt;
import androidx.annotation.Nullable;
import androidx.annotation.RequiresApi;

import java.util.WeakHashMap;

import app.morphe.extension.shared.utils.Logger;
import app.morphe.extension.shared.utils.Utils;

/** Glass menus for YouTube and YouTube Music. Unhooked surfaces keep the stock presentation. */
@SuppressWarnings("unused")
public final class GlassMenusPatch {
    @Nullable private static WeakHashMap<View, Boolean> landscapePlayerSheetRoots;
    private static final WeakHashMap<View, Boolean> preservedBackgrounds = new WeakHashMap<>();

    /** Keeps an extension-owned control's fill from being mistaken for a glass panel background. */
    public static void preserveBackground(View view) {
        preservedBackgrounds.put(view, Boolean.TRUE);
    }

    static boolean isBackgroundPreserved(View view) {
        return preservedBackgrounds.containsKey(view);
    }

    @Export
    public static boolean isPatchIncluded() {
        return false; // Modified during patching.
    }


    @ChecksSdkIntAtLeast(api = Build.VERSION_CODES.S)
    @Export
    public static boolean isSupported() { return Build.VERSION.SDK_INT >= Build.VERSION_CODES.S; }

    @ChecksSdkIntAtLeast(api = Build.VERSION_CODES.S)
    static boolean isEnabled() {
        return Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && GlassMenusSettings.glassMenus.getValue();
    }

    /** True when this build has glass menus and the user turned them on, so menus show glass, not a solid fill. */
    @Export
    public static boolean isActive() {
        return isPatchIncluded() && isEnabled();
    }

    public static boolean isSnackbarEnabled() { return isActive() && GlassMenusSettings.glassSnackbars.getValue(); }

    @Export
    public static void onSnackbar(@Nullable View snackbar) {
        if (snackbar == null || !isSnackbarEnabled()) return;
        GlassSurface.apply(snackbar, snackbar, null, null, GlassSurface.Shape.SNACKBAR, false);
    }

    @Export
    public static void onBottomSheetStarting(@Nullable Dialog dialog) {
        if (dialog == null || !isEnabled()) return;

        attachBottomSheet(dialog, true);
    }

    @Export
    public static void onBottomSheetDialog(@Nullable Dialog dialog) {
        if (dialog == null || !isEnabled()) return;

        attachBottomSheet(dialog, false);
    }

    /**
     * Receives the returned view of YouTube's shared sheet fragment base, which the player's Gear, Quality,
     * Playback speed and Captions sheets all extend. Only a landscape root with the stock rounded inner panel
     * is marked; the outer Material host keeps its own background.
     */
    @Export
    public static void markLandscapePlayerSheetView(@Nullable View root) {
        if (root == null || !isEnabled() || !isLandscape(root)) return;
        View panel = sheetFill(root);
        if (panel == null || Color.alpha(SolidColors.colorOf(panel.getBackground())) < 0xF0) return;

        if (landscapePlayerSheetRoots == null) landscapePlayerSheetRoots = new WeakHashMap<>();
        landscapePlayerSheetRoots.put(root, Boolean.TRUE);
    }

    @Nullable
    static View landscapePlayerSheetPanel(View sheetHost) {
        if (landscapePlayerSheetRoots == null || !(sheetHost instanceof ViewGroup host)
                || host.getChildCount() != 1) return null;

        View root = host.getChildAt(0);
        return landscapePlayerSheetRoots.containsKey(root) && isLandscape(root) ? sheetFill(root) : null;
    }

    @Nullable
    private static View sheetFill(View root) {
        if (!(root instanceof FrameLayout frame) || frame.getChildCount() != 1) return null;

        // The stock fragment puts the rounded fill and grip in this inner column. The outer
        // Material host is a touch/layout container and must retain its own background.
        View panel = frame.getChildAt(0);
        return panel instanceof LinearLayout && panel.getClipToOutline() ? panel : null;
    }

    /**
     * True for the rounded inner column of a landscape player sheet: the stock fragment builds one, and an Elements
     * sheet builds a new one each time its content is replaced.
     */
    static boolean isLandscapePlayerSheetColumn(View view) {
        return isLandscape(view) && view instanceof LinearLayout && view.getClipToOutline()
                && Color.alpha(SolidColors.colorOf(view.getBackground())) >= 0xF0;
    }

    private static boolean isLandscape(View view) {
        return view.getResources().getConfiguration().orientation == Configuration.ORIENTATION_LANDSCAPE;
    }

    @RequiresApi(Build.VERSION_CODES.S)
    private static void attachBottomSheet(Dialog dialog, boolean beforeShow) {
        try {
            Window window = dialog.getWindow();
            if (window == null) return;

            View decor = window.peekDecorView();
            if (decor == null) return;

            View panelHost = findView(decor, "design_bottom_sheet");
            if (panelHost != null) {
                View playerPanel = landscapePlayerSheetPanel(panelHost);
                if (playerPanel == null) {
                    GlassSurface.apply(panelHost, panelHost, window, dialog.getOwnerActivity(),
                            GlassSurface.Shape.BOTTOM_SHEET, beforeShow);
                } else {
                    GlassSurface.apply(playerPanel, playerPanel, window, dialog.getOwnerActivity(),
                            GlassSurface.Shape.LANDSCAPE_PLAYER, beforeShow);
                }
            }
        } catch (RuntimeException ex) {
            Logger.printException(() -> "Could not attach glass bottom sheet", ex);
        }
    }

    @Export
    public static void onDialogBeforeShow(@Nullable Dialog dialog) {
        if (dialog == null || !isEnabled()) return;

        attachWindowPanel(dialog, true);
    }

    @Export
    public static void onDialogShown(@Nullable Dialog dialog) {
        if (dialog == null || !isEnabled()) return;

        attachWindowPanel(dialog, false);
    }

    @RequiresApi(Build.VERSION_CODES.S)
    private static void attachWindowPanel(Dialog dialog, boolean beforeShow) {
        try {
            Window window = dialog.getWindow();
            if (window == null) return;

            View decor = window.peekDecorView();
            if (decor == null || findView(decor, "design_bottom_sheet") != null) return;

            // Late-configured fragments (including Quality) keep stock dim. Observe their final
            // synchronous layout at the first traversal, without posting past the draw.
            if (beforeShow && !isConfiguredWindowPanel(window, decor)) {
                return;
            }
            GlassSurface.apply(decor, decor, window, dialog.getOwnerActivity(),
                    GlassSurface.Shape.WINDOW_PANEL, beforeShow);
        } catch (RuntimeException ex) {
            Logger.printException(() -> "Could not attach glass dialog panel", ex);
        }
    }

    @RequiresApi(Build.VERSION_CODES.S)
    private static boolean isConfiguredWindowPanel(Window window, View decor) {
        WindowManager.LayoutParams attributes = window.getAttributes();
        if (attributes.height != WindowManager.LayoutParams.WRAP_CONTENT
                || (attributes.gravity & Gravity.VERTICAL_GRAVITY_MASK) != Gravity.BOTTOM) return false;

        return GlassSurface.isThemeMenuColor(decor.getContext(), SolidColors.colorOf(decor.getBackground()));
    }

    @Export
    public static void onSlideDialog(@Nullable Dialog dialog, @Nullable View panel, Context context) {
        if (dialog == null || panel == null || !isEnabled()) return;

        try {
            Window window = dialog.getWindow();
            if (window == null) return;

            Activity owner = dialog.getOwnerActivity();
            if (owner == null) owner = BlurRegion.contextActivity(context);

            GlassSurface.apply(panel, panel, window, owner, GlassSurface.Shape.ROUNDED, true);
        } catch (RuntimeException ex) {
            Logger.printException(() -> "Could not attach glass slide dialog", ex);
        }
    }

    /**
     * The RVX no-theme speed list is a centered AlertDialog whose rounded fill is on its content root.
     * Called right after show, before the first traversal draws.
     */
    @Export
    public static void onAlertDialog(@Nullable Dialog dialog) {
        if (dialog == null || !isEnabled()) return;

        try {
            Window window = dialog.getWindow();
            View panel = window == null ? null : alertDialogPanel(window);
            if (panel == null) return;

            Activity owner = BlurRegion.contextActivity(dialog.getContext());
            GlassSurface.apply(panel, panel, window, owner, GlassSurface.Shape.ROUNDED, false);
        } catch (RuntimeException ex) {
            Logger.printException(() -> "Could not attach glass alert dialog", ex);
        }
    }

    @Nullable
    static View alertDialogPanel(Window window) {
        View decor = window.peekDecorView();
        if (decor == null || !(decor.findViewById(android.R.id.content) instanceof ViewGroup content)
                || content.getChildCount() != 1) return null;

        View panel = content.getChildAt(0);
        return Color.alpha(SolidColors.colorOf(panel.getBackground())) >= 0xF0 ? panel : null;
    }

    @Export
    public static void onPopupWindow(@Nullable PopupWindow popup) {
        attachPopupWindow(popup, false);
    }

    /**
     * Injection point (YouTube only): the popup window of a menu that is known to be one, such as the Sort menu of
     * the comments, after it is shown. Its fill can be the popup color of the platform instead of a color that the
     * app gives to its menus.
     */
    @Export
    public static void onMenuPopupWindow(@Nullable PopupWindow popup) {
        attachPopupWindow(popup, true);
    }

    private static void attachPopupWindow(@Nullable PopupWindow popup, boolean knownMenu) {
        if (popup == null || !isEnabled() || !popup.isShowing()) return;

        try {
            View content = popup.getContentView();
            if (content != null) {
                // The popup is shown, so the framework wrapper exists, but the first traversal has not drawn.
                View panel = knownMenu
                        ? GlassSurface.findMenuPopupPanel(content) : GlassSurface.findPopupPanel(content);
                if (panel != null) GlassSurface.apply(panel, panel, null, null, GlassSurface.Shape.POPUP, false);
            }
        } catch (RuntimeException ex) {
            Logger.printException(() -> "Could not attach glass popup", ex);
        }
    }

    /**
     * Injection point (YouTube only): a menu shown as a list popup, such as the dropdown of the Shorts header,
     * after it is shown. Its list is created when it is shown.
     */
    @Export
    public static void onListPopupWindow(@Nullable ListPopupWindow popup) {
        if (popup == null || !isEnabled() || !popup.isShowing()) return;

        try {
            View list = popup.getListView();
            // Never the rows of the list: a dropdown of one row would take that row for its panel.
            View panel = list == null ? null : GlassSurface.findListPopupPanel(list);
            if (panel != null) GlassSurface.apply(panel, panel, null, null, GlassSurface.Shape.POPUP, false);
        } catch (RuntimeException ex) {
            Logger.printException(() -> "Could not attach glass list popup", ex);
        }
    }

    @Export
    public static void onAddToPlaylistView(@Nullable View root) {
        if (root == null || !isEnabled()) return;

        try {
            View list = findView(root, "list");
            if (list != null) {
                GlassSurface.apply(list, root, null, null, GlassSurface.Shape.PLAYLIST_LIST, false);
            }

            View closeBar = findView(root, "add_to_playlist_bottom_sheet_close_button");
            if (closeBar != null && closeBar != list) {
                GlassSurface.apply(closeBar, root, null, null, GlassSurface.Shape.FLAT, false);
            }
        } catch (RuntimeException ex) {
            Logger.printException(() -> "Could not attach glass playlist sheet", ex);
        }
    }

    @Export
    public static void onLithoBackgroundColor(Drawable drawable, @ColorInt int color) {
        if (!isSupported()) return;

        try {
            LithoFills.onColor(drawable, color);
        } catch (RuntimeException ex) {
            Logger.printException(() -> "Could not identify a Litho glass menu fill", ex);
        }
    }

    @Nullable
    private static View findView(View root, String name) {
        int id = Utils.getResourceIdentifier(root.getContext(), name, "id");
        return id == 0 ? null : root.findViewById(id);
    }

    @Export
    public static void onWrappedDrawable(Drawable wrapper, @Nullable Drawable wrapped) {
        if (wrapped != null && isSupported()) LithoFills.onWrapped(wrapped, wrapper);
    }

    @Export
    public static void onProgressDialogShown(@Nullable Dialog dialog) {
        if (dialog == null || !isEnabled()) return;
        try {
            Window window = dialog.getWindow();
            View decor = window == null ? null : window.peekDecorView();
            if (decor == null || window.getAttributes().height != WindowManager.LayoutParams.WRAP_CONTENT
                    || Color.alpha(SolidColors.colorOf(decor.getBackground())) < 0xF0) return;
            GlassSurface.apply(decor, decor, window, dialog.getOwnerActivity(),
                    GlassSurface.Shape.PROGRESS_WINDOW, false);
        } catch (RuntimeException ex) {
            Logger.printException(() -> "Could not attach glass progress dialog", ex);
        }
    }

    private GlassMenusPatch() {
    }
}
