package app.morphe.extension.youtube.patches.utils;

import static org.junit.Assert.*;

import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.io.ByteArrayOutputStream;
import com.google.protobuf.CodedOutputStream;
import org.junit.Before;
import org.junit.Test;
import android.text.Spanned;
import android.text.SpannableString;
import android.text.style.StyleSpan;
import android.graphics.Typeface;
import android.graphics.Canvas;
import android.graphics.ColorFilter;
import android.graphics.PixelFormat;
import android.graphics.drawable.Drawable;
import android.view.View;
import android.widget.TextView;
import android.os.Looper;
import com.facebook.litho.TextContent;
import java.util.List;
import java.util.Set;
import java.time.Duration;
import java.util.concurrent.atomic.AtomicBoolean;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.Shadows;
import org.robolectric.annotation.Config;
import app.reseam.runtime.Reseam;
import app.morphe.extension.shared.utils.Utils;
import app.morphe.extension.shared.patches.LithoRelayoutPatch;
import app.morphe.extension.youtube.settings.ShortsExperimentalFlagsSettings;
import app.morphe.extension.youtube.patches.components.ReturnYouTubeChannelNameFilterPatch;

@RunWith(RobolectricTestRunner.class)
@Config(manifest = Config.NONE, sdk = 28)
public class ShortsChannelNameTest {
    private static final String ALICE = "UCaaaaaaaaaaaaaaaaaaaaaa";
    private static final String BOB = "UCbbbbbbbbbbbbbbbbbbbbbb";
    private static final String CONTEXT = "shorts|reel_channel_bar_inner.eml|";

    @Before public void reset() throws Exception {
        var app = RuntimeEnvironment.getApplication();
        // Package the generated schema as an Android asset for the real AssetManager.
        var assets = java.nio.file.Files.createTempFile("shorts-test-assets", ".apk");
        try (var zip = new java.util.zip.ZipOutputStream(java.nio.file.Files.newOutputStream(assets));
             var schema = getClass().getClassLoader().getResourceAsStream("reseam/rvx-patches/settings.json")) {
            assertNotNull("Generated settings schema must be on the test classpath", schema);
            zip.putNextEntry(new java.util.zip.ZipEntry("assets/reseam/rvx-patches/settings.json"));
            schema.transferTo(zip);
            zip.closeEntry();
        }
        android.content.res.AssetManager.class.getMethod("addAssetPath", String.class)
                .invoke(app.getAssets(), assets.toString());
        Reseam.init(app);
        var context = Utils.class.getDeclaredField("context");
        context.setAccessible(true);
        context.set(null, RuntimeEnvironment.getApplication());
        Shadows.shadowOf(Looper.getMainLooper()).idle();
        for (String name : new String[]{"relayoutTextDrawables", "lithoViews"}) {
            var field = LithoRelayoutPatch.class.getDeclaredField(name);
            field.setAccessible(true);
            ((Set<?>) field.get(null)).clear();
        }
        var scheduled = LithoRelayoutPatch.class.getDeclaredField("relayoutScheduled");
        scheduled.setAccessible(true);
        ((AtomicBoolean) scheduled.get(null)).set(false);
        var textViews = ReturnYouTubeChannelNamePatch.class.getDeclaredField("textViews");
        textViews.setAccessible(true);
        ((Map<?, ?>) textViews.get(null)).clear();
        var textRefresh = ReturnYouTubeChannelNamePatch.class.getDeclaredField("textViewRefreshScheduled");
        textRefresh.setAccessible(true);
        ((AtomicBoolean) textRefresh.get(null)).set(false);
        ShortsExperimentalFlagsSettings.replaceChannelHandle.setValue(true);
        for (String name : new String[]{"channelIdMap", "channelHandleIdMap"}) {
            var field = ReturnYouTubeChannelNamePatch.class.getDeclaredField(name);
            field.setAccessible(true);
            ((Map<?, ?>) field.get(null)).clear();
        }
    }

    private static String render(String handle) {
        return ReturnYouTubeChannelNamePatch.onCharSequenceLoaded(CONTEXT, handle).toString();
    }

    private static void metadata(String id, String name) {
        ReturnYouTubeChannelNamePatch.newShortsVideoStarted(id, name, "video", "title", 10, false);
    }

    private static void buffer(String text) {
        new ReturnYouTubeChannelNameFilterPatch().isFiltered(CONTEXT, "", "",
                text.getBytes(StandardCharsets.UTF_8), null, null, 0);
    }

