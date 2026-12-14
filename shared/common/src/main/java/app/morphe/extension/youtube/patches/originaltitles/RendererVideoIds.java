package app.morphe.extension.youtube.patches.originaltitles;

import androidx.annotation.Nullable;

import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Finds the video of a renderer that does not use Litho, such as a video of a playlist that can be edited.
 * The fields of the renderers are obfuscated and change with the app version, so the video id is found
 * in the thumbnail urls of the renderer and its sub messages, as for the Litho elements.
 */
final class RendererVideoIds {

    static final Pattern THUMBNAIL_VIDEO_ID_PATTERN =
            Pattern.compile("/vi(?:_webp)?/([A-Za-z0-9_-]{11})/");

    /**
     * Levels of sub messages searched, enough for a thumbnail url of a thumbnail of the renderer.
     */
    private static final int MAX_DEPTH = 4;

    /**
     * Class -> instance fields that can hold a message, a list or a text.
     */
    private static final Map<Class<?>, List<Field>> fields = new ConcurrentHashMap<>();

    private RendererVideoIds() {
    }

    /**
     * @return The video id of the thumbnail urls of the renderer, or null if no thumbnail url
     *         has a video id, or the urls have different video ids.
     */
    @Nullable
    static String findThumbnailVideoId(@Nullable Object renderer) {
        if (renderer == null) {
            return null;
        }
        Set<String> videoIds = new HashSet<>();
        addVideoIds(renderer, messageClass(renderer.getClass()), 0, videoIds,
                Collections.newSetFromMap(new IdentityHashMap<>()));
        return videoIds.size() == 1 ? videoIds.iterator().next() : null;
    }

    /**
     * @return The base class of all messages: the superclass of the renderer just below Object.
     */
    static Class<?> messageClass(Class<?> rendererClass) {
        Class<?> messageClass = rendererClass;
        while (messageClass.getSuperclass() != null && messageClass.getSuperclass() != Object.class) {
            messageClass = messageClass.getSuperclass();
        }
        return messageClass;
    }

    private static void addVideoIds(@Nullable Object value, Class<?> messageClass, int depth,
                                    Set<String> videoIds, Set<Object> visited) {
        if (value == null) {
            return;
        }
        if (value instanceof String text) {
            if (text.contains("/vi")) {
                Matcher matcher = THUMBNAIL_VIDEO_ID_PATTERN.matcher(text);
                while (matcher.find()) {
                    videoIds.add(matcher.group(1));
                }
            }
            return;
        }
        if (value instanceof List<?> list) {
            // Repeated fields, such as the thumbnails of different sizes.
            for (Object item : list) {
                addVideoIds(item, messageClass, depth, videoIds, visited);
            }
            return;
        }
        if (depth > MAX_DEPTH || !messageClass.isInstance(value) || !visited.add(value)) {
            return;
        }
        for (Field field : fields(value.getClass())) {
            try {
                addVideoIds(field.get(value), messageClass, depth + 1, videoIds, visited);
            } catch (IllegalAccessException ignored) {
            }
        }
    }

    private static List<Field> fields(Class<?> messageClass) {
        return fields.computeIfAbsent(messageClass, key -> {
            List<Field> messageFields = new ArrayList<>();
            for (Class<?> type = key; type != null && type != Object.class; type = type.getSuperclass()) {
                for (Field field : type.getDeclaredFields()) {
                    if (Modifier.isStatic(field.getModifiers()) || field.getType().isPrimitive()) {
                        continue;
                    }
                    try {
                        field.setAccessible(true);
                        messageFields.add(field);
                    } catch (RuntimeException ignored) {
                    }
                }
            }
            return messageFields;
        });
    }
}
