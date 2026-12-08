package app.morphe.extension.shared.patches.components;

import app.morphe.extension.shared.settings.BaseAppSettings;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import org.apache.commons.lang3.StringUtils;

import java.nio.ByteBuffer;
import java.util.ArrayList;
import java.util.List;

import app.morphe.extension.shared.utils.Logger;
import app.morphe.extension.shared.utils.StringTrieSearch;
import app.reseam.runtime.Export;

@SuppressWarnings("unused")
public final class LegacyLithoFilterPatch {
    /**
     * Simple wrapper to pass the litho parameters through the prefix search.
     */
    private static final class FlatComponent {
        final ByteBuffer buffer;
        final int position;
        byte[] data;
        FlatComponent(ByteBuffer buffer, int position) { this.buffer = buffer; this.position = position; }
        byte[] data() {
            if (data == null) data = FlatBufferComponent.read(buffer, position);
            return data;
        }
    }
    private static final ThreadLocal<FlatComponent> flatComponentThreadLocal = new ThreadLocal<>();

    private static final class LithoFilterParameters {
        final String identifier;
        final String path;
        final String allValue;
        final byte[] buffer;
        final String accessibility;
        final byte[] directBuffer;
        final Object contextSource;
        final boolean useModernFilterData;
        final FlatComponent flatComponent;

        LithoFilterParameters(String lithoPath, @Nullable String lithoIdentifier, Object contextSource,
                              byte[] buffer, String accessibility, byte[] directBuffer,
                              boolean useModernFilterData) {
            this.path = lithoPath;
            this.identifier = lithoIdentifier;
            this.allValue = contextSource.toString();
            this.buffer = buffer;
            this.accessibility = accessibility;
            this.directBuffer = directBuffer;
            this.contextSource = contextSource;
            this.useModernFilterData = useModernFilterData;
            this.flatComponent = flatComponentThreadLocal.get();
        }

        @NonNull
        @Override
        public String toString() {
            // Estimate the percentage of the buffer that are Strings.
            StringBuilder builder = new StringBuilder(Math.max(100, buffer.length / 2));
            builder.append("\nID: ");
            builder.append(identifier);
            builder.append("\nPath: ");
            builder.append(path);
            if (BaseAppSettings.debugProtobuffer.getValue()) {
                builder.append("\nBufferStrings: ");
                findAsciiStrings(builder, buffer);
            }

            return builder.toString();
        }

        /**
         * Search through a byte array for all ASCII strings.
         */
        static void findAsciiStrings(StringBuilder builder, byte[] buffer) {
            // Valid ASCII values (ignore control characters).
            final int minimumAscii = 32;  // 32 = space character
            final int maximumAscii = 126; // 127 = delete character
            final int minimumAsciiStringLength = 4; // Minimum length of an ASCII string to include.
            String delimitingCharacter = "❙"; // Non-ASCII character, to allow easier log filtering.

            final int length = buffer.length;
            int start = 0;
            int end = 0;
            while (end < length) {
                int value = buffer[end];
                if (value < minimumAscii || value > maximumAscii || end == length - 1) {
                    if (end - start >= minimumAsciiStringLength) {
                        for (int i = start; i < end; i++) {
                            builder.append((char) buffer[i]);
                        }
                        builder.append(delimitingCharacter);
                    }
                    start = end + 1;
                }
                end++;
            }
        }
    }

    /**
     * Litho layout fixed thread pool size override.
     * <p>
     * Unpatched YouTube uses a layout fixed thread pool between 1 and 3 threads:
     * <pre>
     * 1 thread - > Device has less than 6 cores
     * 2 threads -> Device has over 6 cores and less than 6GB of memory
     * 3 threads -> Device has over 6 cores and more than 6GB of memory
     * </pre>
     * <p>
     * Using more than 1 thread causes layout issues such as the "You" tab watch/playlist shelf
     * that is sometimes incorrectly hidden (ReVanced is not hiding it), and seems to
     * fix a race issue if using the active navigation tab status with litho filtering.
     */
    private static final int LITHO_LAYOUT_THREAD_POOL_SIZE = 1;

