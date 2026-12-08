package app.morphe.extension.youtube.patches.components;

import app.morphe.extension.youtube.settings.ShortsExperimentalFlagsSettings;
import java.net.URLDecoder;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.LinkedHashMap;
import java.util.Map;
import app.morphe.extension.youtube.patches.utils.ProtoNode;

import app.morphe.extension.shared.patches.components.ByteArrayFilterGroup;
import app.morphe.extension.shared.patches.components.ByteArrayFilterGroupList;
import app.morphe.extension.shared.patches.components.Filter;
import app.morphe.extension.shared.patches.components.StringFilterGroup;
import app.morphe.extension.shared.utils.Logger;
import app.morphe.extension.youtube.patches.utils.ReturnYouTubeChannelNamePatch;

@SuppressWarnings({"unused", "CharsetObjectCanBeUsed"})
public final class ReturnYouTubeChannelNameFilterPatch extends Filter {
    private static final Pattern CHANNEL_ID = Pattern.compile("(?<![A-Za-z0-9_-])UC[A-Za-z0-9_-]{22}(?![A-Za-z0-9_-])");
    private static final Pattern HANDLE_URL = Pattern.compile("/@([^\\s/?#\"<>]+)");

    @Override public boolean useDirectBufferInLegacyBridge() { return true; }
    @Override public boolean useModernFilterDataInLegacyBridge() { return true; }

    private static final ByteArrayFilterGroup SHORTS_ELEMENTS = new ByteArrayFilterGroup(null,
            "reel_channel_bar", "shorts_video_cell");
    private static final ByteArrayFilterGroup HANDLE_LINKS = new ByteArrayFilterGroup(null, "/@");

    @app.reseam.runtime.Export
    public static byte[] onElementLoaded(byte[] buffer) {
        if (ShortsExperimentalFlagsSettings.replaceChannelHandle.getValue()
                && SHORTS_ELEMENTS.check(buffer).isFiltered() && HANDLE_LINKS.check(buffer).isFiltered()) {
            // Observe identity before Litho creates the text, rather than after the row is rendered.
            setLastShortsChannelId(buffer);
        }
        return buffer;
    }

    private final ByteArrayFilterGroupList shortsChannelBarAvatarFilterGroup = new ByteArrayFilterGroupList();

    public ReturnYouTubeChannelNameFilterPatch() {
        addPathCallbacks(
                new StringFilterGroup(ShortsExperimentalFlagsSettings.replaceChannelHandle, "|reel_channel_bar_inner.")
        );
        shortsChannelBarAvatarFilterGroup.addAll(
                new ByteArrayFilterGroup(ShortsExperimentalFlagsSettings.replaceChannelHandle, "/@")
        );
    }

    @Override
    public boolean isFiltered(String path, String identifier, String allValue, byte[] buffer,
                              StringFilterGroup matchedGroup, FilterContentType contentType, int contentIndex) {
        if (shortsChannelBarAvatarFilterGroup.check(buffer).isFiltered()) {
            setLastShortsChannelId(buffer);
        }

        return false;
    }

    private static void setLastShortsChannelId(byte[] buffer) {
        try {
            // Protobuf length/tag bytes can be printable punctuation. Read endpoint fields,
            // rather than letting those bytes become part of a handle. A component may also
            // contain several prefetched channels, each with its own endpoint.
            List<ProtoNode> nodes = ProtoNode.parse(buffer);
            if (nodes != null && !nodes.isEmpty()) {
                Map<String, String> identities = new LinkedHashMap<>();
                collectEndpointIdentities(nodes, identities);
                identities.forEach((handle, channelId) -> {
                    if (!channelId.isEmpty()) ReturnYouTubeChannelNamePatch.setLastShortsChannelId(handle, channelId);
                });
                return;
            }
            // Legacy FlatBuffer payloads do not have protobuf fields.
            // Keep protobuf separators: concatenating printable runs can pair unrelated fields.
            String text = new String(buffer, StandardCharsets.UTF_8).replace('\uFFFD', ' ').replaceAll("[\\p{Cntrl}]", " ");
            Matcher ids = CHANNEL_ID.matcher(text);
            String channelId = null;
            while (ids.find()) {
                String candidate = ids.group();
                if (channelId != null && !channelId.equals(candidate)) return;
                channelId = candidate;
            }
            Matcher handles = HANDLE_URL.matcher(text);
            String handle = null;
            while (handles.find()) {
                // '+' is a literal path character, not a form-encoded space.
                String candidate = "@" + URLDecoder.decode(handles.group(1).replace("+", "%2B"), "UTF-8");
                if (handle != null && !handle.equals(candidate)) return;
                handle = candidate;
            }
            if (channelId != null && handle != null) {
                ReturnYouTubeChannelNamePatch.setLastShortsChannelId(handle, channelId);
            }
        } catch (Exception ex) {
            Logger.printException(() -> "setLastShortsChannelId failed", ex);
        }
    }

    private static void collectEndpointIdentities(List<ProtoNode> nodes, Map<String, String> identities)
            throws java.io.UnsupportedEncodingException {
        for (ProtoNode node : nodes) {
            if (node.children == null) continue;
            if (node.getFieldNumber() == 48687626) {
                ProtoNode id = ProtoNode.field(node.children, 2);
                ProtoNode url = ProtoNode.field(node.children, 4);
                if (id != null && id.isText() && CHANNEL_ID.matcher(id.getText()).matches()
                        && url != null && url.isText() && url.getText().startsWith("/@")) {
                    String handle = URLDecoder.decode(url.getText().substring(1).replace("+", "%2B"), "UTF-8");
                    String previous = identities.putIfAbsent(handle, id.getText());
                    if (previous != null && !previous.equals(id.getText())) identities.put(handle, "");
                }
            } else {
                collectEndpointIdentities(node.children, identities);
            }
        }
    }
}
