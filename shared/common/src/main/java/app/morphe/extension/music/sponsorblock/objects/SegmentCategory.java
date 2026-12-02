package app.morphe.extension.music.sponsorblock.objects;

import java.util.function.Supplier;
import app.morphe.extension.music.settings.MusicSettingsStrings;
import app.reseam.runtime.ChoiceValue;
import app.reseam.runtime.ColorValue;
import app.morphe.extension.music.settings.SbSettings;

import android.graphics.Color;
import android.graphics.Paint;
import android.text.TextUtils;

import androidx.annotation.ColorInt;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;

import app.morphe.extension.shared.utils.Logger;
import app.morphe.extension.shared.utils.Utils;

public enum SegmentCategory {
    SPONSOR("sponsor", MusicSettingsStrings.INSTANCE::getRevancedSbSegmentsSponsor, MusicSettingsStrings.INSTANCE::getRevancedSbSegmentsSponsorSum, MusicSettingsStrings.INSTANCE::getRevancedSbSkipButtonSponsor, MusicSettingsStrings.INSTANCE::getRevancedSbSkippedSponsor,
            SbSettings.sbCategorySponsor, SbSettings.sbCategorySponsorColor),
    SELF_PROMO("selfpromo", MusicSettingsStrings.INSTANCE::getRevancedSbSegmentsSelfpromo, MusicSettingsStrings.INSTANCE::getRevancedSbSegmentsSelfpromoSum, MusicSettingsStrings.INSTANCE::getRevancedSbSkipButtonSelfpromo, MusicSettingsStrings.INSTANCE::getRevancedSbSkippedSelfpromo,
            SbSettings.sbCategorySelfPromo, SbSettings.sbCategorySelfPromoColor),
    INTERACTION("interaction", MusicSettingsStrings.INSTANCE::getRevancedSbSegmentsInteraction, MusicSettingsStrings.INSTANCE::getRevancedSbSegmentsInteractionSum, MusicSettingsStrings.INSTANCE::getRevancedSbSkipButtonInteraction, MusicSettingsStrings.INSTANCE::getRevancedSbSkippedInteraction,
            SbSettings.sbCategoryInteraction, SbSettings.sbCategoryInteractionColor),
    INTRO("intro", MusicSettingsStrings.INSTANCE::getRevancedSbSegmentsIntro, MusicSettingsStrings.INSTANCE::getRevancedSbSegmentsIntroSum,
            MusicSettingsStrings.INSTANCE::getRevancedSbSkipButtonIntroBeginning, () -> "revanced_sb_skip_button_intro_middle", MusicSettingsStrings.INSTANCE::getRevancedSbSkipButtonIntroEnd,
            MusicSettingsStrings.INSTANCE::getRevancedSbSkippedIntroBeginning, MusicSettingsStrings.INSTANCE::getRevancedSbSkippedIntroEnd, MusicSettingsStrings.INSTANCE::getRevancedSbSkippedIntroEnd,
            SbSettings.sbCategoryIntro, SbSettings.sbCategoryIntroColor),
    OUTRO("outro", MusicSettingsStrings.INSTANCE::getRevancedSbSegmentsOutro, MusicSettingsStrings.INSTANCE::getRevancedSbSegmentsOutroSum, MusicSettingsStrings.INSTANCE::getRevancedSbSkipButtonOutro, MusicSettingsStrings.INSTANCE::getRevancedSbSkippedOutro,
            SbSettings.sbCategoryOutro, SbSettings.sbCategoryOutroColor),
    PREVIEW("preview", MusicSettingsStrings.INSTANCE::getRevancedSbSegmentsPreview, MusicSettingsStrings.INSTANCE::getRevancedSbSegmentsPreviewSum,
            MusicSettingsStrings.INSTANCE::getRevancedSbSkipButtonPreviewBeginning, () -> "revanced_sb_skip_button_preview_middle", MusicSettingsStrings.INSTANCE::getRevancedSbSkipButtonPreviewEnd,
            MusicSettingsStrings.INSTANCE::getRevancedSbSkippedPreviewBeginning, MusicSettingsStrings.INSTANCE::getRevancedSbSkippedPreviewBeginning, MusicSettingsStrings.INSTANCE::getRevancedSbSkippedPreviewEnd,
            SbSettings.sbCategoryPreview, SbSettings.sbCategoryPreviewColor),
    HOOK("hook", MusicSettingsStrings.INSTANCE::getRevancedSbSegmentsHook, MusicSettingsStrings.INSTANCE::getRevancedSbSegmentsHookSum, MusicSettingsStrings.INSTANCE::getRevancedSbSkipButtonHook, MusicSettingsStrings.INSTANCE::getRevancedSbSkippedHook,
            SbSettings.sbCategoryHook, SbSettings.sbCategoryHookColor),
    FILLER("filler", MusicSettingsStrings.INSTANCE::getRevancedSbSegmentsFiller, MusicSettingsStrings.INSTANCE::getRevancedSbSegmentsFillerSum, MusicSettingsStrings.INSTANCE::getRevancedSbSkipButtonFiller, MusicSettingsStrings.INSTANCE::getRevancedSbSkippedFiller,
            SbSettings.sbCategoryFiller, SbSettings.sbCategoryFillerColor),
    MUSIC_OFFTOPIC("music_offtopic", MusicSettingsStrings.INSTANCE::getRevancedSbSegmentsNomusic, MusicSettingsStrings.INSTANCE::getRevancedSbSegmentsNomusicSum, MusicSettingsStrings.INSTANCE::getRevancedSbSkipButtonNomusic, MusicSettingsStrings.INSTANCE::getRevancedSbSkippedNomusic,
            SbSettings.sbCategoryMusicOfftopic, SbSettings.sbCategoryMusicOfftopicColor);

