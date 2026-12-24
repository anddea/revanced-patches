/*
 * Copyright (C) 2026 anddea
 *
 * This file is part of the revanced-patches project:
 * https://github.com/anddea/revanced-patches
 *
 * Original author(s):
 * - anddea (https://github.com/anddea)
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

package app.morphe.extension.youtube.patches.theme;

import app.morphe.extension.shared.settings.YouTubeSharedSettings;
import app.morphe.extension.youtube.settings.GeneralSettings;
import app.morphe.extension.shared.settings.SettingValues;
import android.annotation.SuppressLint;
import android.app.Activity;
import android.content.Context;
import android.content.res.ColorStateList;
import android.content.res.Configuration;
import android.content.res.Resources;
import android.content.res.loader.ResourcesLoader;
import android.content.res.loader.ResourcesProvider;
import android.graphics.Color;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.os.Build;
import android.os.ParcelFileDescriptor;
import android.util.Base64;
import android.view.View;
import android.view.ViewStub;
import android.view.ViewTreeObserver;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.annotation.RequiresApi;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.util.zip.GZIPInputStream;

import app.morphe.extension.shared.patches.CustomBrandingPatch;
import app.morphe.extension.shared.utils.BaseThemeUtils;
import app.morphe.extension.shared.utils.Logger;
import app.morphe.extension.shared.utils.ResourceType;
import app.morphe.extension.shared.utils.ResourceUtils;
import app.morphe.extension.shared.utils.Utils;
import app.reseam.runtime.Export;

@SuppressWarnings({"unused", "deprecation"})
public final class ThemePatch {
    public static final String DEFAULT_DARK_THEME = "stock";
    public static final String DEFAULT_DARK_THEME_CUSTOM_COLOR = "#FF000000";
    public static final String DEFAULT_LIGHT_THEME_CUSTOM_COLOR = "#FFFFFFFF";
    public static final String DEFAULT_NOTIFICATION_DOT_COLOR = "#FFFF0000";

    /** Controls how YouTube's status-bar fallback color is resolved. */
    public enum StatusBarTranslucency {
        /** Keeps YouTube's original status-bar behavior. */
        DEFAULT,
        /** Uses the selected app color without transparency. */
        OPAQUE,
        /** Removes the status-bar color completely. */
        TRANSPARENT
    }

    private static final String RUNTIME_LIGHT_THEME_COLOR = "revanced_runtime_light_theme_color";
    private static final String PATCH_OPTION_DARK_THEME_COLOR = "revanced_patch_option_dark_theme_color";
    private static final String PATCH_OPTION_LIGHT_THEME_COLOR = "revanced_patch_option_light_theme_color";
    private static final String SPLASH_THEME_DARK_PREFIX = "revanced_theme_splash_dark_";
    private static final String SPLASH_THEME_LIGHT_PREFIX = "revanced_theme_splash_light_";
    private static final String SPLASH_THEME_NO_ICON_SUFFIX = "_no_icon";
    private static final int PRECOMPILED_THEME_MCC = 801;
    private static final int RUNTIME_THEME_MCC = 802;
    private static final int RUNTIME_THEME_CHANGE_FOREGROUND_MNC = 1;
    private static final int RUNTIME_THEME_DARK_BACKGROUND_MNC = 2;
    private static final int RUNTIME_THEME_LIGHT_BACKGROUND_MNC = 3;
    private static final String[] PRECOMPILED_DARK_THEME_KEYS = {
            "stock", "amoled_black", "material_you_neutral", "material_you_primary",
            "material_you_secondary", "material_you_tertiary", "modern_youtube",
            "classic_youtube", "catppuccin_mocha", "dark_pink", "dark_blue", "dark_green",
            "dark_yellow", "dark_orange", "dark_red", "patch_option",
    };
    private static final String[] PRECOMPILED_LIGHT_THEME_KEYS = {
            "white", "material_you_neutral", "material_you_primary", "material_you_secondary",
            "material_you_tertiary", "catppuccin_latte", "light_pink", "light_blue",
            "light_green", "light_yellow", "light_orange", "light_red", "pale_blue",
            "pale_green", "pale_yellow", "patch_option",
    };
    /** Offset between the full, dark-background-only, and light-background-only variants. */
    private static final int PRECOMPILED_THEME_PAIR_COUNT =
            PRECOMPILED_DARK_THEME_KEYS.length * PRECOMPILED_LIGHT_THEME_KEYS.length;
    private static final int STOCK_DARK_THEME_MAIN_COLOR_INDEX = 5;
    private static final int[] STOCK_DARK_THEME_COLORS = {
            0xFF282828, 0xFF212121, 0xF2212121, 0xFA212121, 0xFF181818,
            0xFF0F0F0F, 0xFF030303, 0xFF131313, 0xFF303030,
            0xFF000000, 0xFF424242, 0xFF212121, 0x99282828, 0xCC000000,
            0x99000000,
            // Mainstage base, raised and menu surfaces keep their stock shades.
            0xFF141416, 0xFF2D2D31, 0xFF2A2A2D,
    };
    private static final int STOCK_DARK_THEME_STATUS_BAR_COLOR_INDEX = 7;

    /**
     * Applies both palettes before YouTube inflates its first layout, then persists the next
     * starting-window theme after the host reports its forced appearance. Android 8–10 select
     * precompiled resource configurations, while Android 11+ replaces the stable resources.
     */
    @Export(name = "setActivityTheme")
    public static void setTheme(Activity activity) {
        setTheme((Context) activity);
        persistSplashScreenThemeWhenResolved(activity);
    }

    /**
     * Installs the resource overlay from Application.onCreate. The overlay is ready before the
     * Activity inflates its first layout; Android 12+ may already have created the starting window,
     * so the Activity overload also selects a stable splash theme with the chosen preset color.
     */
    @Export
    public static void setTheme(Context context) {
        BaseThemeUtils.setChangeForegroundColor(GeneralSettings.themeColorChangeForeground.getValue());

        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.R) {
            try {
                PrecompiledResourcePalette.install(context);
            } catch (Exception ex) {
                Logger.printException(() -> "Failed to apply precompiled YouTube theme", ex);
            }
            return;
        }

        try {
            int[] darkColors = getSelectedDarkColors(context);
            int lightColor = getSelectedLightColor(context);
            int lightOpacity70Color = getSelectedLightColorWithOpacity70(context);
            BaseThemeUtils.setThemeDarkColor(darkColors[STOCK_DARK_THEME_MAIN_COLOR_INDEX]);
            BaseThemeUtils.setThemeLightColor(lightColor);
            RuntimeResourceOverlay.install(context, darkColors, lightColor, lightOpacity70Color);
        } catch (Exception ex) {
            Logger.printException(() -> "Failed to install runtime YouTube theme", ex);
        }
    }

    /**
     * Restores the synthetic resource qualifiers after Android replaces the Activity configuration.
     * Select the existing overlay on Android 11+ instead of rebuilding its resource table.
     */
    @Export
    public static void onConfigurationChanged(Context context) {
        try {
            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.R) {
                PrecompiledResourcePalette.install(context);
            } else {
                RuntimeResourceOverlay.select(context);
            }
        } catch (Exception ex) {
            Logger.printException(() -> "Failed to restore YouTube theme after configuration change", ex);
        }
    }

    /**
     * Applies the selected palette to the separate Activity used by RVX settings. Runtime resource
     * loaders belong to a Resources instance, so a settings Activity created after YouTube's main
     * Activity must receive the loader before its theme and views are inflated.
     */
    public static void applyToSettingsActivity(Activity activity) {
        if (ResourceUtils.getIdentifier(RUNTIME_LIGHT_THEME_COLOR, ResourceType.COLOR, activity) == 0) {
            // The Theme patch was not included, so the runtime resource does not exist.
            return;
        }
        setTheme((Context) activity);
    }

    /**
     * Selects the palette for YouTube's resolved appearance. YouTube can force light or dark mode
     * independently of Android's night configuration, so resource foregrounds must follow the
     * host theme result instead of a {@code night} qualifier.
     *
     * @param value YouTube's resolved light/dark appearance enum.
     */
    @Export
    public static void onAppThemeResolved(Enum<?> value) {
        BaseThemeUtils.updateLightDarkModeStatus(value);
        final boolean dark = BaseThemeUtils.isDarkModeEnabled();
        if (GeneralSettings.themeLastUsedDarkMode.getValue() != dark) {
            GeneralSettings.themeLastUsedDarkMode.setValue(dark);
        }
        Context context = Utils.getContext();
        if (context == null) return;

        try {
            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.R) {
                PrecompiledResourcePalette.install(context);
            } else {
                RuntimeResourceOverlay.select(context);
            }
        } catch (Exception ex) {
            Logger.printException(() -> "Failed to select resolved YouTube theme", ex);
        }
    }

    /**
     * Persists the selected preset as Android's starting-window theme for the next launch. The
     * style contains a concrete color because Android resolves it outside the app process, before
     * the runtime resource overlay exists. The API 31 reference is isolated so this class remains
     * loadable on older Android versions.
     */
    private static void persistSplashScreenThemeWhenResolved(Activity activity) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) {
            return;
        }

        // Android draws the current starting window before the process begins. Persist the next
        // one only after YouTube reports its forced appearance, which may differ from device mode.
        View decor = activity.getWindow().getDecorView();
        decor.post(new Runnable() {
            private int remainingFrames = 120;

            @Override
            public void run() {
                if (activity.isFinishing() || activity.isDestroyed()) return;
                if (BaseThemeUtils.isAppThemeResolved()) {
                    applySplashScreenTheme(activity);
                } else if (--remainingFrames > 0) {
                    decor.postOnAnimation(this);
                }
            }
        });
    }

    private static void applySplashScreenTheme(Activity activity) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return;
        if (CustomBrandingPatch.isSystemSplashEnabled(activity)) {
            CustomBrandingPatch.updateSystemSplashTheme(activity);
            return;
        }

        try {
            final boolean dark = BaseThemeUtils.isDarkModeEnabled();
            final String themePrefix = dark
                    ? SPLASH_THEME_DARK_PREFIX
                    : SPLASH_THEME_LIGHT_PREFIX;
            final String fallbackTheme = dark ? "stock" : "white";
            final String selectedTheme = dark
                    ? GeneralSettings.darkTheme.getValue()
                    : GeneralSettings.lightTheme.getValue();
            final boolean hideSplashIcon = GeneralSettings.disableSystemSplash.getValue()
                    || isSplashAnimationDisabled()
                    || !"original".equals(YouTubeSharedSettings.customBrandingIcon.getValue());
            final String splashIconSuffix = hideSplashIcon
                    ? SPLASH_THEME_NO_ICON_SUFFIX
                    : "";
            String themeName = themePrefix + selectedTheme + splashIconSuffix;
            int themeId = ResourceUtils.getIdentifier(themeName, ResourceType.STYLE, activity);
            if (themeId == 0) {
                themeName = themePrefix + fallbackTheme + splashIconSuffix;
                themeId = ResourceUtils.getIdentifier(themeName, ResourceType.STYLE, activity);
            }
            if (themeId == 0) {
                final String missingThemeName = themeName;
                Logger.printDebug(() -> "Splash theme not found: " + missingThemeName);
                return;
            }
            SplashScreenBridge.apply(activity, themeId);
        } catch (Exception ex) {
            Logger.printException(() -> "Failed to apply selected splash theme", ex);
        }
    }

    /** Keeps Android 12 splash-screen classes out of the verifier path on older devices. */
    @RequiresApi(api = Build.VERSION_CODES.S)
    private static final class SplashScreenBridge {
        private SplashScreenBridge() {
        }

        private static void apply(Activity activity, int themeId) {
            activity.getSplashScreen().setSplashScreenTheme(themeId);
        }
    }

    /** Returns whether YouTube's original dark resource palette should be left unchanged. */
    public static boolean isStockDarkTheme() {
        return "stock".equals(GeneralSettings.darkTheme.getValue());
    }

    private static int[] getSelectedDarkColors(Context context) {
        if (isStockDarkTheme()) {
            int[] colors = STOCK_DARK_THEME_COLORS.clone();
            switch (SettingValues.enumValue(GeneralSettings.statusBarTranslucency, StatusBarTranslucency.class)) {
                case OPAQUE -> {
                    int statusBarColor = colors[STOCK_DARK_THEME_MAIN_COLOR_INDEX];
                    colors[STOCK_DARK_THEME_STATUS_BAR_COLOR_INDEX] = Color.argb(
                            0xFF,
                            Color.red(statusBarColor),
                            Color.green(statusBarColor),
                            Color.blue(statusBarColor)
                    );
                }
                case TRANSPARENT ->
                        colors[STOCK_DARK_THEME_STATUS_BAR_COLOR_INDEX] = Color.TRANSPARENT;
                default -> {
                }
            }
            return colors;
        }

        int[] colors = new int[STOCK_DARK_THEME_COLORS.length];
        int selectedColor = getSelectedDarkColor(context);
        StatusBarTranslucency translucency = SettingValues.enumValue(GeneralSettings.statusBarTranslucency, StatusBarTranslucency.class);
        for (int i = 0; i < colors.length; i++) {
            if (i == STOCK_DARK_THEME_STATUS_BAR_COLOR_INDEX
                    && translucency == StatusBarTranslucency.TRANSPARENT) {
                colors[i] = Color.TRANSPARENT;
            } else {
                colors[i] = Color.argb(
                        i == STOCK_DARK_THEME_STATUS_BAR_COLOR_INDEX
                                && translucency == StatusBarTranslucency.OPAQUE
                                ? 0xFF
                                : Color.alpha(STOCK_DARK_THEME_COLORS[i]),
                        Color.red(selectedColor),
                        Color.green(selectedColor),
                        Color.blue(selectedColor)
                );
            }
        }
        return colors;
    }

    private static int getSelectedDarkColor(Context context) {
        return darkThemeColor(context, GeneralSettings.darkTheme.getValue());
    }

    /** Resolves a theme preset for both application and in-app previews. */
    public static int darkThemeColor(Context context, String preset) {
        final int patchedColor = STOCK_DARK_THEME_COLORS[STOCK_DARK_THEME_MAIN_COLOR_INDEX];
        return switch (preset) {
            case "amoled_black" -> Color.BLACK;
            case "material_you_neutral" -> getSystemColor(context, "system_neutral1_900", patchedColor);
            case "material_you_primary" -> getSystemColor(context, "system_accent1_800", patchedColor);
            case "material_you_secondary" -> getSystemColor(context, "system_accent2_800", patchedColor);
            case "material_you_tertiary" -> getSystemColor(context, "system_accent3_800", patchedColor);
            case "modern_youtube" -> 0xFF0F0F0F;
            case "classic_youtube" -> 0xFF212121;
            case "catppuccin_mocha" -> 0xFF181825;
            case "dark_pink" -> 0xFF290025;
            case "dark_blue" -> 0xFF001029;
            case "dark_green" -> 0xFF002905;
            case "dark_yellow" -> 0xFF282900;
            case "dark_orange" -> 0xFF291800;
            case "dark_red" -> 0xFF290000;
            case "custom" -> getCustomDarkThemeColor(patchedColor);
            case "patch_option" -> ResourceUtils.getColor(PATCH_OPTION_DARK_THEME_COLOR, patchedColor);
            default -> patchedColor;
        };
    }

    /** Uses the patch-time color until the user explicitly chooses an in-app custom color. */
    private static int getCustomDarkThemeColor(int fallback) {
        return GeneralSettings.darkThemeCustomColor.getValue().equals(GeneralSettings.darkThemeCustomColor.getDefault())
                ? ResourceUtils.getColor(PATCH_OPTION_DARK_THEME_COLOR, fallback)
                : GeneralSettings.darkThemeCustomColor.getValue();
    }

    private static int getSelectedLightColor(Context context) {
        return lightThemeColor(context, GeneralSettings.lightTheme.getValue());
    }

    /** Resolves a theme preset for both application and in-app previews. */
    public static int lightThemeColor(Context context, String preset) {
        final int patchedColor = ResourceUtils.getColor(RUNTIME_LIGHT_THEME_COLOR);
        return switch (preset) {
            case "white" -> Color.WHITE;
            case "material_you_neutral" -> getSystemColor(context, "system_neutral1_100", patchedColor);
            case "material_you_primary" -> getSystemColor(context, "system_accent1_200", patchedColor);
            case "material_you_secondary" -> getSystemColor(context, "system_accent2_200", patchedColor);
            case "material_you_tertiary" -> getSystemColor(context, "system_accent3_200", patchedColor);
            case "catppuccin_latte" -> 0xFFE6E9EF;
            case "light_pink" -> 0xFFFCCFF3;
            case "light_blue" -> 0xFFD1E0FF;
            case "light_green" -> 0xFFCCFFCC;
            case "light_yellow" -> 0xFFFDFFCC;
            case "light_orange" -> 0xFFFFE6CC;
            case "light_red" -> 0xFFFFD6D6;
            case "pale_blue" -> 0xFFD4FFF8;
            case "pale_green" -> 0xFFD1FFCC;
            case "pale_yellow" -> 0xFFFFE9AA;
            case "custom" -> getCustomLightThemeColor(patchedColor);
            case "patch_option" -> ResourceUtils.getColor(PATCH_OPTION_LIGHT_THEME_COLOR, patchedColor);
            default -> patchedColor;
        };
    }

    /** Uses the patch-time color until the user explicitly chooses an in-app custom color. */
    private static int getCustomLightThemeColor(int fallback) {
        return GeneralSettings.lightThemeCustomColor.getValue().equals(GeneralSettings.lightThemeCustomColor.getDefault())
                ? ResourceUtils.getColor(PATCH_OPTION_LIGHT_THEME_COLOR, fallback)
                : GeneralSettings.lightThemeCustomColor.getValue();
    }

    /** Keeps the translucent light overlay while applying the selected light-theme color. */
    private static int getSelectedLightColorWithOpacity70(Context context) {
        int color = getSelectedLightColor(context);
        return Color.argb(0xB3, Color.red(color), Color.green(color), Color.blue(color));
    }

    /**
     * Applies the selected theme only to YouTube's status-bar fallback. The shared translucent
     * resources remain stock because the player also uses them while controls are visible. The
     * selected status-bar translucency mode is applied only to this fallback.
     */
    @Export
    public static int getStatusBarColor(int color) {
        StatusBarTranslucency translucency = SettingValues.enumValue(GeneralSettings.statusBarTranslucency, StatusBarTranslucency.class);
        if (translucency == StatusBarTranslucency.TRANSPARENT) return Color.TRANSPARENT;

        int selectedColor = BaseThemeUtils.isDarkModeEnabled() && isStockDarkTheme()
                ? color
                : BaseThemeUtils.getAppBackgroundColor();
        return Color.argb(
                translucency == StatusBarTranslucency.OPAQUE ? 0xFF : Color.alpha(color),
                Color.red(selectedColor),
                Color.green(selectedColor),
                Color.blue(selectedColor)
        );
    }

    /**
     * Injection point for a new-content indicator declared as a view stub. Material You uses the
     * selected system palette instead of the app's red indicator.
     */
    @Export(name = "onNewContentIndicatorStub")
    public static void onNewContentIndicator(ViewStub stub) {
        try {
            stub.setOnInflateListener((inflatedStub, view) -> keepIndicatorColor(view));
        } catch (Exception ex) {
            Logger.printException(() -> "onNewContentIndicator failure", ex);
        }
    }

    /**
     * Injection point for a new-content indicator declared as a view of its own instead of a stub.
     */
    public static void onNewContentIndicator(View indicator) {
        try {
            keepIndicatorColor(indicator);
        } catch (Exception ex) {
            Logger.printException(() -> "onNewContentIndicator failure", ex);
        }
    }

    private static void keepIndicatorColor(View view) {
        keepIndicatorColor(view, getIndicatorColor(view.getContext()));
    }

    private static void keepIndicatorColor(View view, Integer color) {
        if (color == null) {
            return;
        }

        setIndicatorColor(view, color);

        // YouTube applies its own background after the indicator is shown. Applying the selected
        // color before every draw prevents an intermediate frame with the app's red color.
        ViewTreeObserver.OnPreDrawListener listener = () -> {
            setIndicatorColor(view, color);
            return true;
        };
        view.getViewTreeObserver().addOnPreDrawListener(listener);

        // The observer belongs to the window, so remove the listener when a discarded indicator
        // is detached instead of keeping it alive for the lifetime of the window.
        view.addOnAttachStateChangeListener(new View.OnAttachStateChangeListener() {
            @Override
            public void onViewAttachedToWindow(@NonNull View attached) {
            }

            @Override
            public void onViewDetachedFromWindow(@NonNull View detached) {
                detached.getViewTreeObserver().removeOnPreDrawListener(listener);
            }
        });
    }

    private static void setIndicatorColor(View view, int color) {
        Drawable background = view.getBackground();

        if (background instanceof GradientDrawable shape) {
            ColorStateList fill = shape.getColor();
            if (fill == null || fill.getDefaultColor() != color) {
                ((GradientDrawable) shape.mutate()).setColor(color);
            }
        }

        if (view instanceof TextView count && isMaterialYouTheme()) {
            final int textColor = getIndicatorTextColor(view.getContext());
            if (count.getCurrentTextColor() != textColor) {
                count.setTextColor(textColor);
            }
        }
    }

    /**
     * Returns the dynamic Material You color or the configured color for other themes.
     */
    @Nullable
    public static Integer getIndicatorColor(Context context) {
        try {
            final boolean dark = isDarkTheme();
            final String selectedTheme = dark
                    ? GeneralSettings.darkTheme.getValue()
                    : GeneralSettings.lightTheme.getValue();
            if (selectedTheme.startsWith("material_you_")) {
                return getMaterialYouIndicatorColor(context, dark);
            }

            return GeneralSettings.notificationDotColor.getValue();
        } catch (Exception ex) {
            Logger.printException(() -> "getIndicatorColor failure", ex);
            return null;
        }
    }

    private static Integer getMaterialYouIndicatorColor(Context context, boolean dark) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) {
            return null;
        }

        return context.getColor(dark
                ? android.R.color.system_accent1_100
                : android.R.color.system_accent1_200);
    }

    private static boolean isMaterialYouTheme() {
        final String selectedTheme = isDarkTheme()
                ? GeneralSettings.darkTheme.getValue()
                : GeneralSettings.lightTheme.getValue();
        return selectedTheme.startsWith("material_you_");
    }

    /** Returns text that remains readable on the selected Material You indicator color. */
    public static int getIndicatorTextColor(Context context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            return context.getColor(android.R.color.system_neutral1_900);
        }

        // Never reached: an indicator color exists only on Android 12 and newer.
        return Color.BLACK;
    }

    /**
     * Returns YouTube's appearance, falling back to the last resolved value during process start.
     * The device mode is not authoritative because YouTube has an independent appearance setting.
     */
    private static boolean isDarkTheme() {
        return BaseThemeUtils.isAppThemeResolved()
                ? BaseThemeUtils.isDarkModeEnabled()
                : GeneralSettings.themeLastUsedDarkMode.getValue();
    }

    @SuppressLint("DiscouragedApi")
    private static int getSystemColor(Context context, String name, int fallback) {
        int identifier = Resources.getSystem().getIdentifier(name, "color", "android");
        if (identifier == 0) return fallback;
        try {
            return context.getResources().getColor(identifier, context.getTheme());
        } catch (Exception ignored) {
            return fallback;
        }
    }

    /**
     * Selects concrete resource variants using synthetic MCC/MNC qualifiers. These fields are
     * private to this process's resource configuration and avoid unsupported AssetManager APIs.
     */
    private static final class PrecompiledResourcePalette {
        private PrecompiledResourcePalette() {
        }

        static synchronized void install(Context context) {
            Resources resources = context.getResources();
            int darkIndex = indexFor(PRECOMPILED_DARK_THEME_KEYS, GeneralSettings.darkTheme.getValue());
            int lightIndex = indexFor(PRECOMPILED_LIGHT_THEME_KEYS, GeneralSettings.lightTheme.getValue());
            int themedMnc = darkIndex * PRECOMPILED_LIGHT_THEME_KEYS.length + lightIndex + 1;
            if (!GeneralSettings.themeColorChangeForeground.getValue()) {
                themedMnc += PRECOMPILED_THEME_PAIR_COUNT *
                        (isDarkTheme() ? 1 : 2);
            }
            apply(resources, themedMnc);

            Context applicationContext = context.getApplicationContext();
            if (applicationContext != null) {
                Resources applicationResources = applicationContext.getResources();
                if (applicationResources != resources) {
                    apply(applicationResources, themedMnc);
                }
            }

            // Refresh extension and Litho colors from the now-selected concrete resources.
            BaseThemeUtils.setThemeColor();
        }

        private static void apply(Resources resources, int themedMnc) {
            Configuration current = resources.getConfiguration();
            if (current.mcc == ThemePatch.PRECOMPILED_THEME_MCC && current.mnc == themedMnc) return;

            Configuration themed = new Configuration(current);
            themed.mcc = ThemePatch.PRECOMPILED_THEME_MCC;
            themed.mnc = themedMnc;
            resources.updateConfiguration(themed, resources.getDisplayMetrics());
        }

        private static int indexFor(String[] keys, String selection) {
            for (int i = 0; i < keys.length; i++) {
                if (keys[i].equals(selection)) {
                    return i;
                }
            }
            return 0;
        }
    }

    /** API 30 resource-loader references stay isolated from Android 8–10 class verification. */
    private static final class RuntimeResourceOverlay {
        private static final byte[][] DARK_PLACEHOLDERS = {
                {0x50, 0x34, 0x12, (byte) 0xFF}, {0x51, 0x34, 0x12, (byte) 0xFF},
                {0x52, 0x34, 0x12, (byte) 0xFF}, {0x53, 0x34, 0x12, (byte) 0xFF},
                {0x54, 0x34, 0x12, (byte) 0xFF}, {0x55, 0x34, 0x12, (byte) 0xFF},
                {0x56, 0x34, 0x12, (byte) 0xFF}, {0x57, 0x34, 0x12, (byte) 0xFF},
                {0x58, 0x34, 0x12, (byte) 0xFF}, {0x59, 0x34, 0x12, (byte) 0xFF},
                {0x5A, 0x34, 0x12, (byte) 0xFF}, {0x5B, 0x34, 0x12, (byte) 0xFF},
                {0x5C, 0x34, 0x12, (byte) 0xFF}, {0x5D, 0x34, 0x12, (byte) 0xFF},
                {0x5E, 0x34, 0x12, (byte) 0xFF},
                {0x5F, 0x34, 0x12, (byte) 0xFF}, {0x60, 0x34, 0x12, (byte) 0xFF},
                {0x61, 0x34, 0x12, (byte) 0xFF},
        };
        private static final byte[] LIGHT_PLACEHOLDER =
                {0x21, 0x43, 0x65, (byte) 0xFF};
        private static final byte[] LIGHT_OPACITY70_PLACEHOLDER =
                {0x32, 0x54, 0x76, (byte) 0xFF};
        /**
         * Gzip/Base64 resources.arsc generated with aapt2 from the stable runtime color IDs.
         * Synthetic MNC variants represent both changed palettes, the dark background only, and
         * the light background only. The last two keep the opposite foreground palette stock.
         */
        private static final String COMPRESSED_TABLE =
                "H4sIAAAAAAAC/+3Uv2/U9x3H8c/dgTE/bWyCGazqoBkQEegwJiVTLUi61oAh/D4buIKFsa3D0CJVwslcVQzt0A2pQ1dLXTsgRerU" +
                "gT+BpZ1pxy7u+75+E1skxIUyVY8HevH10/58z+c7Q73sKn/5bb3USomNxp8N4pPfdr1Z+12cexIf3ioL5X45Vu7EdSH+niudqJky" +
                "X26XbnxmNq7HyuP46GFZit2Mr/8/adbWrr+pbXypRuN1KKVvw7nxDR/3xwZjB3r3xw73XtLy03I8r2N5PZHX8byejOvW6hWfi3W/" +
                "/V6/3lLKyIb36VcbvtePYz+LPYg9i30T+0dse5ybiM3Hfh/7JvbP2I/qpfw8thz7Y+xFbKRRSjv2p9hfY3+PNZv3F7qLdzvt7sP5" +
                "pdn7nfbtme699tLdTnx4c27m1r3W5keOlyNHNjvSXlicuTW79Pizk+9y+NTm33xs8yMnNj8yXsbH337kwdLM0sMH7Zsz3dite3e6" +
                "Cw/nb1cHyiefvP22+zNLne7szFz7TrfzuH3qZKt8/PEmz6O9+LDbeZcHbbXe4fRncXrTV7/1+tX/tFWOHftvnu/rG0696w2ffs8v" +
                "19zsnbtLecethbmF7nef8XeOvH68n7TK55+//Ql0O7/I87cW5uM9nV96sNYP4nWa7X3mTqd6oU6WL774AA8z1vpAj3OyjI6+8Tj3" +
                "F253uvPtX96dXeqM/fCXT/zwl8dLvT5Y5pZ7/89tKSPNAgAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAACERikTH3L1DavV" +
                "p8qrr0rpi+8z0ixlZTk++T8+31UAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAYLWEwVgz1opNxCZj07HF2HLsaexZbCX2" +
                "PPYi9jL2qndzLe6PNWOt2MbH7i/13onSX8ro5PhQ1bXss9n17HPZjezz2Vuyp7K3Zl/I7su+mL0t+8vs/uxL2duzL2fvyL6SvTP7" +
                "avau7GvZu7OvZ+/JvpE9kH3wTKfqweyxqUdV781u5/mh7Ons4eyZ6Fp9qjS/LtXPOBJv0Mry2vtzqFEr78tvPAAAAAAAAAAAAAAA" +
                "AAAAAAAAAAAAAAAAAAAAAAAAAACsrpYwGGvGWrGJ2GRsOrYYW449jT2LrcSex17EXsZe9W6uxf2xZqwVm4hNxqZj/aXeOxHXMjo5" +
                "PrTa61r22ex69rnsRvb57C3ZU9lbsy9k92VfzN6W/WV2f/al7O3Zl7N3ZF/J3pl9NXtX9rXs3dnXs/dk38geyD54plP1YPbY1KOq" +
                "92a38/xQ9nT2cPZM9r61rg00+570+qM3ev+GrtWnyquvSvWajMQburK89n4eaqy9D+/DvxAAAAAAAAAAAAAAAAAAAAAAAAAAAAAA" +
                "AAAAAAAAAAAAWF0tYTDWjLViE7HJ2HRsMbYcexp7FluJPY+9iL2MverdXIv7Y81YK7bxsftLvXei9JcyOjk+VHUt+2x2PftcdiP7" +
                "fPaW7KnsrdkXsvuyL2Zvy/4yuz/7Uvb27MvZO7KvZO/Mvpq9K/ta9u7s69l7sm9kD2S//vkH1/vPvd6b3c7zQ9nT2cPZM9G1+lRp" +
                "fl2qn3Ek3qCV5bX351CjUd6X33gAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAWF0tYTDWjLViE7HJ2HRsMbYcexp7FluJ" +
                "PY+9iL2MverdXIv7Y81YKzYRm4xNx/pLvXcirmX08OHDq72uZR88eLDq+nr/q9eN9f53r7dkHzhwoDq/NXtgYKDqvuxGo1H1tuzh" +
                "4eGq+7NbrVbV27PjUvWO7NOnT1e9843nt2v9+f+h17vX7/9br/esd/X1gdf3n+lU9w9mj009qnpv9v59+6oeyj5+9GjVw9lHjxyp" +
                "et9a1waafU96/dEbvX9D/wcHmvLNvI4CAA==";

        private static ResourcesLoader loader;

        private RuntimeResourceOverlay() {
        }

        @RequiresApi(api = Build.VERSION_CODES.R)
        static synchronized void install(
                Context context, int[] darkColors, int lightColor, int lightOpacity70Color)
                throws IOException {
            if (loader == null) {
                byte[] table = inflateTable();
                for (int i = 0; i < DARK_PLACEHOLDERS.length; i++) {
                    replacePlaceholderColor(table, DARK_PLACEHOLDERS[i], darkColors[i]);
                }
                replacePlaceholderColor(table, LIGHT_PLACEHOLDER, lightColor);
                replacePlaceholderColor(table, LIGHT_OPACITY70_PLACEHOLDER, lightOpacity70Color);
                File tableFile = new File(context.getCacheDir(), "morphe-youtube-theme.arsc");
                try (FileOutputStream output = new FileOutputStream(tableFile, false)) {
                    output.write(table);
                }

                ResourcesProvider provider;
                try (ParcelFileDescriptor descriptor = ParcelFileDescriptor.open(
                        tableFile, ParcelFileDescriptor.MODE_READ_ONLY)) {
                    provider = ResourcesProvider.loadFromTable(descriptor, null);
                }
                loader = new ResourcesLoader();
                loader.addProvider(provider);
            }

            applySelection(context);
            Resources contextResources = context.getResources();
            contextResources.addLoaders(loader);
            Context applicationContext = context.getApplicationContext();
            if (applicationContext != null && applicationContext.getResources() != contextResources) {
                applicationContext.getResources().addLoaders(loader);
            }
            BaseThemeUtils.setThemeColor();
        }

        /** Selects a table configuration after YouTube reports its own forced appearance. */
        static synchronized void select(Context context) {
            applySelection(context);
            if (loader != null) {
                BaseThemeUtils.setThemeColor();
            }
        }

        private static void applySelection(Context context) {
            int themedMnc = GeneralSettings.themeColorChangeForeground.getValue()
                    ? RUNTIME_THEME_CHANGE_FOREGROUND_MNC
                    : isDarkTheme()
                            ? RUNTIME_THEME_DARK_BACKGROUND_MNC
                            : RUNTIME_THEME_LIGHT_BACKGROUND_MNC;
            Resources contextResources = context.getResources();
            apply(contextResources, themedMnc);
            Context applicationContext = context.getApplicationContext();
            if (applicationContext != null && applicationContext.getResources() != contextResources) {
                apply(applicationContext.getResources(), themedMnc);
            }
        }

        private static void apply(Resources resources, int themedMnc) {
            Configuration current = resources.getConfiguration();
            if (current.mcc == RUNTIME_THEME_MCC && current.mnc == themedMnc) return;

            Configuration themed = new Configuration(current);
            themed.mcc = RUNTIME_THEME_MCC;
            themed.mnc = themedMnc;
            resources.updateConfiguration(themed, resources.getDisplayMetrics());
        }

        private static byte[] inflateTable() throws IOException {
            byte[] compressed = Base64.decode(COMPRESSED_TABLE, Base64.DEFAULT);
            try (GZIPInputStream input = new GZIPInputStream(new ByteArrayInputStream(compressed));
                 ByteArrayOutputStream output = new ByteArrayOutputStream()) {
                byte[] buffer = new byte[4096];
                int count;
                while ((count = input.read(buffer)) != -1) {
                    output.write(buffer, 0, count);
                }
                return output.toByteArray();
            }
        }

        private static void replacePlaceholderColor(byte[] table, byte[] placeholder, int color)
                throws IOException {
            boolean found = false;
            for (int i = 0; i <= table.length - placeholder.length; i++) {
                if (table[i] == placeholder[0]
                        && table[i + 1] == placeholder[1]
                        && table[i + 2] == placeholder[2]
                        && table[i + 3] == placeholder[3]) {
                    table[i] = (byte) color;
                    table[i + 1] = (byte) (color >>> 8);
                    table[i + 2] = (byte) (color >>> 16);
                    table[i + 3] = (byte) (color >>> 24);
                    found = true;
                    i += placeholder.length - 1;
                }
            }
            if (!found) {
                throw new IOException("Runtime theme placeholder not found");
            }
        }

    }

    public enum SplashScreenAnimationStyle {
        // 0 int style exists in target app as a fall through default, but its value is repurposed to be disabled.
        DISABLED(0),
        FPS_60_ONE_SECOND(1),
        FPS_60_TWO_SECOND(2),
        FPS_60_FIVE_SECOND(3),
        FPS_60_BLACK_AND_WHITE(4),
        FPS_30_ONE_SECOND(5),
        FPS_30_TWO_SECOND(6),
        FPS_30_FIVE_SECOND(7),
        FPS_30_BLACK_AND_WHITE(8);
        // There exists a 10th JSON style used as the switch statement default,
        // but visually it is identical to 60fps one second.

        @Nullable
        static SplashScreenAnimationStyle styleFromOrdinal(int style) {
            // Alternatively can return using values()[style]
            for (SplashScreenAnimationStyle value : values()) {
                if (value.style == style) {
                    return value;
                }
            }

            return null;
        }

        final int style;

        SplashScreenAnimationStyle(int style) {
            this.style = style;
        }
    }

    /**
     * Injection point for the splash screen visibility flag.
     */
    @Export(name = "showSplashScreenFlag")
    public static boolean showSplashScreen(boolean original) {
        return !shouldDisableHostSplashAnimation() && original;
    }

    /**
     * Injection point for the splash screen animation resource selection.
     */
    @Export(name = "showSplashScreenAnimation")
    public static int showSplashScreen(int i, int i2) {
        if (!shouldDisableHostSplashAnimation() || i != i2) {
            return i;
        }
        return i - 1;
    }

    /**
     * Injection point for the splash screen animation style.
     */
    @Export
    public static int getLoadingScreenType(int original) {
        SplashScreenAnimationStyle style = SettingValues.enumValue(GeneralSettings.splashScreenAnimationStyle, SplashScreenAnimationStyle.class);

        if (shouldDisableHostSplashAnimation()) {
            return original;
        }

        final int replacement = style.style;
        if (original != replacement) {
            Logger.printDebug(() -> "Overriding splash screen style from: "
                    + SplashScreenAnimationStyle.styleFromOrdinal(original) + " to: " + style);
        }

        return replacement;
    }

    /** Returns whether the selected splash animation style disables the animation completely. */
    private static boolean isSplashAnimationDisabled() {
        return SettingValues.enumValue(GeneralSettings.splashScreenAnimationStyle, SplashScreenAnimationStyle.class) == SplashScreenAnimationStyle.DISABLED;
    }

    /**
     * Suppresses YouTube's host splash when custom branding supplies its own splash overlay.
     * The style preference remains the independent control that disables both implementations.
     */
    private static boolean shouldDisableHostSplashAnimation() {
        return isSplashAnimationDisabled()
                || !"original".equals(YouTubeSharedSettings.customBrandingIcon.getValue());
    }
}