    private static final List<Filter> filters = new ArrayList<>();

    private static final StringTrieSearch pathSearchTree = new StringTrieSearch();
    private static final StringTrieSearch identifierSearchTree = new StringTrieSearch();
    private static final StringTrieSearch allValueSearchTree = new StringTrieSearch();

    private static final byte[] EMPTY_BYTE_ARRAY = new byte[0];

    /**
     * Because litho filtering is multithreaded and the buffer is passed in from a different injection point,
     * the buffer is saved to a ThreadLocal so each calling thread does not interfere with other threads.
     */
    private static final ThreadLocal<byte[]> bufferThreadLocal = new ThreadLocal<>();
    /**
     * v20.21 exposes the encoded buffer for the component currently being created. Keep it separate
     * from {@link #bufferThreadLocal}, which existing legacy filters rely on.
     */
    private static final ThreadLocal<byte[]> directBufferThreadLocal = new ThreadLocal<>();
    private static final ThreadLocal<DirectByteBufferCache> directByteBufferCacheThreadLocal = new ThreadLocal<>();

    /** Retains one copy while subcomponents share the same direct FlatBuffer. */
    private record DirectByteBufferCache(ByteBuffer source, byte[] copy) { }


    static {
        LithoBridge.addLegacyFilters(filters);

        for (Filter filter : filters) {
            filterUsingCallbacks(identifierSearchTree, filter,
                    filter.identifierCallbacks, Filter.FilterContentType.IDENTIFIER);
            filterUsingCallbacks(pathSearchTree, filter,
                    filter.pathCallbacks, Filter.FilterContentType.PATH);
            filterUsingCallbacks(allValueSearchTree, filter,
                    filter.allValueCallbacks, Filter.FilterContentType.ALLVALUE);
        }

        Logger.printDebug(() -> "Using: "
                + identifierSearchTree.numberOfPatterns() + " identifier filters"
                + " (" + identifierSearchTree.getEstimatedMemorySize() + " KB), "
                + pathSearchTree.numberOfPatterns() + " path filters"
                + " (" + pathSearchTree.getEstimatedMemorySize() + " KB)");
    }

    private static void filterUsingCallbacks(StringTrieSearch pathSearchTree,
                                             Filter filter, List<StringFilterGroup> groups,
                                             Filter.FilterContentType type) {
        String filterSimpleName = filter.getClass().getSimpleName();

        for (StringFilterGroup group : groups) {
            if (!group.includeInSearch()) {
                continue;
            }

            for (String pattern : group.filters) {
                pathSearchTree.addPattern(pattern, (textSearched, matchedStartIndex,
                                                    matchedLength, callbackParameter) -> {
                            if (!group.isEnabled()) return false;

                            LithoFilterParameters parameters = (LithoFilterParameters) callbackParameter;
                            byte[] componentBuffer = parameters.flatComponent != null
                                    && filter.useScopedFlatBufferInLegacyBridge(parameters.path)
                                    ? parameters.flatComponent.data() : parameters.directBuffer;
                            final boolean isFiltered;
                            if (parameters.useModernFilterData
                                    && filter.useModernFilterDataInLegacyBridge()) {
                                isFiltered = filter.isFiltered(
                                        parameters.contextSource,
                                        parameters.identifier,
                                        parameters.accessibility,
                                        parameters.path,
                                        componentBuffer,
                                        group,
                                        type,
                                        matchedStartIndex
                                );
                            } else {
                                isFiltered = filter.isFiltered(
                                        parameters.path,
                                        parameters.identifier,
                                        parameters.allValue,
                                        filter.useDirectBufferInLegacyBridge()
                                                ? componentBuffer : parameters.buffer,
                                        group,
                                        type,
                                        matchedStartIndex
                                );
                            }

                            if (isFiltered && BaseAppSettings.debug.getValue()) {
                                if (type == Filter.FilterContentType.IDENTIFIER) {
                                    Logger.printDebug(() -> "Filtered " + filterSimpleName
                                            + " identifier: " + parameters.identifier);
                                } else if (type == Filter.FilterContentType.PATH) {
                                    Logger.printDebug(() -> "Filtered " + filterSimpleName
                                            + " path: " + parameters.path);
                                } else if (type == Filter.FilterContentType.ALLVALUE) {
                                    Logger.printDebug(() -> "Filtered " + filterSimpleName
                                            + " object: " + parameters.allValue);
                                }
                            }

                            return isFiltered;
                        }
                );
            }
        }
    }

