package app.morphe.extension.youtube.patches.originaltitles;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;

import org.junit.Test;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * The fields of the renderer of a video of a playlist that can be edited are obfuscated, so the video id
 * is found in the thumbnail urls of its sub messages, which are found by their message class.
 */
public class RendererVideoIdsTest {

    private static final String VIDEO_ID = "aaaaaaaaa-_";
    private static final String OTHER_VIDEO_ID = "bbbbbbbbbbb";

    /** Base class of the messages, as the base class of the obfuscated protos. */
    abstract static class Message {
        int memoizedSize;
        Object unknownFields = new HashMap<String, String>();
    }

    abstract static class GeneratedMessage extends Message {
    }

    static final class Thumbnail extends GeneratedMessage {
        static final Thumbnail DEFAULT = new Thumbnail(null);
        final String url;
        int width;

        Thumbnail(String url) {
            this.url = url;
        }
    }

    static final class ThumbnailDetails extends GeneratedMessage {
        final List<Thumbnail> thumbnails = new ArrayList<>();
    }

    static final class Text extends GeneratedMessage {
        final String text;

        Text(String text) {
            this.text = text;
        }
    }

    static final class Endpoint extends GeneratedMessage {
        Endpoint next;
        String url;
    }

    /** As the renderer of a video of Watch later, with a text field that is not a thumbnail url. */
    static final class PlaylistVideoRenderer extends GeneratedMessage {
        ThumbnailDetails thumbnail;
        Text title = new Text("A title");
        String text = "0123456789ABCDEF";
        Endpoint endpoint;
        Object notAMessage;
    }

    private static ThumbnailDetails thumbnails(String... videoIds) {
        ThumbnailDetails details = new ThumbnailDetails();
        for (String videoId : videoIds) {
            details.thumbnails.add(new Thumbnail("https://i.ytimg.com/vi/" + videoId + "/hqdefault.jpg?sqp=x"));
            details.thumbnails.add(new Thumbnail("https://i.ytimg.com/vi_webp/" + videoId + "/sddefault.webp"));
        }
        return details;
    }

    @Test
    public void findsTheVideoOfTheThumbnails() {
        PlaylistVideoRenderer renderer = new PlaylistVideoRenderer();
        renderer.thumbnail = thumbnails(VIDEO_ID);
        assertEquals(VIDEO_ID, RendererVideoIds.findThumbnailVideoId(renderer));
    }

    @Test
    public void messageClassIsTheBaseOfAllMessages() {
        assertEquals(Message.class, RendererVideoIds.messageClass(PlaylistVideoRenderer.class));
    }

    @Test
    public void noVideoWithoutThumbnails() {
        assertNull(RendererVideoIds.findThumbnailVideoId(new PlaylistVideoRenderer()));
        assertNull(RendererVideoIds.findThumbnailVideoId(null));
    }

    @Test
    public void noVideoWhenTheThumbnailsAreOfDifferentVideos() {
        PlaylistVideoRenderer renderer = new PlaylistVideoRenderer();
        renderer.thumbnail = thumbnails(VIDEO_ID, OTHER_VIDEO_ID);
        assertNull(RendererVideoIds.findThumbnailVideoId(renderer));
    }

    @Test
    public void objectsThatAreNotMessagesAreNotSearched() {
        PlaylistVideoRenderer renderer = new PlaylistVideoRenderer();
        renderer.thumbnail = thumbnails(VIDEO_ID);
        Map<String, String> map = new HashMap<>();
        map.put("url", "https://i.ytimg.com/vi/" + OTHER_VIDEO_ID + "/hqdefault.jpg");
        renderer.notAMessage = map;
        assertEquals(VIDEO_ID, RendererVideoIds.findThumbnailVideoId(renderer));
    }

    @Test
    public void deepMessagesAreNotSearched() {
        PlaylistVideoRenderer renderer = new PlaylistVideoRenderer();
        renderer.thumbnail = thumbnails(VIDEO_ID);
        // Messages far below the renderer, such as the thumbnails of other videos of a command.
        Endpoint endpoint = new Endpoint();
        renderer.endpoint = endpoint;
        for (int depth = 0; depth < 5; depth++) {
            endpoint.next = new Endpoint();
            endpoint = endpoint.next;
        }
        endpoint.url = "https://i.ytimg.com/vi/" + OTHER_VIDEO_ID + "/hqdefault.jpg";
        assertEquals(VIDEO_ID, RendererVideoIds.findThumbnailVideoId(renderer));
    }

    @Test
    public void messagesThatReferenceEachOtherAreSearchedOnce() {
        PlaylistVideoRenderer renderer = new PlaylistVideoRenderer();
        renderer.thumbnail = thumbnails(VIDEO_ID);
        Endpoint first = new Endpoint();
        Endpoint second = new Endpoint();
        first.next = second;
        second.next = first;
        renderer.endpoint = first;
        assertEquals(VIDEO_ID, RendererVideoIds.findThumbnailVideoId(renderer));
    }
}
