package app.morphe.extension.shared.patches.components;

import java.nio.ByteBuffer;
import java.util.List;

/** JVM boundary for methods implemented in the target APK by the patcher. */
public final class LithoBridge {
    public static void addFilters(List<Filter> filters) { }
    public static void addLegacyFilters(List<Filter> filters) {
        filters.add(new app.morphe.extension.youtube.patches.components.ExploreMenuFilter());
        filters.add(new Filter() {
            private final StringFilterGroup group = new StringFilterGroup(null, "legacy_buffer_probe");
            { addPathCallbacks(group); }
            @Override public boolean isFiltered(String path, String identifier, String allValue,
                    byte[] buffer, StringFilterGroup matchedGroup, FilterContentType type, int index) {
                return new String(buffer, java.nio.charset.StandardCharsets.UTF_8).equals("yt_outline_audio");
            }
        });
    }
    public static byte[] encodeElement(Object element) { return null; }
    public record FlatElement(ByteBuffer buffer, int position) { }
    public static ByteBuffer flatBuffer(Object element) { return element instanceof FlatElement flat ? flat.buffer() : null; }
    public static int flatBufferPosition(Object element) { return element instanceof FlatElement flat ? flat.position() : -1; }
}
