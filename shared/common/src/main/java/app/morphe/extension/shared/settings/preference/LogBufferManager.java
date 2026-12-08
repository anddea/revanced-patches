package app.morphe.extension.shared.settings.preference;

import app.morphe.extension.shared.settings.SharedSettingsStrings;
import app.morphe.extension.shared.settings.BaseAppSettings;

import android.app.Activity;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Date;
import java.util.Deque;
import java.util.Locale;
import java.util.Objects;
import java.util.concurrent.ConcurrentLinkedDeque;
import java.util.concurrent.atomic.AtomicInteger;

import app.morphe.extension.shared.patches.PatchStatus;
import app.morphe.extension.shared.utils.Logger;
import app.morphe.extension.shared.utils.PackageUtils;
import app.morphe.extension.shared.utils.TextFileExport;
import app.morphe.extension.shared.utils.Utils;
import app.reseam.runtime.Export;

/**
 * Manages a buffer for storing debug logs from {@link Logger}.
 * Stores just under 1MB of the most recent log data.
 * <p>
 * All methods are thread-safe.
 */
public final class LogBufferManager {
    /**
     * Maximum byte size of all buffer entries. Must be less than Android's 1 MB Binder transaction limit.
     */
    private static final int BUFFER_MAX_BYTES = 900_000;
    /**
     * Limit number of log lines.
     */
    private static final int BUFFER_MAX_SIZE = 10_000;

    private static final Deque<String> logBuffer = new ConcurrentLinkedDeque<>();
    private static final AtomicInteger logBufferByteSize = new AtomicInteger();

    /**
     * Appends a log message to the internal buffer if debugging is enabled.
     * The buffer is limited to approximately {@link #BUFFER_MAX_BYTES} or {@link #BUFFER_MAX_SIZE}
     * to prevent excessive memory usage.
     *
     * @param message The log message to append.
     */
    public static void appendToLogBuffer(String message) {
        Objects.requireNonNull(message);

        // It's very important that no Settings are used in this method,
        // as this code is used when a context is not set and thus referencing
        // a setting will crash the app.
        logBuffer.addLast(message);
        int newSize = logBufferByteSize.addAndGet(message.length());

        // Remove oldest entries if over the log size limits.
        while (newSize > BUFFER_MAX_BYTES || logBuffer.size() > BUFFER_MAX_SIZE) {
            String removed = logBuffer.pollFirst();
            if (removed == null) {
                // Thread race of two different calls to this method, and the other thread won.
                return;
            }

            newSize = logBufferByteSize.addAndGet(-removed.length());
        }
    }

    /**
     * Exports all logs from the internal buffer to the clipboard.
     * Displays a toast with the result.
     */
    @Export
    public static void exportToClipboard() {
        String message = exportToString();
        if (message == null) return;
        try {
            Utils.setClipboard(message);

            // Most (but not all) Android 13+ devices always show a "copied to clipboard" toast
            // and there is no way to programmatically detect if a toast will show or not.
            // Show a toast even if using Android 13+, but show ReVanced toast first (before copying to clipboard).
            Utils.showToastShort(SharedSettingsStrings.INSTANCE.getRevancedDebugLogsCopiedToClipboard());
        } catch (Exception ignored) {
            // Intent cannot contain more than 512KB (or 1024KB) of data at a time.
            // If the message size exceeds 512KB (or 1024KB), an 'android.os.TransactionTooLargeException' will be thrown:
            // https://stackoverflow.com/a/42158221
            // https://stackoverflow.com/a/67954710
            //
            // RVX supports 'Export debug logs as file', so this shouldn't be a major issue.
            Utils.showToastShort(SharedSettingsStrings.INSTANCE.getRevancedDebugLogsFailedToCopyToClipboard());
        }
    }

    /**
     * Saves all logs from the internal buffer as a file in a folder the user picks.
     */
    @Export
    public static void exportToFile(Activity activity) {
        if (!BaseAppSettings.debug.getValue()) {
            Utils.showToastShort(SharedSettingsStrings.INSTANCE.getRevancedDebugLogsDisabled());
            return;
        }
        Collection<String> lines = exportToLines();
        if (lines == null) return;
        String fileName = PackageUtils.getAppLabel() + "_v" + PackageUtils.getAppVersionName()
                + ("Unknown".equals(PatchStatus.PatchVersion()) ? "" : "_rvp_v" + PatchStatus.PatchVersion())
                + "_log_" + new SimpleDateFormat("yyyy-MM-dd", Locale.US).format(new Date());
        TextFileExport.save(activity, fileName, lines, error -> Utils.showToastShort(error == null
                ? SharedSettingsStrings.INSTANCE.getRevancedDebugLogsExportSuccess()
                : SharedSettingsStrings.INSTANCE.revancedDebugLogsFailedToExport(error)));
    }

    public static String exportToString() {
        Collection<String> lines = exportToLines();
        return lines == null ? null : String.join("\n", lines);
    }

    /**
     * Returns a snapshot for file exports without joining the buffer into one large string.
     * The snapshot keeps logs generated during the file write out of the export.
     */
    public static Collection<String> exportToLines() {
        try {
            if (!BaseAppSettings.debug.getValue()) {
                Utils.showToastShort(SharedSettingsStrings.INSTANCE.getRevancedDebugLogsDisabled());
                return null;
            }

            if (logBuffer.isEmpty()) {
                Utils.showToastShort(SharedSettingsStrings.INSTANCE.getRevancedDebugLogsNoneFound());
                clearLogBufferData(); // Clear toast log entry that was just created.
                return null;
            }

            return new ArrayList<>(logBuffer);
        } catch (Exception ex) {
            // Handle security exception if clipboard access is denied.
            String errorMessage = SharedSettingsStrings.INSTANCE.revancedDebugLogsFailedToExport(String.valueOf(ex.getMessage()));
            Utils.showToastLong(errorMessage);
            Logger.printDebug(() -> errorMessage, ex);
        }
        return null;
    }

    private static void clearLogBufferData() {
        // Cannot simply clear the log buffer because there is no
        // write lock for both the deque and the atomic int.
        // Instead pop off log entries and decrement the size one by one.
        while (!logBuffer.isEmpty()) {
            String removed = logBuffer.pollFirst();
            if (removed != null) {
                logBufferByteSize.addAndGet(-removed.length());
            }
        }
    }

    /**
     * Clears the internal log buffer and displays a toast with the result.
     */
    @Export
    public static void clearLogBuffer() {
        if (!BaseAppSettings.debug.getValue()) {
            Utils.showToastShort(SharedSettingsStrings.INSTANCE.getRevancedDebugLogsDisabled());
            return;
        }

        // Show toast before clearing, otherwise toast log will still remain.
        Utils.showToastShort(SharedSettingsStrings.INSTANCE.getRevancedDebugLogsClearToast());
        clearLogBufferData();
    }
}
