package app.morphe.extension.shared.patches.components;

import java.io.ByteArrayOutputStream;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.util.HashSet;
import java.util.Set;

/** Data reachable from one table, excluding sibling tables in the same FlatBuffer allocation. */
final class FlatBufferComponent {
    private static final int MAX_NODES = 4096;
    private static final int MAX_BYTES = 262144;
    private final ByteBuffer buffer;
    private final Set<Integer> visited = new HashSet<>();
    private final ByteArrayOutputStream data = new ByteArrayOutputStream();

    private FlatBufferComponent(ByteBuffer buffer) {
        this.buffer = buffer.duplicate().order(ByteOrder.LITTLE_ENDIAN);
    }

    static byte[] read(ByteBuffer buffer, int tablePosition) {
        if (buffer == null || tablePosition < 0) return new byte[0];
        FlatBufferComponent reader = new FlatBufferComponent(buffer);
        if (!reader.table(tablePosition, 0)) return new byte[0];
        return reader.data.toByteArray();
    }

    private boolean range(int start, long size) {
        return start >= 0 && size >= 0 && size <= (long) buffer.limit() - start;
    }

    private boolean table(int position, int depth) {
        if (depth > 32 || !range(position, 4)) return false;
        long vtableLong = (long) position - buffer.getInt(position);
        if (vtableLong < 0 || vtableLong > Integer.MAX_VALUE) return false;
        int vtable = (int) vtableLong;
        if (!range(vtable, 4)) return false;
        int size = Short.toUnsignedInt(buffer.getShort(vtable));
        int objectSize = Short.toUnsignedInt(buffer.getShort(vtable + 2));
        if (size < 4 || (size & 1) != 0 || objectSize < 4
                || !range(vtable, size) || !range(position, objectSize)) return false;
        // Validate all entries before following any reference.
        for (int entry = 4; entry < size; entry += 2) {
            int offset = Short.toUnsignedInt(buffer.getShort(vtable + entry));
            if (offset != 0 && (offset < 4 || offset >= objectSize)) return false;
        }
        if (visited.size() >= MAX_NODES || !visited.add(position)) return true;
        for (int entry = 4; entry < size; entry += 2) {
            int offset = Short.toUnsignedInt(buffer.getShort(vtable + entry));
            if (offset == 0 || offset + 4 > objectSize) continue;
            int field = position + offset;
            long target = (long) field + Integer.toUnsignedLong(buffer.getInt(field));
            // FlatBuffer references point forward outside their containing table.
            if (target >= (long) position + objectSize && target <= Integer.MAX_VALUE) {
                reference((int) target, depth + 1);
            }
        }
        return true;
    }

    private void reference(int position, int depth) {
        if (depth > 32 || data.size() >= MAX_BYTES || visited.size() >= MAX_NODES
                || !range(position, 4) || visited.contains(position)) return;
        if (table(position, depth)) return;
        int length = buffer.getInt(position);
        if (length < 0 || length > MAX_BYTES || !range(position + 4, length)) return;
        visited.add(position);
        // Strings and byte vectors contain this component's labels, icons and serialized model.
        int count = Math.min(length, MAX_BYTES - data.size());
        for (int i = 0; i < count; i++) data.write(buffer.get(position + 4 + i));
        if (data.size() < MAX_BYTES) data.write(0);
        // A vector of offsets can contain nested tables or strings. Never scan beyond its entries.
        if (length > MAX_NODES || !range(position + 4, (long) length * 4)) return;
        long end = (long) position + 4 + (long) length * 4;
        // A string/byte vector is not a vector of references. Validate the whole vector
        // before following anything, so its trailing allocation cannot expose a sibling.
        for (int i = 0; i < length; i++) {
            int field = position + 4 + i * 4;
            long offset = Integer.toUnsignedLong(buffer.getInt(field));
            long target = (long) field + offset;
            if (offset != 0 && (target < end || target > Integer.MAX_VALUE || !range((int) target, 4))) return;
        }
        for (int i = 0; i < length; i++) {
            int field = position + 4 + i * 4;
            long target = (long) field + Integer.toUnsignedLong(buffer.getInt(field));
            if (target >= end && target <= Integer.MAX_VALUE) reference((int) target, depth + 1);
        }
    }
}
