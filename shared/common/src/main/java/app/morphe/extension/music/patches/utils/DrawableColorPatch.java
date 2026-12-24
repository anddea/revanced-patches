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
 * Modified by lavinhoque33, 2026-10-13.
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

package app.morphe.extension.music.patches.utils;

import app.morphe.extension.shared.settings.YouTubeSharedSettings;
import app.morphe.extension.music.settings.GeneralSettings;
import app.reseam.runtime.Export;
import static app.morphe.extension.shared.utils.Utils.isSDKAbove;

import android.annotation.SuppressLint;
import android.app.Activity;
import android.content.Context;
import android.content.res.ColorStateList;
import android.content.res.Configuration;
import android.content.res.Resources;
import android.content.res.loader.ResourcesLoader;
import android.content.res.loader.ResourcesProvider;
import android.graphics.Color;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.os.Build;
import android.os.ParcelFileDescriptor;
import android.view.View;
import android.view.ViewGroup;
import android.view.ViewStub;
import android.view.ViewTreeObserver;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.RequiresApi;

import org.apache.commons.lang3.ArrayUtils;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.util.Arrays;

import app.morphe.extension.shared.patches.CustomBrandingPatch;
import app.morphe.extension.shared.utils.BaseThemeUtils;
import app.morphe.extension.shared.utils.Logger;
import app.morphe.extension.shared.utils.ResourceType;
import app.morphe.extension.shared.utils.ResourceUtils;

@SuppressWarnings({"unused", "deprecation"})
public class DrawableColorPatch {
    public static final String DEFAULT_DARK_THEME = "modern_youtube";
    public static final String DEFAULT_DARK_THEME_CUSTOM_COLOR = "#FF000000";
    public static final String DEFAULT_NOTIFICATION_DOT_COLOR = "#FFFF0000";

    private static final String SPLASH_THEME_PREFIX = "revanced_theme_splash_";
    private static final String SPLASH_THEME_NO_ICON_SUFFIX = "_no_icon";
    private static final int PRECOMPILED_THEME_QUALIFIER_BASE = 801;
    private static final String[] PRECOMPILED_DARK_THEME_KEYS = {
            "stock", "amoled_black", "material_you_neutral", "material_you_primary",
            "material_you_secondary", "material_you_tertiary", "modern_youtube",
            "classic_youtube", "catppuccin_mocha", "dark_pink", "dark_blue", "dark_green",
            "dark_yellow", "dark_orange", "dark_red",
    };
    private static final int[] DARK_COLORS = {
            0xFF212121, // comments box background
            0xFF030303, // button container background in album
            0xFF000000, // button container background in playlist
    };

    private static final int STOCK_DARK_THEME_MAIN_COLOR_INDEX = 5;
    private static final int[] STOCK_DARK_THEME_COLORS = {
            0xFF282828, // yt_black0
            0xFF212121, // yt_black1
            0xF2212121, // yt_black1_opacity95
            0xFA212121, // yt_black1_opacity98
            0xFF181818, // yt_black2
            0xFF0F0F0F, // yt_black3
            0xFF030303, // yt_black4
            0xFF000000, // yt_black_pure
            0xCC000000, // yt_black_pure_opacity80
            0xFF131313, // yt_status_bar_background_dark
            0xFF232323, // ytm_color_grey_11
            0xFF1D1D1D, // ytm_color_grey_12
            0xFF424242, // material_grey_800
            0xFF303030, // material_grey_850
    };

    private static final Drawable transparentDrawable =
            new ColorDrawable(Color.TRANSPARENT);

