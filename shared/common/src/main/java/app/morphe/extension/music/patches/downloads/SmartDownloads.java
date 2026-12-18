package app.morphe.extension.music.patches.downloads;

import android.content.SharedPreferences;

import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import app.morphe.extension.music.patches.DownloadsPatch;
import app.morphe.extension.music.settings.MiscellaneousSettings;
import app.morphe.extension.shared.patches.BaseInAppDownloadsPatch;
import app.morphe.extension.shared.utils.Logger;
import app.morphe.extension.shared.utils.Utils;
import app.reseam.runtime.Export;

public final class SmartDownloads extends BaseInAppDownloadsPatch {
    public interface Runner {
        void rvxRequestDownload(byte[] command, Map<?, ?> context);
    }

    private static volatile Runner runner;

    @Export
    public static void onRunner(Object instance) {
        runner = (Runner) instance;
    }

    private static boolean enabled() {
        return DownloadsPatch.isEnabled() && MiscellaneousSettings.smartDownloadsListened.getValue();
    }

    @Export
    public static void onSongPlayed(String videoId) {
        if (videoId == null || videoId.isEmpty() || runner == null || !enabled()) return;
        Utils.runOnMainThread(() -> request(videoId));
    }

    // Serialize requests on the main thread. The limit counts requests across app restarts.
    private static void request(String videoId) {
        if (!enabled()) return;
        try {
            SharedPreferences prefs = Utils.getContext().getSharedPreferences("revanced_smart_downloads", 0);
            Set<String> requested = prefs.getStringSet("requested", Collections.emptySet());
            int limit = Integer.parseInt(MiscellaneousSettings.smartDownloadsLimit.getValue());
            if (requested.size() >= limit || requested.contains(videoId)) return;

            runner.rvxRequestDownload(
                    saveVideoCommand(videoId, List.of()).toByteArray(), Collections.emptyMap());
            Set<String> updated = new HashSet<>(requested);
            updated.add(videoId);
            prefs.edit().putStringSet("requested", updated).apply();
        } catch (Exception ex) {
            Logger.printException(() -> "Smart download request failed", ex);
        }
    }
}
