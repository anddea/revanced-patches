package app.morphe.extension.youtube.sponsorblock.objects;

import java.util.function.Supplier;
import app.morphe.extension.youtube.settings.YouTubeSettingsStrings;
import app.reseam.runtime.SettingValue;
import app.reseam.runtime.ColorValue;
import app.morphe.extension.youtube.settings.SbSettings;

import android.graphics.Color;
import android.graphics.Paint;
import android.text.Spannable;
import android.text.SpannableString;
import android.text.TextUtils;
import android.text.style.ForegroundColorSpan;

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

@SuppressWarnings({"unused", "FieldCanBeLocal"})
public enum SegmentCategory {
    SPONSOR("sponsor", YouTubeSettingsStrings.INSTANCE::getRevancedSbSegmentsSponsor, YouTubeSettingsStrings.INSTANCE::getRevancedSbSegmentsSponsorSum, YouTubeSettingsStrings.INSTANCE::getRevancedSbSkipButtonSponsor, YouTubeSettingsStrings.INSTANCE::getRevancedSbSkippedSponsor,
            SbSettings.sbCategorySponsor, SbSettings.sbCategorySponsorColor),
    SELF_PROMO("selfpromo", YouTubeSettingsStrings.INSTANCE::getRevancedSbSegmentsSelfpromo, YouTubeSettingsStrings.INSTANCE::getRevancedSbSegmentsSelfpromoSum, YouTubeSettingsStrings.INSTANCE::getRevancedSbSkipButtonSelfpromo, YouTubeSettingsStrings.INSTANCE::getRevancedSbSkippedSelfpromo,
            SbSettings.sbCategorySelfPromo, SbSettings.sbCategorySelfPromoColor),
    INTERACTION("interaction", YouTubeSettingsStrings.INSTANCE::getRevancedSbSegmentsInteraction, YouTubeSettingsStrings.INSTANCE::getRevancedSbSegmentsInteractionSum, YouTubeSettingsStrings.INSTANCE::getRevancedSbSkipButtonInteraction, YouTubeSettingsStrings.INSTANCE::getRevancedSbSkippedInteraction,
            SbSettings.sbCategoryInteraction, SbSettings.sbCategoryInteractionColor),
    /**
     * Unique category that is treated differently than the rest.
     */
    HIGHLIGHT("poi_highlight", YouTubeSettingsStrings.INSTANCE::getRevancedSbSegmentsHighlight, YouTubeSettingsStrings.INSTANCE::getRevancedSbSegmentsHighlightSum, YouTubeSettingsStrings.INSTANCE::getRevancedSbSkipButtonHighlight, YouTubeSettingsStrings.INSTANCE::getRevancedSbSkippedHighlight,
            SbSettings.sbCategoryHighlight, SbSettings.sbCategoryHighlightColor),
    INTRO("intro", YouTubeSettingsStrings.INSTANCE::getRevancedSbSegmentsIntro, YouTubeSettingsStrings.INSTANCE::getRevancedSbSegmentsIntroSum,
            YouTubeSettingsStrings.INSTANCE::getRevancedSbSkipButtonIntroBeginning, YouTubeSettingsStrings.INSTANCE::getRevancedSbSkipButtonIntroEnd, YouTubeSettingsStrings.INSTANCE::getRevancedSbSkipButtonIntroEnd,
            YouTubeSettingsStrings.INSTANCE::getRevancedSbSkippedIntroBeginning, YouTubeSettingsStrings.INSTANCE::getRevancedSbSkippedIntroEnd, YouTubeSettingsStrings.INSTANCE::getRevancedSbSkippedIntroEnd,
            SbSettings.sbCategoryIntro, SbSettings.sbCategoryIntroColor),
    OUTRO("outro", YouTubeSettingsStrings.INSTANCE::getRevancedSbSegmentsOutro, YouTubeSettingsStrings.INSTANCE::getRevancedSbSegmentsOutroSum, YouTubeSettingsStrings.INSTANCE::getRevancedSbSkipButtonOutro, YouTubeSettingsStrings.INSTANCE::getRevancedSbSkippedOutro,
            SbSettings.sbCategoryOutro, SbSettings.sbCategoryOutroColor),
    PREVIEW("preview", YouTubeSettingsStrings.INSTANCE::getRevancedSbSegmentsPreview, YouTubeSettingsStrings.INSTANCE::getRevancedSbSegmentsPreviewSum,
            YouTubeSettingsStrings.INSTANCE::getRevancedSbSkipButtonPreviewBeginning, YouTubeSettingsStrings.INSTANCE::getRevancedSbSkipButtonPreviewBeginning, YouTubeSettingsStrings.INSTANCE::getRevancedSbSkipButtonPreviewEnd,
            YouTubeSettingsStrings.INSTANCE::getRevancedSbSkippedPreviewBeginning, YouTubeSettingsStrings.INSTANCE::getRevancedSbSkippedPreviewBeginning, YouTubeSettingsStrings.INSTANCE::getRevancedSbSkippedPreviewEnd,
            SbSettings.sbCategoryPreview, SbSettings.sbCategoryPreviewColor),
    HOOK("hook", YouTubeSettingsStrings.INSTANCE::getRevancedSbSegmentsHook, YouTubeSettingsStrings.INSTANCE::getRevancedSbSegmentsHookSum, YouTubeSettingsStrings.INSTANCE::getRevancedSbSkipButtonHook, YouTubeSettingsStrings.INSTANCE::getRevancedSbSkippedHook,
            SbSettings.sbCategoryHook, SbSettings.sbCategoryHookColor),
    FILLER("filler", YouTubeSettingsStrings.INSTANCE::getRevancedSbSegmentsFiller, YouTubeSettingsStrings.INSTANCE::getRevancedSbSegmentsFillerSum, YouTubeSettingsStrings.INSTANCE::getRevancedSbSkipButtonFiller, YouTubeSettingsStrings.INSTANCE::getRevancedSbSkippedFiller,
            SbSettings.sbCategoryFiller, SbSettings.sbCategoryFillerColor),
    MUSIC_OFFTOPIC("music_offtopic", YouTubeSettingsStrings.INSTANCE::getRevancedSbSegmentsNomusic, YouTubeSettingsStrings.INSTANCE::getRevancedSbSegmentsNomusicSum, YouTubeSettingsStrings.INSTANCE::getRevancedSbSkipButtonNomusic, YouTubeSettingsStrings.INSTANCE::getRevancedSbSkippedNomusic,
            SbSettings.sbCategoryMusicOfftopic, SbSettings.sbCategoryMusicOfftopicColor),
    UNSUBMITTED("unsubmitted", () -> "", () -> "", YouTubeSettingsStrings.INSTANCE::getRevancedSbSkipButtonUnsubmitted, YouTubeSettingsStrings.INSTANCE::getRevancedSbSkippedUnsubmitted,
            SbSettings.sbCategoryUnsubmitted, SbSettings.sbCategoryUnsubmittedColor);