    private static final SegmentCategory[] categoriesWithoutUnsubmitted = new SegmentCategory[]{
            SPONSOR,
            SELF_PROMO,
            INTERACTION,
            INTRO,
            OUTRO,
            PREVIEW,
            HOOK,
            FILLER,
            MUSIC_OFFTOPIC,
    };
    private static final Map<String, SegmentCategory> mValuesMap = new HashMap<>(2 * categoriesWithoutUnsubmitted.length);

    /**
     * Categories currently enabled, formatted for an API call
     */
    public static String sponsorBlockAPIFetchCategories = "[]";

    static {
        for (SegmentCategory value : categoriesWithoutUnsubmitted)
            mValuesMap.put(value.keyValue, value);
    }

    @NonNull
    public static SegmentCategory[] categoriesWithoutUnsubmitted() {
        return categoriesWithoutUnsubmitted;
    }

    @NonNull
    public static SegmentCategory[] categoriesWithoutHighlights() {
        return categoriesWithoutUnsubmitted;
    }

    @Nullable
    public static SegmentCategory byCategoryKey(@NonNull String key) {
        return mValuesMap.get(key);
    }

    /**
     * Must be called if behavior of any category is changed
     */
    public static void updateEnabledCategories() {
        Utils.verifyOnMainThread();
        Logger.printDebug(() -> "updateEnabledCategories");
        SegmentCategory[] categories = categoriesWithoutUnsubmitted();
        List<String> enabledCategories = new ArrayList<>(categories.length);
        for (SegmentCategory category : categories) {
            if (category.behaviour != CategoryBehaviour.IGNORE) {
                enabledCategories.add(category.keyValue);
            }
        }

        //"[%22sponsor%22,%22outro%22,%22music_offtopic%22,%22intro%22,%22selfpromo%22,%22interaction%22,%22preview%22]";
        if (enabledCategories.isEmpty())
            sponsorBlockAPIFetchCategories = "[]";
        else
            sponsorBlockAPIFetchCategories = "[%22" + TextUtils.join("%22,%22", enabledCategories) + "%22]";
    }

    public static void loadAllCategoriesFromSettings() {
        for (SegmentCategory category : values()) {
            category.loadFromSettings();
        }
        updateEnabledCategories();
    }

    @NonNull
    public final String keyValue;
    @NonNull
    public final ChoiceValue behaviorSetting;
    @NonNull
    public final ColorValue colorSetting;

    @NonNull
    public final Supplier<String> title;
    @NonNull
    public final Supplier<String> description;

    /**
     * Skip button text, if the skip occurs in the first quarter of the video
     */
    @NonNull
    public final Supplier<String> skipButtonTextBeginning;
    /**
     * Skip button text, if the skip occurs in the middle half of the video
     */
    @NonNull
    public final Supplier<String> skipButtonTextMiddle;
    /**
     * Skip button text, if the skip occurs in the last quarter of the video
     */
    @NonNull
    public final Supplier<String> skipButtonTextEnd;
    /**
     * Skipped segment toast, if the skip occurred in the first quarter of the video
     */
    @NonNull
    public final Supplier<String> skippedToastBeginning;
    /**
     * Skipped segment toast, if the skip occurred in the middle half of the video
     */
    @NonNull
    public final Supplier<String> skippedToastMiddle;
    /**
     * Skipped segment toast, if the skip occurred in the last quarter of the video
     */
    @NonNull
    public final Supplier<String> skippedToastEnd;