    private static byte[] endpoint(String id, String handle) throws Exception {
        var bytes = new ByteArrayOutputStream();
        var output = CodedOutputStream.newInstance(bytes);
        output.writeString(2, id);
        output.writeString(4, "/@" + handle);
        // Printable wire tag 42 ('*') must not become part of the preceding URL.
        output.writeString(5, "tracking data");
        output.flush();
        return ProtoNode.encodeMessage(48687626, bytes.toByteArray());
    }

    private static byte[] element(byte[]... endpoints) throws Exception {
        var bytes = new ByteArrayOutputStream();
        bytes.write(ProtoNode.encodeString(1, "shorts_video_cell.eml"));
        for (byte[] endpoint : endpoints) bytes.write(ProtoNode.encodeMessage(3, endpoint));
        return bytes.toByteArray();
    }

    @Test public void protobufEndpointsRemainSeparateAcrossSuccessiveShorts() throws Exception {
        byte[] first = element(endpoint(ALICE, "alice"));
        assertSame(first, ReturnYouTubeChannelNameFilterPatch.onElementLoaded(first));
        metadata(ALICE, "Alice");
        assertEquals("Alice", render("@alice"));
        ReturnYouTubeChannelNameFilterPatch.onElementLoaded(element(endpoint(BOB, "bob")));
        metadata(BOB, "Bob");
        assertEquals("Bob", render("@bob"));
        assertEquals("Alice", render("@alice"));
    }

    @Test public void prefetchedEndpointsDoNotMakeTheWholeElementAmbiguous() throws Exception {
        ReturnYouTubeChannelNameFilterPatch.onElementLoaded(element(endpoint(ALICE, "alice"), endpoint(BOB, "bob")));
        metadata(ALICE, "Alice");
        metadata(BOB, "Bob");
        assertEquals("Alice", render("@alice"));
        assertEquals("Bob", render("@bob"));
    }

    @Test public void conflictingEndpointsForOneHandleAreNotGuessed() throws Exception {
        ReturnYouTubeChannelNameFilterPatch.onElementLoaded(element(endpoint(ALICE, "shared"), endpoint(BOB, "shared")));
        metadata(ALICE, "Alice");
        metadata(BOB, "Bob");
        assertEquals("@shared", render("@shared"));
    }

    @Test public void preloadedHandleNeverInheritsThePlayingChannelsName() {
        metadata(ALICE, "Alice");
        ReturnYouTubeChannelNamePatch.setLastShortsChannelId("@alice", ALICE);
        assertEquals("Alice", render("@alice"));
        assertEquals("@bob", render("@bob"));
        metadata(BOB, "Bob");
        ReturnYouTubeChannelNamePatch.setLastShortsChannelId("@bob", BOB);
        assertEquals("Bob", render("@bob"));
        assertEquals("Alice", render("@alice"));
    }

    @Test public void identityMayArriveBeforePlaybackMetadata() {
        buffer("\0" + BOB + "\0https://www.youtube.com/@bob\0");
        assertEquals("@bob", render("@bob"));
        metadata(BOB, "Bob");
        assertEquals("Bob", render("@bob"));
    }

    @Test public void revisitingCachedChannelsAndRenamesUseTheirOwnMetadata() {
        ReturnYouTubeChannelNamePatch.setLastShortsChannelId("@alice", ALICE);
        metadata(ALICE, "Alice");
        metadata(BOB, "Bob");
        metadata(ALICE, "Alice renamed");
        assertEquals("Alice renamed", render("@alice"));
    }

    @Test public void encodedHandlesAndCertificationSuffixUseTheSameIdentity() {
        metadata(BOB, "Bob");
        buffer("\0" + BOB + "\0https://youtube.com/@b%C3%B6b\0");
        assertEquals("Bob\u00a0", render("@böb\u00a0"));
        assertEquals("Bob", render("@böb"));
    }

    @Test public void ambiguousBuffersCannotPoisonTheCache() {
        metadata(ALICE, "Alice");
        metadata(BOB, "Bob");
        buffer("\0" + ALICE + "\0" + BOB + "\0/@bob\0");
        assertEquals("@bob", render("@bob"));
        buffer("\0" + BOB + "\0/@alice\0/@bob\0");
        assertEquals("@alice", render("@alice"));
        assertEquals("@bob", render("@bob"));
    }

    @Test public void unrelatedTextIsPreserved() {
        metadata(BOB, "Bob");
        ReturnYouTubeChannelNamePatch.setLastShortsChannelId("@bob", BOB);
        assertEquals("@bob", ReturnYouTubeChannelNamePatch.onCharSequenceLoaded("comment", "@bob"));
        assertEquals("Title", render("Title"));
    }
    private static CharSequence bind(CharSequence cached) {
        return ReturnYouTubeChannelNamePatch.onCharSequenceLoaded(CONTEXT, cached);
    }