    /**
     * Injection point.  Called off the main thread.
     * Targets 20.22+.
     */
    public static void setProtoBuffer(byte[] buffer) {
        // Set the buffer to a thread local.  The buffer will remain in memory, even after the call to #filter completes.
        // This is intentional, as it appears the buffer can be set once and then filtered multiple times.
        // The buffer will be cleared from memory after a new buffer is set by the same thread,
        // or when the calling thread eventually dies.
        bufferThreadLocal.set(buffer);
    }

    /**
     * Injection point.  Called off the main thread.
     * Targets 20.21 and lower.
     */
    @Export(name = "setProtoByteBuffer")
    public static void setProtoBuffer(@Nullable ByteBuffer buffer) {
        // Set the buffer to a thread local.  The buffer will remain in memory, even after the call to #filter completes.
        // This is intentional, as it appears the buffer can be set once and then filtered multiple times.
        // The buffer will be cleared from memory after a new buffer is set by the same thread,
        // or when the calling thread eventually dies.
        if (buffer == null || !buffer.hasArray()) {
            // It appears the buffer can be cleared out just before the call to #filter()
            // Ignore this null value and retain the last buffer that was set.
            Logger.printDebug(() -> "Ignoring null or empty buffer: " + buffer);
        } else {
            setProtoBuffer(buffer.array());
        }
    }

    /**
     * Injection point. Supplies the buffer belonging to the component currently being created
     * without replacing the legacy parent buffer used by existing filters.
     */
    @Export
    public static void setComponentBuffer(@Nullable Object element) {
        byte[] encoded = LithoBridge.encodeElement(element);
        if (encoded != null) {
            setDirectProtoBuffer(encoded);
        } else {
            ByteBuffer buffer = LithoBridge.flatBuffer(element);
            setDirectProtoBuffer(buffer);
            if (buffer != null) flatComponentThreadLocal.set(new FlatComponent(buffer, LithoBridge.flatBufferPosition(element)));
        }
    }

    public static void setDirectProtoBuffer(@Nullable byte[] buffer) {
        flatComponentThreadLocal.remove();
        directBufferThreadLocal.set(buffer == null ? EMPTY_BYTE_ARRAY : buffer);
    }

    /** @return The current component buffer for filters that also run before the v20.21 bridge. */
    public static byte[] getDirectProtoBuffer() {
        byte[] buffer = directBufferThreadLocal.get();
        return buffer == null ? EMPTY_BYTE_ARRAY : buffer;
    }

    /**
     * Buffer of Elements components backed by a FlatBuffer instead of UPB.
     *
     * <p>Direct buffers cannot expose an array. Copy them once per backing buffer and reuse the
     * copy while its subcomponents are converted.</p>
     */
    public static void setDirectProtoBuffer(@Nullable ByteBuffer buffer) {
        if (buffer == null) {
            setDirectProtoBuffer(EMPTY_BYTE_ARRAY);
            return;
        }
        if (buffer.hasArray()) {
            setDirectProtoBuffer(buffer.array());
            return;
        }

        DirectByteBufferCache cache = directByteBufferCacheThreadLocal.get();
        if (cache == null || cache.source() != buffer) {
            ByteBuffer duplicate = buffer.duplicate();
            duplicate.clear();
            byte[] copy = new byte[duplicate.remaining()];
            duplicate.get(copy);
            cache = new DirectByteBufferCache(buffer, copy);
            directByteBufferCacheThreadLocal.set(cache);
        }
        setDirectProtoBuffer(cache.copy());
    }

