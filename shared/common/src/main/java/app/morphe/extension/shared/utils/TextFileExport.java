package app.morphe.extension.shared.utils;

import android.app.Activity;
import android.content.ContentResolver;
import android.net.Uri;

import java.io.BufferedWriter;
import java.io.OutputStream;
import java.io.OutputStreamWriter;
import java.nio.charset.StandardCharsets;
import java.util.Collection;
import java.util.function.Consumer;

import androidx.annotation.Nullable;

import app.reseam.runtime.Reseam;

/**
 * Saves text as a file where the user picks, one line per entry.
 */
public final class TextFileExport {

    /**
     * Asks where to save {@code fileName}, then writes {@code lines} to it. {@code onResult}
     * gets null when the file was written, else the reason it was not. A cancelled pick writes
     * nothing and calls nothing.
     */
    public static void save(Activity activity, String fileName, Collection<String> lines,
                            Consumer<String> onResult) {
        Reseam.saveFile(activity, fileName, "text/plain",
                file -> onResult.accept(write(activity.getContentResolver(), file, fileName, lines)));
    }

    @Nullable
    private static String write(ContentResolver resolver, Uri file, String fileName,
                                Collection<String> lines) {
        try {
            // Streamed line by line, so a large log is never joined into one string.
            try (OutputStream out = resolver.openOutputStream(file, "rwt");
                 BufferedWriter writer = new BufferedWriter(new OutputStreamWriter(out, StandardCharsets.UTF_8))) {
                boolean first = true;
                for (String line : lines) {
                    if (!first) writer.newLine();
                    writer.write(line);
                    first = false;
                }
            }
            return null;
        } catch (Exception ex) {
            Logger.printException(() -> "Could not save " + fileName, ex);
            return String.valueOf(ex.getMessage());
        }
    }
}
