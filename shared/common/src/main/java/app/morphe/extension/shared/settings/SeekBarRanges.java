/*
 * Copyright 2026 Morphe.
 * https://github.com/MorpheApp/morphe-patches
 *
 * See the included NOTICE file for GPLv3 Section 7 terms that apply to Morphe contributions.
 */

package app.morphe.extension.shared.settings;

import java.util.function.Supplier;
import app.morphe.extension.shared.settings.SharedSettingsStrings;
import androidx.annotation.Nullable;

import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

import app.morphe.extension.shared.utils.Logger;
import app.reseam.runtime.NumberValue;
import app.reseam.runtime.SettingValue;
import app.reseam.runtime.TextValue;

/**
 * The range of each number setting that RVX edited with a seek bar. Register a
 * {@link SeekBarConfig} for each setting via {@link #register(SeekBarConfig)}.
 */
public final class SeekBarRanges {

    /**
     * @param minLabel If not null, shown instead of the number when the value is the min,
     *                 such as for a min value that means "off".
     * @param maxLabel If not null, shown instead of the number when the value is the max,
     *                 such as for a max value that means "no limit".
     */
    public record SeekBarConfig(SettingValue<?> setting, int min, int max, int step, String unit,
                                int divisor, @Nullable Supplier<String> minLabel, @Nullable Supplier<String> maxLabel) {
        public SeekBarConfig(SettingValue<?> setting, int min, int max, int step, String unit) {
            this(setting, min, max, step, unit, 1);
        }

        public SeekBarConfig(SettingValue<?> setting, int min, int max, int step, String unit, int divisor) {
            this(setting, min, max, step, unit, divisor, null);
        }

        public SeekBarConfig(SettingValue<?> setting, int min, int max, int step, String unit,
                             int divisor, @Nullable Supplier<String> maxLabel) {
            this(setting, min, max, step, unit, divisor, null, maxLabel);
        }
    }

    private static final Map<String, SeekBarConfig> REGISTRY = new HashMap<>();

    static {
        SliderRanges.registerAll();
    }

    public static void register(SeekBarConfig config) {
        REGISTRY.put(config.setting.getKey(), config);
    }

    /** Returns the config registered for the given setting, or {@code null} if none. */
    @Nullable
    public static SeekBarConfig configFor(SettingValue<?> setting) {
        return configFor(setting.getKey());
    }

    @Nullable
    public static SeekBarConfig configFor(String key) {
        return REGISTRY.get(key);
    }

    /**
     * Returns the setting value clamped to the range of its seek bar, so imported or
     * hand edited data cannot make a feature use a value the slider never offers.
     * The registered range stays the only place the bounds are declared.
     */
    public static int clampToRange(NumberValue setting) {
        return clamp(setting, SettingValues.intValue(setting));
    }

    public static int clampToRange(TextValue setting) {
        return clamp(setting, SettingValues.intValue(setting));
    }

    private static int clamp(SettingValue<?> setting, int value) {
        SeekBarConfig config = configFor(setting);
        if (config == null) {
            Logger.printException(() -> "No seek bar range registered for: " + setting.getKey());
            return value;
        }
        return Math.max(config.min(), Math.min(config.max(), value));
    }
    public static String formatLabel(int value, SeekBarConfig config) {
        return formatValue(value, config);
    }

    private static String formatValue(int value, SeekBarConfig config) {
        if (value == config.min && config.minLabel != null) {
            return config.minLabel.get();
        }
        if (value == config.max && config.maxLabel != null) {
            return config.maxLabel.get();
        }
        if (config.divisor == 1) {
            return String.format(Locale.ROOT, "%d%s", value, config.unit);
        }
        return String.format(Locale.ROOT, "%.1f%s", (float) value / config.divisor, config.unit);
    }

    public static int valueToProgress(SeekBarConfig config, int value) {
        return (Math.max(config.min, Math.min(config.max, value)) - config.min) / config.step;
    }

    public static int progressToValue(SeekBarConfig config, int progress) {
        return config.min + progress * config.step;
    }
}
