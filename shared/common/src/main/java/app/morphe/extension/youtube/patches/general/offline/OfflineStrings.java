package app.morphe.extension.youtube.patches.general.offline;

import app.reseam.runtime.StringTable;

/** Uses the same bundled translations as the typed settings strings, including dynamic keys. */
public final class OfflineStrings {
    private static final StringTable TABLE = new StringTable("reseam/rvx-patches/strings/YouTubeSettingsStrings");
    private OfflineStrings() {}
    public static String str(String key, Object... args) {
        return args.length == 0 ? TABLE.get(key) : TABLE.format(key, args);
    }
}