    @NonNull
    public final Paint paint;

    /**
     * Category color with opacity applied. Value must be changed using
     * {@link #setColorWithOpacity(String)}.
     */
    @ColorInt
    private int color;

    /**
     * Value must be changed using {@link #setBehaviour(CategoryBehaviour)}.
     * Caller must also {@link #updateEnabledCategories()}.
     */
    @NonNull
    public CategoryBehaviour behaviour = CategoryBehaviour.SKIP_AUTOMATICALLY;

    SegmentCategory(String keyValue, Supplier<String> title, Supplier<String> description,
                    Supplier<String> skipButtonText,
                    Supplier<String> skippedToastText,
                    ChoiceValue behavior, ColorValue color) {
        this(keyValue, title, description,
                skipButtonText, skipButtonText, skipButtonText,
                skippedToastText, skippedToastText, skippedToastText,
                behavior, color);
    }

    SegmentCategory(String keyValue, Supplier<String> title, Supplier<String> description,
                    Supplier<String> skipButtonTextBeginning, Supplier<String> skipButtonTextMiddle, Supplier<String> skipButtonTextEnd,
                    Supplier<String> skippedToastBeginning, Supplier<String> skippedToastMiddle, Supplier<String> skippedToastEnd,
                    ChoiceValue behavior, ColorValue color) {
        this.keyValue = Objects.requireNonNull(keyValue);
        this.title = Objects.requireNonNull(title);
        this.description = Objects.requireNonNull(description);
        this.skipButtonTextBeginning = Objects.requireNonNull(skipButtonTextBeginning);
        this.skipButtonTextMiddle = Objects.requireNonNull(skipButtonTextMiddle);
        this.skipButtonTextEnd = Objects.requireNonNull(skipButtonTextEnd);
        this.skippedToastBeginning = Objects.requireNonNull(skippedToastBeginning);
        this.skippedToastMiddle = Objects.requireNonNull(skippedToastMiddle);
        this.skippedToastEnd = Objects.requireNonNull(skippedToastEnd);
        this.behaviorSetting = Objects.requireNonNull(behavior);
        this.colorSetting = Objects.requireNonNull(color);
        this.paint = new Paint();
        loadFromSettings();
    }

    private void loadFromSettings() {
        String behaviorString = behaviorSetting.getValue();
        CategoryBehaviour savedBehavior = CategoryBehaviour.byReVancedKeyValue(behaviorString);
        if (savedBehavior == null) {
            Logger.printException(() -> "Invalid behavior: " + behaviorString);
            behaviorSetting.reset();
            loadFromSettings();
            return;
        }
        this.behaviour = savedBehavior;

        color = colorSetting.getValue();
        paint.setColor(color);
    }

    public void setBehaviour(@NonNull CategoryBehaviour behaviour) {
        this.behaviour = Objects.requireNonNull(behaviour);
        this.behaviorSetting.setValue(behaviour.reVancedKeyValue);
    }

    /**
     * Sets the category color from a #AARRGGBB color string. Six-digit legacy values are
     * accepted by {@link Color#parseColor(String)} and saved in the new eight-digit format.
     */
    public void setColorWithOpacity(@NonNull String colorString) throws IllegalArgumentException {
        final int colorWithOpacity = Color.parseColor(colorString);
        colorSetting.setValue(colorWithOpacity);
        color = colorWithOpacity;
        paint.setColor(color);
    }

    /**
     * @return The default category color with opacity applied.
     */
    @ColorInt
    public int getDefaultColorWithOpacity() {
        return colorSetting.getDefault();
    }

    /**
     * @return The category color as a #AARRGGBB string for the color picker.
     */
    @NonNull
    public String getColorStringWithOpacity() {
        return String.format(Locale.US, "#%08X", color);
    }

    /**
     * @param segmentStartTime video time the segment category started
     * @param videoLength      length of the video
     * @return 'skipped segment' toast message
     */
    @NonNull
    Supplier<String> getSkippedToastText(long segmentStartTime, long videoLength) {
        if (videoLength == 0) {
            return skippedToastBeginning; // video is still loading.  Assume it's the beginning
        }
        final float position = segmentStartTime / (float) videoLength;
        if (position < 0.25f) {
            return skippedToastBeginning;
        } else if (position < 0.75f) {
            return skippedToastMiddle;
        }
        return skippedToastEnd;
    }
}