    private static LithoRelayoutPatch.RelayoutSpan marker(CharSequence text) {
        Spanned spanned = (Spanned) text;
        var spans = spanned.getSpans(0, text.length(), LithoRelayoutPatch.RelayoutSpan.class);
        assertEquals(1, spans.length);
        return spans[0];
    }

    private static final class TextDrawable extends Drawable implements TextContent {
        CharSequence text;
        TextDrawable(CharSequence text) { this.text = text; }
        @Override public List<CharSequence> getTextItems() { return List.of(text); }
        @Override public void draw(Canvas canvas) { }
        @Override public void setAlpha(int alpha) { }
        @Override public void setColorFilter(ColorFilter filter) { }
        @Override public int getOpacity() { return PixelFormat.TRANSPARENT; }
    }

    private static final class Host extends View implements LithoRelayoutPatch.LithoViewInterface {
        int layouts;
        Host() { super(RuntimeEnvironment.getApplication()); }
        @Override public void patch_forceRelayout() { layouts++; }
        @Override public void patch_forceRemount() { fail("Replacing a label must not remount the feed"); }
    }

    private static void mount(TextDrawable drawable, Host host) {
        drawable.setCallback(host);
        LithoRelayoutPatch.onLithoTextMounted(drawable, drawable.text);
    }

    private static void relayout() {
        Shadows.shadowOf(Looper.getMainLooper()).idleFor(Duration.ofMillis(150));
    }

    @Test public void metadataAfterMountRequestsRelayoutAndReusedCachedTextResolves() {
        ReturnYouTubeChannelNamePatch.setLastShortsChannelId("@bob", BOB);
        CharSequence cached = bind("@bob");
        assertEquals("@bob", cached.toString());
        assertFalse(marker(cached).isOutdated());
        var drawable = new TextDrawable(cached);
        var host = new Host();
        mount(drawable, host);
        relayout();
        assertEquals(0, host.layouts);

        metadata(BOB, "Bob");
        assertTrue(marker(cached).isOutdated());
        relayout();
        assertEquals(1, host.layouts);
        // Native relayout can reuse exactly the previously converted CharSequence.
        drawable.text = bind(cached);
        assertEquals("Bob", drawable.text.toString());
        assertFalse(marker(drawable.text).isOutdated());
        relayout();
        assertEquals(1, host.layouts);
    }

    @Test public void identityArrivingLastAlsoRefreshesMountedHandle() {
        metadata(BOB, "Bob");
        var drawable = new TextDrawable(bind("@bob"));
        var host = new Host();
        mount(drawable, host);
        relayout();
        assertEquals(0, host.layouts);
        ReturnYouTubeChannelNamePatch.setLastShortsChannelId("@bob", BOB);
        relayout();
        assertEquals(1, host.layouts);
        assertEquals("Bob", bind(drawable.text).toString());
    }

    @Test public void metadataBeforeMountStillRefreshesThePrefetchedLabel() {
        ReturnYouTubeChannelNamePatch.setLastShortsChannelId("@bob", BOB);
        CharSequence cached = bind("@bob");
        metadata(BOB, "Bob");
        relayout(); // Request ran before the prefetched component was mounted.
        var drawable = new TextDrawable(cached);
        var host = new Host();
        mount(drawable, host);
        relayout();
        assertEquals(1, host.layouts);
    }

    @Test public void recycledDrawableDoesNotRefreshItsNewUnrelatedHostText() {
        ReturnYouTubeChannelNamePatch.setLastShortsChannelId("@bob", BOB);
        var drawable = new TextDrawable(bind("@bob"));
        var host = new Host();
        mount(drawable, host);
        drawable.text = "Unrelated text";
        metadata(BOB, "Bob");
        relayout();
        assertEquals(0, host.layouts);
    }

    @Test public void successiveMountedShortsOnlyRefreshWhenTheirOwnNameArrives() {
        ReturnYouTubeChannelNamePatch.setLastShortsChannelId("@alice", ALICE);
        ReturnYouTubeChannelNamePatch.setLastShortsChannelId("@bob", BOB);
        var alice = new TextDrawable(bind("@alice"));
        var bob = new TextDrawable(bind("@bob"));
        var aliceHost = new Host();
        var bobHost = new Host();
        mount(alice, aliceHost);
        mount(bob, bobHost);
        metadata(ALICE, "Alice");
        relayout();
        assertEquals(1, aliceHost.layouts);
        assertEquals(0, bobHost.layouts);
        alice.text = bind(alice.text);
        metadata(BOB, "Bob");
        relayout();
        assertEquals(1, aliceHost.layouts);
        assertEquals(1, bobHost.layouts);
        bob.text = bind(bob.text);
        assertEquals("Alice", alice.text.toString());
        assertEquals("Bob", bob.text.toString());
    }

