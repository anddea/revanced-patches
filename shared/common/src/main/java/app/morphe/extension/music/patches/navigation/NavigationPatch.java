package app.morphe.extension.music.patches.navigation;

import app.morphe.extension.music.settings.MusicSettingsStrings;
import app.morphe.extension.music.settings.NavigationBarSettings;
import static app.morphe.extension.shared.utils.Utils.hideViewUnderCondition;

import android.annotation.SuppressLint;
import android.graphics.Color;
import android.text.Spanned;
import android.view.View;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import java.lang.reflect.Field;
import java.util.EnumMap;
import java.util.List;

import app.morphe.extension.music.patches.utils.PatchStatus;
import app.morphe.extension.music.utils.ExtendedUtils;
import app.morphe.extension.shared.patches.NavigationSwipe;
import app.morphe.extension.shared.utils.Logger;
import app.morphe.extension.shared.utils.ResourceUtils;
import app.morphe.extension.shared.utils.Utils;
import app.reseam.runtime.Export;

@SuppressWarnings("unused")
public class NavigationPatch {
    private static final int colorGrey12 = PatchStatus.DarkTheme()
            ? ResourceUtils.getColor("ytm_color_grey_12")
            : ResourceUtils.getColor("revanced_color_grey_12");

    @NonNull
    private static String lastYTNavigationEnumName = "";

    @Export
    public static void setLastAppNavigationEnum(@Nullable Enum<?> ytNavigationEnumName) {
        if (ytNavigationEnumName != null) {
            lastYTNavigationEnumName = ytNavigationEnumName.name();
        }
    }

    @Export
    public static int enableCustomNavigationBarColor() {
        try {
            if (NavigationBarSettings.enableCustomNavigationBarColor.getValue()) {
                return Color.parseColor(NavigationBarSettings.enableCustomNavigationBarColorValue.getValue());
            }
        } catch (Exception ex) {
            Utils.showToastShort(MusicSettingsStrings.INSTANCE.getRevancedCustomNavigationBarColorValueInvalidInvalidToast());
            Utils.showToastShort(MusicSettingsStrings.INSTANCE.getRevancedResetToDefaultToast());
            NavigationBarSettings.enableCustomNavigationBarColorValue.reset();
        }

        return colorGrey12;
    }

    @Export
    public static void hideNavigationLabel(TextView textview) {
        hideViewUnderCondition(NavigationBarSettings.hideNavigationLabel.getValue(), textview);
    }

    @Export
    @SuppressLint("ClickableViewAccessibility")
    public static void hideNavigationButton(@NonNull View view) {
        if (NavigationBarSettings.swipeNavigation.getValue()) {
            NavigationSwipe.register(view);
        }
        if (NavigationBarSettings.hideNavigationBar.getValue() && view.getParent() != null) {
            hideViewUnderCondition(true, (View) view.getParent());
            return;
        }

        for (NavigationButton button : NavigationButton.values()) {
            if (button.ytEnumNames.contains(lastYTNavigationEnumName)) {
                if (button.replace) {
                    Runnable onClickAction = button.onClickAction;
                    if (onClickAction != null) {
                        View.OnTouchListener touchListener = (v, event) -> {
                            int action = event.getAction();
                            if (action == android.view.MotionEvent.ACTION_DOWN) {
                                v.setPressed(true);
                            } else if (action == android.view.MotionEvent.ACTION_UP) {
                                v.setPressed(false);
                                float x = event.getX();
                                float y = event.getY();
                                if (x >= 0 && x <= v.getWidth() && y >= 0 && y <= v.getHeight()) {
                                    onClickAction.run();
                                }
                            } else if (action == android.view.MotionEvent.ACTION_CANCEL) {
                                v.setPressed(false);
                            }
                            return true;
                        };
                        view.setOnTouchListener(touchListener);
                        Utils.runOnMainThreadDelayed(() -> view.setOnTouchListener(touchListener), 500);
                    }
                }
                hideViewUnderCondition(button.hidden, view);
            }
        }
    }

    @Export
    public static String replaceBrowseId(Object component, String browseId, String fieldName) {
        return browseId;
    }

    @Export
    public static int replaceNavigationIcon(int drawableId) {
        for (NavigationButton button : NavigationButton.values()) {
            if (button.replace &&
                    (drawableId == button.unSelectedDrawableId || drawableId == button.selectedDrawableId)) {
                int replaceDrawableId = button.replaceDrawableId;
                if (replaceDrawableId != 0) {
                    return replaceDrawableId;
                }
            }
        }

        return drawableId;
    }

    @Export
    public static Spanned replaceNavigationLabel(@NonNull Spanned sourceStyle) {
        for (NavigationButton button : NavigationButton.values()) {
            if (button.ytEnumNames.contains(lastYTNavigationEnumName) && button.replace) {
                String label = button.label;
                if (!label.isEmpty()) {
                    return Utils.newSpanUsingStylingOfAnotherSpan(sourceStyle, label);
                }
            }
        }

        return sourceStyle;
    }