    private final Supplier<String> skipSponsorTextCompact = YouTubeSettingsStrings.INSTANCE::getRevancedSbSkipButtonCompact;
    private final Supplier<String> skipSponsorTextCompactHighlight = YouTubeSettingsStrings.INSTANCE::getRevancedSbSegmentsHighlight;

    private static final SegmentCategory[] categoriesWithoutHighlights = new SegmentCategory[]{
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

    private static final SegmentCategory[] categoriesWithoutUnsubmitted = new SegmentCategory[]{
            SPONSOR,
            SELF_PROMO,
            INTERACTION,
            HIGHLIGHT,
            INTRO,
            OUTRO,
            PREVIEW,
            HOOK,
            FILLER,
            MUSIC_OFFTOPIC,
    };

    public static final float CATEGORY_DEFAULT_OPACITY = 0.7f;

    private static final Map<String, SegmentCategory> mValuesMap = new HashMap<>(2 * categoriesWithoutUnsubmitted.length);

    /**
     * Categories currently enabled, formatted for an API call.
     */
    public static String sponsorBlockAPIFetchCategories = "[]";

    static {
        for (SegmentCategory value : categoriesWithoutUnsubmitted)
            mValuesMap.put(value.keyValue, value);
    }

    /**
     * Returns an array of categories excluding the unsubmitted category.
     */
    public static SegmentCategory[] categoriesWithoutUnsubmitted() {
        return categoriesWithoutUnsubmitted;
    }

    /**
     * Returns an array of categories excluding the highlight category.
     */
    public static SegmentCategory[] categoriesWithoutHighlights() {
        return categoriesWithoutHighlights;
    }

    /**
     * Retrieves a category by its key.
     */
    @Nullable
    public static SegmentCategory byCategoryKey(@NonNull String key) {
        return mValuesMap.get(key);
    }

    /**
     * Updates the list of enabled categories for API calls. Must be called when any category's behavior changes.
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

    /**
     * Loads all category settings from persistent storage.
     */
    public static void loadAllCategoriesFromSettings() {
        for (SegmentCategory category : values()) {
            category.loadFromSettings();
        }
        updateEnabledCategories();
    }

    private final String COLOR_DOT_STRING = "⬤";

    public final String keyValue;
    public final SettingValue<String> behaviorSetting;
    public final ColorValue colorSetting;

    public final Supplier<String> title;
    public final Supplier<String> description;

    /**
     * Skip button text, if the skip occurs in the first quarter of the video.
     */
    public final Supplier<String> skipButtonTextBeginning;
    /**
     * Skip button text, if the skip occurs in the middle half of the video.
     */
    public final Supplier<String> skipButtonTextMiddle;
    /**
     * Skip button text, if the skip occurs in the last quarter of the video.
     */
    public final Supplier<String> skipButtonTextEnd;
    /**
     * Skipped segment toast, if the skip occurred in the first quarter of the video.
     */
    public final Supplier<String> skippedToastBeginning;
    /**
     * Skipped segment toast, if the skip occurred in the middle half of the video.
     */
    public final Supplier<String> skippedToastMiddle;
    /**
     * Skipped segment toast, if the skip occurred in the last quarter of the video.
     */
    public final Supplier<String> skippedToastEnd;

    public final Paint paint;

    /**
     * Category color with opacity applied.
     */
    @ColorInt
    private int color;

    /**
     * Value must be changed using {@link #setBehaviour(CategoryBehaviour)}.
     * Caller must also call {@link #updateEnabledCategories()}.
     */
    public CategoryBehaviour behaviour = CategoryBehaviour.IGNORE;

    SegmentCategory(String keyValue, Supplier<String> title, Supplier<String> description,
                    Supplier<String> skipButtonText,
                    Supplier<String> skippedToastText,
                    SettingValue<String> behavior,
                    ColorValue color) {
        this(keyValue, title, description,
                skipButtonText, skipButtonText, skipButtonText,
                skippedToastText, skippedToastText, skippedToastText,
                behavior,
                color);
    }

    SegmentCategory(String keyValue, Supplier<String> title, Supplier<String> description,
                    Supplier<String> skipButtonTextBeginning, Supplier<String> skipButtonTextMiddle, Supplier<String> skipButtonTextEnd,
                    Supplier<String> skippedToastBeginning, Supplier<String> skippedToastMiddle, Supplier<String> skippedToastEnd,
                    SettingValue<String> behavior,
                    ColorValue color) {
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

    /**
     * Loads the category's behavior and color from settings.
     */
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

    /**
     * Sets the behavior of the category and saves it to settings.
     */
    public void setBehaviour(CategoryBehaviour behaviour) {
        this.behaviour = Objects.requireNonNull(behaviour);
        this.behaviorSetting.setValue(behaviour.reVancedKeyValue);
    }

    /**
     * Sets the segment color with opacity from a color string in #AARRGGBB format.
     */
    public void setColorWithOpacity(String colorString) throws IllegalArgumentException {
        int colorWithOpacity = Color.parseColor(colorString);
        colorSetting.setValue(colorWithOpacity);
        color = colorWithOpacity;
        paint.setColor(color);
    }

    /**
     * @param opacity [0, 1] opacity value.
     */
    public void setOpacity(double opacity) {
        color = Color.argb((int) (opacity * 255), Color.red(color), Color.green(color), Color.blue(color));
        paint.setColor(color);
    }

    /**
     * Gets the color with opacity applied (ARGB).
     */
    @ColorInt
    public int getColorWithOpacity() {
        return color;
    }

    /**
     * @return The default color with opacity applied.
     */
    @ColorInt
    public int getDefaultColorWithOpacity() {
        return colorSetting.getDefault();
    }

    /**
     * Gets the color as a hex string with opacity (#AARRGGBB).
     */
    public String getColorStringWithOpacity() {
        return String.format(Locale.US, "#%08X", getColorWithOpacity());
    }

    /**
     * @return The color as a hex string without opacity (#RRGGBB).
     */
    public String getColorStringWithoutOpacity() {
        final int colorNoOpacity = getColorWithOpacity() & 0x00FFFFFF;
        return String.format(Locale.US, "#%06X", colorNoOpacity);
    }

    /**
     * @return [0, 1] opacity value.
     */
    public double getOpacity() {
        double opacity = Color.alpha(color) / 255.0;
        return Math.round(opacity * 100.0) / 100.0; // Round to 2 decimal digits.
    }

    /**
     * Gets the title of the category.
     */
    public Supplier<String> getTitle() {
        return title;
    }

    /**
     * Gets the title with color dot.
     * Temporary workaround for:
     * <a href="https://github.com/ReVanced/revanced-patches/issues/5985">revanced-patches#5985</a>
     */
    public SpannableString getTitleWithColorDot() {
        SpannableString dotSpan = new SpannableString(COLOR_DOT_STRING + " " + title.get());
        dotSpan.setSpan(new ForegroundColorSpan(color), 0, 1,
                Spannable.SPAN_EXCLUSIVE_EXCLUSIVE);
        return dotSpan;
    }

    /**
     * Gets the skip button text based on segment position.
     *
     * @param segmentStartTime Video time the segment category started.
     * @param videoLength      Length of the video.
     * @return The skip button text.
     */
    Supplier<String> getSkipButtonText(long segmentStartTime, long videoLength) {
        if (SbSettings.sbCompactSkipButton.getValue()) {
            return (this == SegmentCategory.HIGHLIGHT)
                    ? skipSponsorTextCompactHighlight
                    : skipSponsorTextCompact;
        }

        if (videoLength == 0) {
            return skipButtonTextBeginning; // Video is still loading. Assume it's the beginning.
        }
        final float position = segmentStartTime / (float) videoLength;
        if (position < 0.25f) {
            return skipButtonTextBeginning;
        } else if (position < 0.75f) {
            return skipButtonTextMiddle;
        }
        return skipButtonTextEnd;
    }

    /**
     * Gets the skipped segment toast message based on segment position.
     *
     * @param segmentStartTime Video time the segment category started.
     * @param videoLength      Length of the video.
     * @return The skipped segment toast message.
     */
    Supplier<String> getSkippedToastText(long segmentStartTime, long videoLength) {
        if (videoLength == 0) {
            return skippedToastBeginning; // Video is still loading. Assume it's the beginning.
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