    @Test public void cachedReplacementKeepsIdentityForRenameAndStylingWithoutDuplicateMarkers() {
        ReturnYouTubeChannelNamePatch.setLastShortsChannelId("@bob", BOB);
        var original = new SpannableString("@bob\u00a0");
        var bold = new StyleSpan(Typeface.BOLD);
        original.setSpan(bold, 0, original.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        CharSequence cached = bind(original);
        metadata(BOB, "Bob");
        CharSequence resolved = bind(cached);
        assertEquals("Bob\u00a0", resolved.toString());
        assertEquals(1, ((Spanned) resolved).getSpans(0, resolved.length(), StyleSpan.class).length);
        assertSame(resolved, bind(resolved));
        assertFalse(marker(resolved).isOutdated());
        metadata(BOB, "Renamed");
        assertTrue(marker(resolved).isOutdated());
        CharSequence renamed = bind(resolved);
        assertEquals("Renamed\u00a0", renamed.toString());
        assertFalse(marker(renamed).isOutdated());
    }

    @Test public void disabledReplacementDoesNotAttachTrackingOrReplaceText() {
        ShortsExperimentalFlagsSettings.replaceChannelHandle.setValue(false);
        CharSequence original = "@bob";
        assertSame(original, bind(original));
    }

    /** Mirrors the override inserted into the optional native AppCompatTextView subclass. */
    private static final class NativeTextView extends TextView {
        NativeTextView() { super(RuntimeEnvironment.getApplication()); }
        @Override public void setText(CharSequence text, BufferType type) {
            super.setText(ReturnYouTubeChannelNamePatch.onTextViewTextLoaded(this, text), type);
        }
    }

    @Test public void nativeTextViewUpdatesAfterMetadataWithoutRebinding() {
        ReturnYouTubeChannelNamePatch.setLastShortsChannelId("@bob", BOB);
        var view = new NativeTextView();
        view.setText(bind("@bob"));
        assertEquals("@bob", view.getText().toString());
        metadata(BOB, "Bob");
        relayout();
        assertEquals("Bob", view.getText().toString());
        assertFalse(marker(view.getText()).isOutdated());
    }

    @Test public void nativeTextViewAssignmentResolvesStalePrefetchAfterRefreshRan() {
        ReturnYouTubeChannelNamePatch.setLastShortsChannelId("@bob", BOB);
        CharSequence cached = bind("@bob");
        metadata(BOB, "Bob");
        relayout();
        var view = new NativeTextView();
        view.setText(cached);
        assertEquals("Bob", view.getText().toString());
        // Native layout listeners may assign that same cached text again.
        view.setText(cached);
        assertEquals("Bob", view.getText().toString());
    }

    @Test public void nativeTextViewRecyclingAndSuccessiveChannelsStayIndependent() {
        ReturnYouTubeChannelNamePatch.setLastShortsChannelId("@alice", ALICE);
        ReturnYouTubeChannelNamePatch.setLastShortsChannelId("@bob", BOB);
        var view = new NativeTextView();
        view.setText(bind("@alice"));
        view.setText(bind("@bob"));
        metadata(ALICE, "Alice");
        relayout();
        assertEquals("@bob", view.getText().toString());
        metadata(BOB, "Bob");
        relayout();
        assertEquals("Bob", view.getText().toString());
        view.setText("Unrelated text");
        metadata(BOB, "Renamed");
        relayout();
        assertEquals("Unrelated text", view.getText().toString());
    }

    @Test public void nativeTextViewAlsoRefreshesWhenIdentityArrivesLast() {
        metadata(BOB, "Bob");
        var view = new NativeTextView();
        view.setText(bind("@bob"));
        relayout();
        assertEquals("@bob", view.getText().toString());
        ReturnYouTubeChannelNamePatch.setLastShortsChannelId("@bob", BOB);
        relayout();
        assertEquals("Bob", view.getText().toString());
    }

    @Test public void playerResponseRefreshesVisibleShortWithoutAnotherDurationCallback() {
        // The duration dispatcher still has the previous Short's metadata.
        metadata(ALICE, "Alice");
        ReturnYouTubeChannelNamePatch.setLastShortsChannelId("@bob", BOB);
        var view = new NativeTextView();
        view.setText(bind("@bob"));
        var drawable = new TextDrawable(bind("@bob"));
        var host = new Host();
        mount(drawable, host);
        relayout();
        assertEquals("@bob", view.getText().toString());
        assertEquals(0, host.layouts);

        // The actual player response arrives later. No newShortsVideoStarted call follows.
        ReturnYouTubeChannelNamePatch.onChannelMetadataLoaded(BOB, "Bob");
        relayout();
        assertEquals("Bob", view.getText().toString());
        assertEquals(1, host.layouts);
        assertEquals("Bob", bind(drawable.text).toString());
        assertEquals("Alice", ReturnYouTubeChannelNamePatch.getCachedChannelName(ALICE));
    }

    @Test public void playerResponseBeforeIdentityIsAvailableOnTheFirstBinding() throws Exception {
        ReturnYouTubeChannelNamePatch.onChannelMetadataLoaded(BOB, "Bob");
        relayout();
        ReturnYouTubeChannelNameFilterPatch.onElementLoaded(element(endpoint(BOB, "bob")));
        var view = new NativeTextView();
        view.setText(bind("@bob"));
        assertEquals("Bob", view.getText().toString());
    }

    @Test public void incompletePlayerResponseDoesNotEraseOrMixChannelNames() {
        ReturnYouTubeChannelNamePatch.onChannelMetadataLoaded(ALICE, "Alice");
        ReturnYouTubeChannelNamePatch.onChannelMetadataLoaded(BOB, "Bob");
        ReturnYouTubeChannelNamePatch.onChannelMetadataLoaded(null, "Unknown");
        ReturnYouTubeChannelNamePatch.onChannelMetadataLoaded(BOB, null);
        ReturnYouTubeChannelNamePatch.onChannelMetadataLoaded(BOB, "");
        ReturnYouTubeChannelNamePatch.onChannelMetadataLoaded("", "Unknown");
        assertEquals("Alice", ReturnYouTubeChannelNamePatch.getCachedChannelName(ALICE));
        assertEquals("Bob", ReturnYouTubeChannelNamePatch.getCachedChannelName(BOB));
        assertEquals("", ReturnYouTubeChannelNamePatch.getCachedChannelName(""));
    }

    private static app.morphe.extension.shared.innertube.PlayerResponseOuterClass.PlayerResponse streamResponse(
            String videoId, String channelId, String name) throws Exception {
        var response = app.morphe.extension.shared.innertube.PlayerResponseOuterClass.PlayerResponse.newBuilder()
                .setVideoDetails(app.morphe.extension.shared.innertube.PlayerResponseOuterClass.VideoDetails.newBuilder()
                        .setVideoId(videoId).setChannelId(channelId).setOwnerChannelName(name))
                .build();
        return app.morphe.extension.shared.innertube.PlayerResponseOuterClass.PlayerResponse.parseFrom(response.toByteArray());
    }

    @Test public void prefetchedStreamResponseSuppliesAuthorBeforeFirstBinding() throws Exception {
        ReturnYouTubeChannelNameFilterPatch.onElementLoaded(element(endpoint(BOB, "bob")));
        // No LocalDirector or duration callback occurs for the prefetched Short.
        ReturnYouTubeChannelNamePatch.onStreamingMetadataLoaded("next-short", streamResponse("next-short", BOB, "Bob"));
        assertEquals("Bob", render("@bob"));
    }

    @Test public void streamResponseRefreshesAnAlreadyVisibleAuthor() throws Exception {
        ReturnYouTubeChannelNamePatch.setLastShortsChannelId("@bob", BOB);
        var view = new NativeTextView();
        view.setText(bind("@bob"));
        ReturnYouTubeChannelNamePatch.onStreamingMetadataLoaded("short", streamResponse("short", BOB, "Bob"));
        relayout();
        assertEquals("Bob", view.getText().toString());
    }

    @Test public void unrelatedOrDisabledStreamMetadataDoesNotPopulateAuthorCache() throws Exception {
        ReturnYouTubeChannelNamePatch.onStreamingMetadataLoaded("requested", streamResponse("other", BOB, "Bob"));
        assertEquals("", ReturnYouTubeChannelNamePatch.getCachedChannelName(BOB));
        ShortsExperimentalFlagsSettings.replaceChannelHandle.setValue(false);
        ReturnYouTubeChannelNamePatch.onStreamingMetadataLoaded("short", streamResponse("short", BOB, "Bob"));
        assertEquals("", ReturnYouTubeChannelNamePatch.getCachedChannelName(BOB));
    }
}
