/* Copyright 2026 Morphe. Adapted for Reseam RVX, 2026-12-10. */
package app.morphe.extension.shared.cast;

import app.morphe.extension.shared.utils.ResourceUtils;

public final class CastResources {
    private CastResources() {}
    public static String str(String key, Object... args) {
        String value = ResourceUtils.getString(key);
        return args.length == 0 ? value : String.format(value, args);
    }
}
