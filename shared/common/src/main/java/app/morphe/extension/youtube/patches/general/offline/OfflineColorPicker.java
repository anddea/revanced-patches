package app.morphe.extension.youtube.patches.general.offline;

import android.app.AlertDialog;
import android.app.Dialog;
import android.content.Context;
import android.graphics.Color;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.SeekBar;
import java.util.Locale;
import java.util.function.IntConsumer;
import app.morphe.extension.shared.utils.Utils;

/** Transient subtitle colour editor, independent of the legacy preference framework. */
final class OfflineColorPicker {
    static Dialog showRgbPicker(Context context, String title, int initial, int defaultColor,
                                IntConsumer applied, Runnable dismissed) {
        LinearLayout content = new LinearLayout(context);
        content.setOrientation(LinearLayout.VERTICAL);
        int padding = Utils.dipToPixels(24);
        content.setPadding(padding, padding, padding, 0);
        EditText hex = new EditText(context);
        hex.setSingleLine(true);
        hex.setText(String.format(Locale.ROOT, "#%06X", initial & 0xFFFFFF));
        content.addView(hex);
        SeekBar[] channels = new SeekBar[3];
        for (int i = 0; i < 3; i++) {
            SeekBar slider = channels[i] = new SeekBar(context);
            slider.setMax(255);
            slider.setProgress((initial >> (16 - 8 * i)) & 255);
            slider.setContentDescription(new String[]{"Red", "Green", "Blue"}[i]);
            content.addView(slider);
            slider.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
                public void onStartTrackingTouch(SeekBar bar) {}
                public void onStopTrackingTouch(SeekBar bar) {}
                public void onProgressChanged(SeekBar bar, int value, boolean fromUser) {
                    if (fromUser) hex.setText(String.format(Locale.ROOT, "#%02X%02X%02X",
                            channels[0].getProgress(), channels[1].getProgress(), channels[2].getProgress()));
                }
            });
        }
        AlertDialog dialog = new AlertDialog.Builder(context).setTitle(title).setView(content)
                .setPositiveButton(android.R.string.ok, null)
                .setNegativeButton(android.R.string.cancel, null)
                .setNeutralButton(OfflineStrings.str("revanced_offline_subtitles_reset"), null).create();
        dialog.setOnDismissListener(ignored -> dismissed.run());
        dialog.setOnShowListener(ignored -> {
            dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(view -> {
                try {
                    String value = hex.getText().toString().trim();
                    if (!value.matches("#[0-9A-Fa-f]{6}")) throw new IllegalArgumentException();
                    applied.accept(Color.parseColor(value) | 0xFF000000);
                    dialog.dismiss();
                } catch (IllegalArgumentException ex) { hex.setError("#RRGGBB"); }
            });
            dialog.getButton(AlertDialog.BUTTON_NEUTRAL).setOnClickListener(view -> {
                for (int i = 0; i < 3; i++) channels[i].setProgress((defaultColor >> (16 - i * 8)) & 255);
                hex.setText(String.format(Locale.ROOT, "#%06X", defaultColor & 0xFFFFFF));
            });
        });
        dialog.show();
        return dialog;
    }
}
