package app.morphe.extension.youtube.patches.components;

import static org.junit.Assert.*;

import java.util.Arrays;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;

import app.morphe.extension.music.patches.lyrics.LyricsTestEnv;
import app.morphe.extension.youtube.innertube.NextResponseOuterClass.*;
import app.morphe.extension.youtube.settings.PlayerCommentsSettings;

public class CommentsFilterTest {
    private boolean hideAttachments;
    private boolean enabled;
    private boolean contains;
    private String filters;

    @Before public void setup() {
        LyricsTestEnv.bootstrap();
        hideAttachments = PlayerCommentsSettings.hideCommentsGifsAndImages.getValue();
        enabled = PlayerCommentsSettings.hideCommentsCarousel.getValue();
        contains = PlayerCommentsSettings.hideCommentsCarouselFilterType.getValue();
        filters = PlayerCommentsSettings.hideCommentsCarouselFilterStrings.getValue();
        PlayerCommentsSettings.hideCommentsCarousel.setValue(true);
        PlayerCommentsSettings.hideCommentsCarouselFilterType.setValue(true);
        PlayerCommentsSettings.hideCommentsCarouselFilterStrings.setValue("Remove");
    }

    @After public void restore() {
        PlayerCommentsSettings.hideCommentsGifsAndImages.setValue(hideAttachments);
        PlayerCommentsSettings.hideCommentsCarousel.setValue(enabled);
        PlayerCommentsSettings.hideCommentsCarouselFilterType.setValue(contains);
        PlayerCommentsSettings.hideCommentsCarouselFilterStrings.setValue(filters);
    }

    @Test public void previewModeChangesWithoutRebuildingTheFilter() throws Exception {
        var filter = new CommentsFilter();
        var field = app.morphe.extension.shared.patches.components.Filter.class.getDeclaredField("pathCallbacks");
        field.setAccessible(true);
        @SuppressWarnings("unchecked")
        var groups = (java.util.List<app.morphe.extension.shared.patches.components.StringFilterGroup>)
                field.get(filter);
        var preview = PlayerCommentsSettings.hidePreviewComment;
        var mode = PlayerCommentsSettings.hidePreviewCommentType;
        boolean oldPreview = preview.getValue(), oldMode = mode.getValue();
        try {
            preview.setValue(true);
            mode.setValue(false);
            var original = groups.stream().filter(g -> g.check("comments_entry_point_simplebox").isFiltered())
                    .findFirst().orElseThrow();
            mode.setValue(true);
            assertFalse(original.isEnabled());
            var text = groups.stream().filter(g -> g.check("comments_entry_point_teaser").isFiltered())
                    .findFirst().orElseThrow();
            var type = app.morphe.extension.shared.patches.components.Filter.FilterContentType.PATH;
            assertFalse(filter.isFiltered("comments_entry_point_teaser", "", "", new byte[0], text, type, 0));
            assertTrue(filter.isFiltered("comments_entry_point_teaser.e|ContainerType", "", "", new byte[0], text, type, 0));
            preview.setValue(false);
            assertFalse(text.isEnabled());
            assertFalse(original.isEnabled());
        } finally {
            preview.setValue(oldPreview);
            mode.setValue(oldMode);
        }
    }

    @Test public void hidesOnlyPostedAttachmentsWhenEnabled() throws Exception {
        var filter = new CommentsFilter();
        var field = app.morphe.extension.shared.patches.components.Filter.class
                .getDeclaredField("pathCallbacks");
        field.setAccessible(true);
        @SuppressWarnings("unchecked")
        var groups = (java.util.List<app.morphe.extension.shared.patches.components.StringFilterGroup>)
                field.get(filter);
        PlayerCommentsSettings.hideCommentsGifsAndImages.setValue(true);
        String attachment = "comment_image_attachment.e";
        var group = groups.stream().filter(g -> g.check(attachment).isFiltered()).findFirst().orElseThrow();
        var type = app.morphe.extension.shared.patches.components.Filter.FilterContentType.PATH;
        assertTrue(filter.isFiltered("comment_thread.e|comment.e|" + attachment,
                "", "", new byte[0], group, type, 0));
        assertTrue(filter.isFiltered("comment_replies.e|comment.e|" + attachment,
                "", "", new byte[0], group, type, 0));
        assertFalse(filter.isFiltered("comment_composer.e|" + attachment,
                "", "", new byte[0], group, type, 0));
        assertFalse(filter.isFiltered("images_post.e|" + attachment,
                "", "", new byte[0], group, type, 0));
        assertFalse(group.check("comment_thread.e|comment.e|comment_text.e").isFiltered());
        PlayerCommentsSettings.hideCommentsGifsAndImages.setValue(false);
        assertFalse(group.check(attachment).isFiltered());
    }

    private static byte[] carousel(boolean paired) {
        var data = Data.newBuilder()
                .addCarouselTitleDatas(CarouselTitleDatas.newBuilder().setTitle("Remove this"))
                .addCarouselTitleDatas(CarouselTitleDatas.newBuilder().setTitle("Keep"))
                .addCarouselItemDatas(CarouselItemDatas.getDefaultInstance());
        if (paired) data.addCarouselItemDatas(CarouselItemDatas.getDefaultInstance());
        return NewElement.newBuilder()
                .setProperties(Properties.newBuilder().setIdentifierProperties(
                        IdentifierProperties.newBuilder().setIdentifier("video_metadata_carousel.e")))
                .setType(Type.newBuilder().setComponentType(ComponentType.newBuilder().setModel(
                        Model.newBuilder().setVideoMetadataCarouselModel(
                                VideoMetadataCarouselModel.newBuilder().setData(data)))))
                .build().toByteArray();
    }

    @Test public void malformedElementsPassThrough() {
        byte[] unrelated = {0};
        assertSame(unrelated, CommentsFilter.onCommentsLoaded(unrelated));
        byte[] valid = carousel(true);
        byte[] malformed = Arrays.copyOf(valid, valid.length + 1); // Invalid zero tag.
        assertSame(malformed, CommentsFilter.onCommentsLoaded(malformed));
    }

    @Test public void mismatchedItemsPassThrough() {
        byte[] input = carousel(false);
        assertSame(input, CommentsFilter.onCommentsLoaded(input));
    }

    @Test public void removesMatchingTitleAndPairedItem() throws Exception {
        var output = NewElement.parseFrom(CommentsFilter.onCommentsLoaded(carousel(true)))
                .getType().getComponentType().getModel().getVideoMetadataCarouselModel().getData();
        assertEquals(1, output.getCarouselTitleDatasCount());
        assertEquals("Keep", output.getCarouselTitleDatas(0).getTitle());
        assertEquals(1, output.getCarouselItemDatasCount());
    }
}