    /**
     * Injection point.  Called off the main thread, and commonly called by multiple threads at the same time.
     */
    @Export
    public static boolean isFiltered(StringBuilder pathBuilder, String identifier, @NonNull Object object) {
        byte[] directBuffer = directBufferThreadLocal.get();
        return isFiltered(pathBuilder, identifier, object, "",
                directBuffer == null ? EMPTY_BYTE_ARRAY : directBuffer, false);
    }

    /**
     * Injection point for YouTube v20.21. Existing filters continue to receive legacy data, while
     * filters that explicitly opt in receive the accessibility and direct component buffer data.
     */
    @Export(name = "isFilteredWithAccessibility")
    public static boolean isFiltered(String identifier, @Nullable String accessibilityId,
                                     @Nullable String accessibilityText, StringBuilder pathBuilder,
                                     @NonNull Object object) {
        StringBuilder accessibility = new StringBuilder();
        if (!StringUtils.isBlank(accessibilityId)) {
            accessibility.append(accessibilityId);
        }
        if (!StringUtils.isBlank(accessibilityText)) {
            if (accessibility.length() > 0) {
                accessibility.append('|');
            }
            accessibility.append(accessibilityText);
        }

        byte[] directBuffer = directBufferThreadLocal.get();
        if (directBuffer == null) {
            directBuffer = EMPTY_BYTE_ARRAY;
        }

        return isFiltered(pathBuilder, identifier, object, accessibility.toString(), directBuffer, true);
    }

    private static boolean isFiltered(StringBuilder pathBuilder, String identifier,
                                      @NonNull Object object, String accessibility,
                                      byte[] directBuffer, boolean useModernFilterData) {
        try {
            if (StringUtils.isEmpty(identifier) && pathBuilder.length() == 0) {
                return false;
            }

            byte[] buffer = bufferThreadLocal.get();
            // Potentially the buffer may have been null or never set up until now.
            // Use an empty buffer so the litho id/path filters still work correctly.
            if (buffer == null) {
                buffer = EMPTY_BYTE_ARRAY;
            }

            LithoFilterParameters parameter = new LithoFilterParameters(
                    pathBuilder.toString(),
                    identifier,
                    object,
                    buffer,
                    accessibility,
                    directBuffer,
                    useModernFilterData
            );
            Logger.printDebug(() -> "Searching " + parameter);

            if (identifierSearchTree.matches(identifier, parameter)
                    || pathSearchTree.matches(parameter.path, parameter)) {
                return true;
            }

            if (allValueSearchTree.matches(parameter.allValue, parameter)) {
                return true;
            }
        } catch (Exception ex) {
            Logger.printException(() -> "isFiltered failure", ex);
        }

        return false;
    }

    /**
     * Injection point.
     */
    @Export
    public static int getExecutorCorePoolSize(int originalCorePoolSize) {
        if (originalCorePoolSize != LITHO_LAYOUT_THREAD_POOL_SIZE) {
            Logger.printDebug(() -> "Overriding core thread pool size from: " + originalCorePoolSize
                    + " to: " + LITHO_LAYOUT_THREAD_POOL_SIZE);
        }

        return LITHO_LAYOUT_THREAD_POOL_SIZE;
    }

    /**
     * Injection point.
     */
    @Export
    public static int getExecutorMaxThreads(int originalMaxThreads) {
        if (originalMaxThreads != LITHO_LAYOUT_THREAD_POOL_SIZE) {
            Logger.printDebug(() -> "Overriding max thread pool size from: " + originalMaxThreads
                    + " to: " + LITHO_LAYOUT_THREAD_POOL_SIZE);
        }

        return LITHO_LAYOUT_THREAD_POOL_SIZE;
    }
}