    /**
     * Installs the selected dark palette before the activity inflates its first layout. Android
     * 8–10 select precompiled resource configurations, while Android 11+ replaces the stable
     * resources.
     */
    @Export
    public static void setTheme(Activity activity) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.R) {
            try {
                PrecompiledResourcePalette.install(activity);
            } catch (Exception ex) {
                Logger.printException(() -> "Failed to apply precompiled dark theme", ex);
            }
            return;
        }

        try {
            int[] colors = getSelectedColors(activity);
            BaseThemeUtils.setThemeDarkColor(colors[STOCK_DARK_THEME_MAIN_COLOR_INDEX]);
            RuntimeResourceOverlay.install(activity, colors);
        } catch (Exception ex) {
            Logger.printException(() -> "Failed to install runtime dark theme", ex);
        }

        applySplashScreenTheme(activity);
    }

    /**
     * Selects the concrete starting-window style after the runtime palette is ready. Android 12
     * resolves the original splash before the activity draws its first layout, so the style must
     * contain a stable color for the selected preset instead of a runtime-overlaid color.
     */
    private static void applySplashScreenTheme(Activity activity) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) {
            return;
        }
        if (CustomBrandingPatch.isSystemSplashEnabled(activity)) {
            CustomBrandingPatch.updateSystemSplashTheme(activity);
            return;
        }

        try {
            boolean useCustomSplashAnimation =
                    !"original".equals(YouTubeSharedSettings.customBrandingIcon.getValue())
                            && !GeneralSettings.disableCairoSplashAnimation.getValue();
            String splashIconSuffix = useCustomSplashAnimation
                    ? SPLASH_THEME_NO_ICON_SUFFIX
                    : "";
            String themeName = SPLASH_THEME_PREFIX + GeneralSettings.darkTheme.getValue() + splashIconSuffix;
            int themeId = ResourceUtils.getIdentifier(themeName, ResourceType.STYLE, activity);
            if (themeId == 0) {
                themeId = ResourceUtils.getIdentifier(
                        SPLASH_THEME_PREFIX + DEFAULT_DARK_THEME + splashIconSuffix,
                        ResourceType.STYLE,
                        activity);
            }
            if (themeId != 0) {
                SplashScreenBridge.apply(activity, themeId);
            }
        } catch (Exception ex) {
            Logger.printException(() -> "Failed to apply selected Music splash theme", ex);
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

    @Export
    public static int getLithoColor(int colorValue) {
        if (!ArrayUtils.contains(DARK_COLORS, colorValue)) return colorValue;
        return isStockTheme() ? colorValue : BaseThemeUtils.getThemeDarkColor();
    }

    /**
     * Injection point for the top-bar new-content count, which is declared as a view stub.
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
     * Injection point for the top-bar new-content dot, which is declared as a regular view.
     */
    @Export(name = "onNewContentIndicatorView")
    public static void onNewContentIndicator(View indicator) {
        try {
            keepIndicatorColor(indicator);
        } catch (Exception ex) {
            Logger.printException(() -> "onNewContentIndicator failure", ex);
        }
    }

    private static void keepIndicatorColor(View view) {
        Integer color = getIndicatorColor(view.getContext());
        if (color == null) {
            return;
        }

        setIndicatorColor(view, color);

        // Music applies its own background after the indicator is shown. Applying the selected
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
    public static Integer getIndicatorColor(Context context) {
        try {
            if (isMaterialYouTheme()) {
                if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) {
                    return null;
                }

                final boolean dark = BaseThemeUtils.isDarkModeEnabled();
                return context.getColor(dark
                        ? android.R.color.system_accent1_100
                        : android.R.color.system_accent1_200);
            }

            return GeneralSettings.notificationDotColor.getValue();
        } catch (Exception ex) {
            Logger.printException(() -> "getIndicatorColor failure", ex);
            return null;
        }
    }

    private static boolean isMaterialYouTheme() {
        return GeneralSettings.darkTheme.getValue().startsWith("material_you_");
    }

    /** Returns text that remains readable on the selected Material You indicator color. */
    public static int getIndicatorTextColor(Context context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            return context.getColor(android.R.color.system_neutral1_900);
        }

        // Never reached: an indicator color exists only on Android 12 and newer.
        return Color.BLACK;
    }

    @Export
    public static void setHeaderGradient(ViewGroup viewGroup) {
        viewGroup.getViewTreeObserver().addOnGlobalLayoutListener(() -> {
            if (!(viewGroup.getChildAt(0) instanceof ViewGroup firstChildView))
                return;
            View secondChildView = firstChildView.getChildAt(0);

            if (secondChildView instanceof ImageView gradientView) {
                // Album
                setHeaderGradient(gradientView);
            } else if (secondChildView instanceof ViewGroup thirdChildView &&
                    thirdChildView.getChildCount() == 1 &&
                    thirdChildView.getChildAt(0) instanceof ImageView gradientView) {
                // Playlist
                setHeaderGradient(gradientView);
            }
        });
    }

    private static void setHeaderGradient(ImageView gradientView) {
        final Drawable headerGradient = ResourceUtils.getDrawable("revanced_header_gradient");
        // headerGradient is litho, so this view is sometimes used elsewhere, like the button of the action bar.
        // In order to prevent the gradient to be applied to the button of the action bar,
        // Add a layout listener to the ImageView.
        if (isSDKAbove(23) && headerGradient != null && gradientView.getForeground() == null) {
            gradientView.setForeground(headerGradient);
            gradientView.getViewTreeObserver().addOnGlobalLayoutListener(() -> {
                if (gradientView.getParent() instanceof View view &&
                        view.getContentDescription() != null &&
                        gradientView.getForeground() == headerGradient
                ) {
                    gradientView.setForeground(transparentDrawable);
                }
            });
        }
    }

    private static boolean isStockTheme() {
        return "stock".equals(GeneralSettings.darkTheme.getValue());
    }

    private static int[] getSelectedColors(Context context) {
        if (isStockTheme()) return STOCK_DARK_THEME_COLORS.clone();

        int[] colors = new int[STOCK_DARK_THEME_COLORS.length];
        int selectedColor = getSelectedColor(context);
        for (int i = 0; i < colors.length; i++) {
            colors[i] = Color.argb(
                    Color.alpha(STOCK_DARK_THEME_COLORS[i]),
                    Color.red(selectedColor),
                    Color.green(selectedColor),
                    Color.blue(selectedColor)
            );
        }
        return colors;
    }

    private static int getSelectedColor(Context context) {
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
            case "custom" -> GeneralSettings.darkThemeCustomColor.getValue();
            default -> patchedColor;
        };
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
     * Selects concrete resource variants using a synthetic MCC qualifier. This changes only the
     * process-local resource configuration and avoids unsupported AssetManager APIs.
     */
    private static final class PrecompiledResourcePalette {
        private PrecompiledResourcePalette() {
        }

        static synchronized void install(Activity activity) {
            Resources activityResources = activity.getResources();
            int themedMcc = qualifierFor(GeneralSettings.darkTheme.getValue());
            apply(activityResources, themedMcc);

            Resources applicationResources = activity.getApplicationContext().getResources();
            if (applicationResources != activityResources) {
                apply(applicationResources, themedMcc);
            }

            // Refresh extension and Litho colors from the now-selected concrete resources.
            BaseThemeUtils.setThemeColor();
        }

        private static void apply(Resources resources, int themedMcc) {
            Configuration current = resources.getConfiguration();
            if (current.mcc == themedMcc) return;

            Configuration themed = new Configuration(current);
            themed.mcc = themedMcc;
            resources.updateConfiguration(themed, resources.getDisplayMetrics());
        }

        private static int qualifierFor(String selection) {
            int defaultIndex = 0;
            for (int i = 0; i < PRECOMPILED_DARK_THEME_KEYS.length; i++) {
                if (PRECOMPILED_DARK_THEME_KEYS[i].equals(selection)) {
                    return PRECOMPILED_THEME_QUALIFIER_BASE + i;
                }
                if (PRECOMPILED_DARK_THEME_KEYS[i].equals(DEFAULT_DARK_THEME)) {
                    defaultIndex = i;
                }
            }
            return PRECOMPILED_THEME_QUALIFIER_BASE + defaultIndex;
        }
    }

    // The prebuilt table only covered the fixed IDs 0x7f060f00..0f10. YouTube Music 9.40 already
    // uses those IDs, so the patch now assigns the runtime colors to the first free IDs and the
    // table is built here for the IDs of the installed APK.
    /** API 30 classes stay isolated so this patch remains verifier-safe on Android 8–10. */
    private static final class RuntimeResourceOverlay {
        /**
         * Runtime colors added by the patch, in the order of {@link #STOCK_DARK_THEME_COLORS}.
         */
        private static final String[] RUNTIME_COLOR_NAMES = {
                "revanced_runtime_dark_theme_black0",
                "revanced_runtime_dark_theme_black1",
                "revanced_runtime_dark_theme_black1_opacity95",
                "revanced_runtime_dark_theme_black1_opacity98",
                "revanced_runtime_dark_theme_black2",
                "revanced_runtime_dark_theme_black3",
                "revanced_runtime_dark_theme_black4",
                "revanced_runtime_dark_theme_black_pure",
                "revanced_runtime_dark_theme_black_pure_opacity80",
                "revanced_runtime_dark_theme_status_bar_background_dark",
                "revanced_runtime_dark_theme_ytm_color_grey_11",
                "revanced_runtime_dark_theme_ytm_color_grey_12",
                "revanced_runtime_dark_theme_material_grey_800",
                "revanced_runtime_dark_theme_material_grey_850",
        };

        private static final short RES_STRING_POOL_TYPE = 0x0001;
        private static final short RES_TABLE_TYPE = 0x0002;
        private static final short RES_TABLE_PACKAGE_TYPE = 0x0200;
        private static final short RES_TABLE_TYPE_TYPE = 0x0201;
        private static final short RES_TABLE_TYPE_SPEC_TYPE = 0x0202;
        private static final int TABLE_HEADER_SIZE = 12;
        private static final int STRING_POOL_HEADER_SIZE = 28;
        private static final int PACKAGE_HEADER_SIZE = 288;
        private static final int TYPE_SPEC_HEADER_SIZE = 16;
        private static final int CONFIG_SIZE = 64;
        private static final int TYPE_HEADER_SIZE = 20 + CONFIG_SIZE;
        /** ResTable_entry (8 bytes) followed by its Res_value (8 bytes). */
        private static final int ENTRY_SIZE = 16;
        private static final int NO_ENTRY = 0xFFFFFFFF;
        private static final int SPEC_PUBLIC = 0x40000000;
        private static final short ENTRY_FLAG_PUBLIC = 0x0002;
        private static final byte TYPE_INT_COLOR_ARGB8 = 0x1c;

        private static ResourcesLoader loader;

        private RuntimeResourceOverlay() {
        }

        @RequiresApi(api = Build.VERSION_CODES.R)
        static synchronized void install(Activity activity, int[] colors) throws IOException {
            if (loader != null) return;

            byte[] table = buildTable(activity, colors);
            File tableFile = new File(activity.getCacheDir(), "morphe-dark-theme.arsc");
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

            Resources activityResources = activity.getResources();
            activityResources.addLoaders(loader);
            Resources applicationResources = activity.getApplicationContext().getResources();
            if (applicationResources != activityResources) {
                applicationResources.addLoaders(loader);
            }
        }

        /** Builds a resources.arsc that redefines the runtime colors at their patched IDs. */
        private static byte[] buildTable(Context context, int[] colors) throws IOException {
            final int count = RUNTIME_COLOR_NAMES.length;
            final int[] entryIndexes = new int[count];
            int packageAndType = 0;
            int entryCount = 0;
            for (int i = 0; i < count; i++) {
                final int id = ResourceUtils.getIdentifier(
                        RUNTIME_COLOR_NAMES[i], ResourceType.COLOR, context);
                if (id == 0) {
                    throw new IOException("Runtime theme color not found: " + RUNTIME_COLOR_NAMES[i]);
                }
                if (i == 0) {
                    packageAndType = id >>> 16;
                } else if (packageAndType != id >>> 16) {
                    throw new IOException("Runtime theme colors are not in one resource type");
                }
                entryIndexes[i] = id & 0xFFFF;
                entryCount = Math.max(entryCount, entryIndexes[i] + 1);
            }
            final int packageId = packageAndType >>> 8;
            final int typeId = packageAndType & 0xFF;
            final int firstId = (packageAndType << 16) | entryIndexes[0];
            final Resources resources = context.getResources();
            final String packageName = resources.getResourcePackageName(firstId);

            // Type names are indexed by type ID - 1; only the color type has entries here.
            final String[] typeNames = new String[typeId];
            Arrays.fill(typeNames, "");
            typeNames[typeId - 1] = resources.getResourceTypeName(firstId);

            final byte[] globalPool = stringPool(new String[0]);
            final byte[] typePool = stringPool(typeNames);
            final byte[] keyPool = stringPool(RUNTIME_COLOR_NAMES);
            final int typeSpecSize = TYPE_SPEC_HEADER_SIZE + entryCount * 4;
            final int entriesStart = TYPE_HEADER_SIZE + entryCount * 4;
            final int typeSize = entriesStart + count * ENTRY_SIZE;
            final int packageSize = PACKAGE_HEADER_SIZE + typePool.length + keyPool.length
                    + typeSpecSize + typeSize;
            final int tableSize = TABLE_HEADER_SIZE + globalPool.length + packageSize;

            final ByteBuffer out = ByteBuffer.allocate(tableSize).order(ByteOrder.LITTLE_ENDIAN);
            // ResTable_header
            out.putShort(RES_TABLE_TYPE).putShort((short) TABLE_HEADER_SIZE)
                    .putInt(tableSize).putInt(1);
            out.put(globalPool);

            // ResTable_package
            out.putShort(RES_TABLE_PACKAGE_TYPE).putShort((short) PACKAGE_HEADER_SIZE)
                    .putInt(packageSize).putInt(packageId);
            final int nameLength = Math.min(packageName.length(), 127);
            for (int i = 0; i < 128; i++) {
                out.putChar(i < nameLength ? packageName.charAt(i) : '\0');
            }
            out.putInt(PACKAGE_HEADER_SIZE)                        // typeStrings
                    .putInt(0)                                     // lastPublicType
                    .putInt(PACKAGE_HEADER_SIZE + typePool.length) // keyStrings
                    .putInt(0)                                     // lastPublicKey
                    .putInt(0);                                    // typeIdOffset
            out.put(typePool).put(keyPool);

            final int[] offsets = new int[entryCount];
            Arrays.fill(offsets, NO_ENTRY);
            for (int i = 0; i < count; i++) {
                offsets[entryIndexes[i]] = i * ENTRY_SIZE;
            }

            // ResTable_typeSpec
            out.putShort(RES_TABLE_TYPE_SPEC_TYPE).putShort((short) TYPE_SPEC_HEADER_SIZE)
                    .putInt(typeSpecSize)
                    .put((byte) typeId).put((byte) 0).putShort((short) 1)
                    .putInt(entryCount);
            for (int offset : offsets) {
                out.putInt(offset == NO_ENTRY ? 0 : SPEC_PUBLIC);
            }

            // ResTable_type for the default configuration (all-zero ResTable_config).
            out.putShort(RES_TABLE_TYPE_TYPE).putShort((short) TYPE_HEADER_SIZE)
                    .putInt(typeSize)
                    .put((byte) typeId).put((byte) 0).putShort((short) 0)
                    .putInt(entryCount).putInt(entriesStart)
                    .putInt(CONFIG_SIZE);
            out.position(out.position() + CONFIG_SIZE - 4);
            for (int offset : offsets) {
                out.putInt(offset);
            }
            for (int i = 0; i < count; i++) {
                // ResTable_entry: size, flags, key index.
                out.putShort((short) 8).putShort(ENTRY_FLAG_PUBLIC).putInt(i);
                // Res_value: size, res0, dataType, data.
                out.putShort((short) 8).put((byte) 0).put(TYPE_INT_COLOR_ARGB8).putInt(colors[i]);
            }
            return out.array();
        }

        /** UTF-16 ResStringPool without styles, padded to 4 bytes. */
        private static byte[] stringPool(String[] strings) {
            int dataSize = 0;
            for (String string : strings) {
                dataSize += 2 + string.length() * 2 + 2;
            }
            dataSize = (dataSize + 3) & ~3;
            final int stringsStart = STRING_POOL_HEADER_SIZE + strings.length * 4;
            final int size = stringsStart + dataSize;

            final ByteBuffer out = ByteBuffer.allocate(size).order(ByteOrder.LITTLE_ENDIAN);
            out.putShort(RES_STRING_POOL_TYPE).putShort((short) STRING_POOL_HEADER_SIZE)
                    .putInt(size)
                    .putInt(strings.length)                       // stringCount
                    .putInt(0)                                    // styleCount
                    .putInt(0)                                    // flags: UTF-16
                    .putInt(strings.length == 0 ? 0 : stringsStart)
                    .putInt(0);                                   // stylesStart
            int offset = 0;
            for (String string : strings) {
                out.putInt(offset);
                offset += 2 + string.length() * 2 + 2;
            }
            for (String string : strings) {
                out.putShort((short) string.length());
                for (int i = 0; i < string.length(); i++) {
                    out.putChar(string.charAt(i));
                }
                out.putShort((short) 0);
            }
            return out.array();
        }
    }
}
