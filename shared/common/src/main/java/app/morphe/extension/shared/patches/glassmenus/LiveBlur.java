/*
 * Copyright 2026 Morphe.
 * Copyright (C) 2026 lavinhoque33
 * https://github.com/MorpheApp/morphe-patches/pull/5107
 *
 * See the included NOTICE file for GPLv3 Section 7 terms that apply to this code.
 * Licensed under the GNU General Public License v3.0.
 * Written by lavinhoque33, 2026-12-05.
 */

package app.morphe.extension.shared.patches.glassmenus;

import android.annotation.SuppressLint;
import android.graphics.drawable.Drawable;
import android.os.Build;
import android.view.View;

import androidx.annotation.Nullable;
import androidx.annotation.RequiresApi;

import org.lsposed.hiddenapibypass.HiddenApiBypass;

import java.lang.reflect.Method;

import app.morphe.extension.shared.utils.Logger;

/**
 * The compositor's own background blur of Android 12 and later, within the bounds of one panel and with rounded
 * corners. It is the drawable that the system uses for the blur of its own panels: drawn as part of a view, it
 * blurs every layer behind the window of that view, in real time and with no copy of the screen, so a video that
 * plays behind a menu is blurred as it plays. The window of the view creates it
 * ({@code ViewRootImpl.createBackgroundBlurDrawable()}), which is not a public API, so its members are reached
 * through reflection after {@link HiddenApiBypass} has exempted them from the hidden API restrictions. When any
 * of that is unavailable, {@link #create} returns null and the caller blurs a snapshot itself.
 * <p>
 * A drawable belongs to the window that created it, and it only blurs behind that window, never the window's own
 * content, so it serves panels in their own window (a dialog, a sheet, a popup), not the ones inside the window
 * of the app.
 * <p>
 * Samsung devices report the cross-window blur of Android as off, but blur behind this drawable with the window
 * blur of One UI. {@link #isSamsungWindowBlurSupported()} reads the flag that the framework of One UI sets for it.
 */
@RequiresApi(Build.VERSION_CODES.S)
final class LiveBlur {
    private static final String VIEW_ROOT_IMPL = "android.view.ViewRootImpl";
    private static final String BLUR_DRAWABLE_CLASS = "Lcom/android/internal/graphics/drawable/BackgroundBlurDrawable;";
    private static final String CREATE_DRAWABLE = "Landroid/view/ViewRootImpl;->createBackgroundBlurDrawable";
    private static final String SAMSUNG_CORE_RUNE = "com.samsung.android.rune.CoreRune";

    private static volatile boolean initialized;
    private static boolean samsungWindowBlur;
    @Nullable private static Class<?> viewRootClass;
    @Nullable private static Method createDrawable;
    @Nullable private static Method setBlurRadius;
    /** The four corners, from Android 13. Android 12 has a single radius for all of them. */
    @Nullable private static Method setFourCornerRadii;
    @Nullable private static Method setSingleCornerRadius;

    /** True when the platform's blur drawable can be created on this device. */
    static boolean isAvailable() {
        initialize();
        return createDrawable != null;
    }

    static boolean isSamsungWindowBlurSupported() {
        initialize();
        return samsungWindowBlur;
    }

    /**
     * @param view a view that is attached to the window that the blur is drawn in
     * @return a drawable that blurs behind the window within its bounds, or null if that is not available
     */
    @Nullable
    static Drawable create(View view) {
        initialize();
        Method create = createDrawable;
        if (create == null || viewRootClass == null) return null;

        // The root view of a window is a child of the window's ViewRootImpl.
        Object viewRoot = view.getRootView().getParent();
        if (viewRoot == null || !viewRootClass.isInstance(viewRoot)) return null;

        try {
            Object blur = create.invoke(viewRoot);
            if (!(blur instanceof Drawable drawable)) return null;

            return bindMethods(drawable) ? drawable : null;
        } catch (ReflectiveOperationException | RuntimeException ex) {
            Logger.printException(() -> "Could not create the background blur", ex);
            return null;
        }
    }

    static void setBlurRadius(Drawable blur, int radius) {
        Method method = setBlurRadius;
        if (method == null) return;

        try {
            method.invoke(blur, radius);
        } catch (ReflectiveOperationException | RuntimeException ex) {
            Logger.printException(() -> "Could not set the background blur radius", ex);
        }
    }

    /** Round the top corners by {@code top} and the bottom corners by {@code bottom}, in pixels. */
    static void setCornerRadii(Drawable blur, float top, float bottom) {
        try {
            if (setFourCornerRadii != null) {
                setFourCornerRadii.invoke(blur, top, top, bottom, bottom);
            } else if (setSingleCornerRadius != null) {
                // A sheet at the bottom of the screen has square bottom corners, and so cannot use one radius.
                setSingleCornerRadius.invoke(blur, top);
            }
        } catch (ReflectiveOperationException | RuntimeException ex) {
            Logger.printException(() -> "Could not set the background blur corners", ex);
        }
    }

    /**
     * Looks up the methods of the drawable's class once. A class without a blur radius cannot blur, so that is a
     * device without the blur drawable.
     */
    private static boolean bindMethods(Drawable drawable) {
        if (setBlurRadius != null) return true;

        Class<?> type = drawable.getClass();
        try {
            Method radius = type.getMethod("setBlurRadius", int.class);
            try {
                setFourCornerRadii = type.getMethod("setCornerRadius", float.class, float.class, float.class,
                        float.class);
            } catch (NoSuchMethodException ex) {
                setSingleCornerRadius = type.getMethod("setCornerRadius", float.class);
            }
            setBlurRadius = radius;
            return true;
        } catch (NoSuchMethodException ex) {
            Logger.printInfo(() -> "Live background blur is not available: " + type.getName() + " lacks " + ex);
            createDrawable = null;
            return false;
        }
    }

    private static void initialize() {
        if (!initialized) initializeOnce();
    }

    @SuppressLint({"DiscouragedPrivateApi", "BlockedPrivateApi", "PrivateApi"})
    private static synchronized void initializeOnce() {
        if (initialized) return;

        try {
            // The exemption of the class covers the methods that are called on the drawable it creates.
            HiddenApiBypass.addHiddenApiExemptions(CREATE_DRAWABLE, BLUR_DRAWABLE_CLASS);
            viewRootClass = Class.forName(VIEW_ROOT_IMPL);
            createDrawable = viewRootClass.getDeclaredMethod("createBackgroundBlurDrawable");
        } catch (Throwable ex) {
            Logger.printInfo(() -> "Live background blur is not available: " + ex);
            viewRootClass = null;
            createDrawable = null;
        }

        try {
            Class<?> coreRune = Class.forName(SAMSUNG_CORE_RUNE);
            HiddenApiBypass.addHiddenApiExemptions("L" + SAMSUNG_CORE_RUNE.replace('.', '/') + ";");
            samsungWindowBlur = coreRune.getField("FW_WINDOW_BLUR_SUPPORTED").getBoolean(null);
        } catch (ClassNotFoundException ex) {
            Logger.printDebug(() -> "Not a Samsung device");
        } catch (Throwable ex) {
            Logger.printException(() -> "Samsung window blur support is not known", ex);
        }

        Logger.printDebug(() -> "Glass live blur: available=" + (createDrawable != null)
                + ", samsungWindowBlur=" + samsungWindowBlur + ", sdk=" + Build.VERSION.SDK_INT);
        // Set last, so that a thread that sees it also sees the methods.
        initialized = true;
    }

    private LiveBlur() {
    }
}
