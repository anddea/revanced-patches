package app.morphe.extension.shared.settings.preference;

import java.util.Locale;

import app.morphe.extension.shared.settings.SettingValues;
import app.reseam.runtime.NumberValue;

/**
 * A whole-number setting picked on a seek bar from {@code min} to {@code max} in steps of
 * {@code step}, shown with {@code unit} after it.
 */
public record SeekBarSize(NumberValue setting, int min, int max, int step, String unit) {

    /** The stored value, held to the range a seek bar offers. */
    public int value() {
        return clamped(SettingValues.intValue(setting));
    }

    public int defaultValue() {
        return clamped(SettingValues.intDefault(setting));
    }

    public void save(int value) {
        setting.setValue((double) value);
    }

    public int clamped(int value) {
        return Math.max(min, Math.min(max, value));
    }

    public int steps() {
        return (max - min) / step;
    }

    public int progress(int value) {
        return (clamped(value) - min) / step;
    }

    public int valueAt(int progress) {
        return min + progress * step;
    }

    public String label(int value) {
        return String.format(Locale.ROOT, "%d%s", value, unit);
    }
}