    @Export
    @SuppressWarnings({"unchecked", "rawtypes"})
    public static void onThemeClassInit(Object themeClass) {
        try {
            Class<?> clazz = themeClass.getClass();
            Field bField = clazz.getDeclaredField("b");
            bField.setAccessible(true);
            EnumMap bMap = (EnumMap) bField.get(themeClass);

            Field cField = clazz.getDeclaredField("c");
            cField.setAccessible(true);
            EnumMap cMap = (EnumMap) cField.get(themeClass);

            Field eField = clazz.getDeclaredField("e");
            eField.setAccessible(true);
            EnumMap eMap = (EnumMap) eField.get(themeClass);

            Field fField = clazz.getDeclaredField("f");
            fField.setAccessible(true);
            EnumMap fMap = (EnumMap) fField.get(themeClass);

            Enum<?> samplesEnum = null;
            Enum<?> searchEnum = null;
            Enum<?> upgradeEnum = null;
            Enum<?> settingsEnum = null;

            if (bMap != null) {
                for (Object key : bMap.keySet()) {
                    Enum<?> e = (Enum<?>) key;
                    String name = e.name();
                    switch (name) {
                        case "TAB_SAMPLES":
                            samplesEnum = e;
                            break;
                        case "SEARCH":
                            searchEnum = e;
                            break;
                        case "TAB_MUSIC_PREMIUM":
                            upgradeEnum = e;
                            break;
                        case "SETTINGS":
                            settingsEnum = e;
                            break;
                    }
                }
            }

            if (NavigationBarSettings.replaceNavigationSamplesButton.getValue() && samplesEnum != null && searchEnum != null) {
                if (bMap.containsKey(searchEnum)) bMap.put(samplesEnum, bMap.get(searchEnum));
                if (cMap != null && cMap.containsKey(searchEnum)) cMap.put(samplesEnum, cMap.get(searchEnum));
                if (eMap != null && eMap.containsKey(searchEnum)) eMap.put(samplesEnum, eMap.get(searchEnum));
                if (fMap != null && fMap.containsKey(searchEnum)) fMap.put(samplesEnum, fMap.get(searchEnum));
            }

            if (NavigationBarSettings.replaceNavigationUpgradeButton.getValue() && upgradeEnum != null && settingsEnum != null) {
                if (bMap.containsKey(settingsEnum)) bMap.put(upgradeEnum, bMap.get(settingsEnum));
                if (cMap != null && cMap.containsKey(settingsEnum)) cMap.put(upgradeEnum, cMap.get(settingsEnum));
                if (eMap != null && eMap.containsKey(settingsEnum)) eMap.put(upgradeEnum, eMap.get(settingsEnum));
                if (fMap != null && fMap.containsKey(settingsEnum)) fMap.put(upgradeEnum, fMap.get(settingsEnum));
            }
        } catch (Exception e) {
            Logger.printException(() -> "onThemeClassInit failed", e);
        }
    }

    private enum NavigationButton {
        HOME(
                List.of("TAB_HOME"),
                NavigationBarSettings.hideNavigationHomeButton.getValue(),
                "FEmusic_home"
        ),
        SAMPLES(
                List.of("TAB_SAMPLES"),
                NavigationBarSettings.hideNavigationSamplesButton.getValue(),
                NavigationBarSettings.replaceNavigationSamplesButton.getValue(),
                "FEmusic_immersive",
                "search",
                "yt_fill_samples_vd_theme_24",
                "yt_outline_samples_vd_theme_24",
                "yt_outline_search_vd_theme_24",
                ExtendedUtils::openSearch
        ),
        EXPLORE(
                List.of("TAB_EXPLORE"),
                NavigationBarSettings.hideNavigationExploreButton.getValue(),
                "FEmusic_explore"
        ),
        LIBRARY(
                List.of(
                        "LIBRARY_MUSIC",
                        "TAB_BOOKMARK" // YouTube Music 8.24+
                ),
                NavigationBarSettings.hideNavigationLibraryButton.getValue(),
                "FEmusic_library_landing"
        ),
        UPGRADE(
                List.of("TAB_MUSIC_PREMIUM"),
                NavigationBarSettings.hideNavigationUpgradeButton.getValue(),
                NavigationBarSettings.replaceNavigationUpgradeButton.getValue(),
                "SPunlimited",
                "settings",
                "yt_fill_youtube_music_vd_theme_24",
                "yt_outline_youtube_music_vd_theme_24",
                "yt_outline_gear_vd_theme_24",
                ExtendedUtils::openSetting
        );

        private final List<String> ytEnumNames;
        private final boolean hidden;
        private final boolean replace;
        @NonNull
        private final String browseId;
        @NonNull
        private final String label;
        private final int selectedDrawableId;
        private final int unSelectedDrawableId;
        private final int replaceDrawableId;
        @Nullable
        private final Runnable onClickAction;

        NavigationButton(@NonNull List<String> ytEnumNames, boolean hidden,
                         @NonNull String browseId) {
            this(ytEnumNames, hidden, false, browseId, null, null, null, null, null);
        }

        NavigationButton(@NonNull List<String> ytEnumNames, boolean hidden, boolean replace,
                         @NonNull String browseId, @Nullable String label,
                         @Nullable String selectedIcon, @Nullable String unSelectedIcon,
                         @Nullable String replaceIcon, @Nullable Runnable onClickAction) {
            this.ytEnumNames = ytEnumNames;
            this.hidden = hidden;
            this.replace = replace;
            this.browseId = browseId;
            this.label = label != null ? ResourceUtils.getString(label) : "";
            this.selectedDrawableId = selectedIcon != null ? ResourceUtils.getDrawableIdentifier(selectedIcon) : 0;
            this.unSelectedDrawableId = unSelectedIcon != null ? ResourceUtils.getDrawableIdentifier(unSelectedIcon) : 0;
            this.replaceDrawableId = replaceIcon != null ? ResourceUtils.getDrawableIdentifier(replaceIcon) : 0;
            this.onClickAction = onClickAction;
        }
    }
}
