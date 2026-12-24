package app.morphe.extension.shared.settings;

import app.reseam.runtime.ChoiceValue;
import app.reseam.runtime.NumberValue;
import app.reseam.runtime.Reseam;
import app.reseam.runtime.SettingValue;
import app.reseam.runtime.Settings;

/**
 * Typed reads and writes of Reseam settings that store numbers and enums as text.
 * An unparsable stored value resets to the default, as the RVX settings did on load.
 */
public final class SettingValues {
    private SettingValues() {
    }

    public static String bundle() {
        return BaseAppSettings.debug.getBundle();
    }

    /**
     * The stored settings of the bundle, for change listeners and reads by key.
     */
    public static Settings settings() {
        return Reseam.bundle(bundle()).getSettings();
    }

    public static int intValue(NumberValue setting) {
        return (int) Math.round(setting.getValue());
    }

    public static long longValue(NumberValue setting) {
        return Math.round(setting.getValue());
    }

    public static float floatValue(NumberValue setting) {
        return setting.getValue().floatValue();
    }

    public static int intDefault(NumberValue setting) {
        return (int) Math.round(setting.getDefault());
    }

    public static float floatDefault(NumberValue setting) {
        return setting.getDefault().floatValue();
    }

    public static void save(NumberValue setting, double value) {
        setting.setValue(value);
    }

    public static int intValue(SettingValue<String> setting) {
        try {
            int value = Integer.parseInt(setting.getValue().trim());
            return value;
        } catch (NumberFormatException ignored) {
        }
        setting.reset();
        return intDefault(setting);
    }

    public static long longValue(SettingValue<String> setting) {
        try {
            long value = Long.parseLong(setting.getValue().trim());
            return value;
        } catch (NumberFormatException ignored) {
        }
        setting.reset();
        return longDefault(setting);
    }

    public static float floatValue(SettingValue<String> setting) {
        try {
            float value = Float.parseFloat(setting.getValue().trim());
            return value;
        } catch (NumberFormatException ignored) {
        }
        setting.reset();
        return floatDefault(setting);
    }

    public static <E extends Enum<E>> E enumValue(ChoiceValue setting, Class<E> type) {
        return Enum.valueOf(type, setting.getValue());
    }

    public static int intDefault(SettingValue<String> setting) {
        return Integer.parseInt(setting.getDefault());
    }

    public static long longDefault(SettingValue<String> setting) {
        return Long.parseLong(setting.getDefault());
    }

    public static float floatDefault(SettingValue<String> setting) {
        return Float.parseFloat(setting.getDefault());
    }

    public static <E extends Enum<E>> E enumDefault(ChoiceValue setting, Class<E> type) {
        return Enum.valueOf(type, setting.getDefault());
    }

    public static void save(SettingValue<String> setting, int value) {
        setting.setValue(String.valueOf(value));
    }

    public static void save(SettingValue<String> setting, long value) {
        setting.setValue(String.valueOf(value));
    }

    public static void save(SettingValue<String> setting, float value) {
        setting.setValue(String.valueOf(value));
    }

    public static void save(ChoiceValue setting, Enum<?> value) {
        setting.setValue(value.name());
    }
}
