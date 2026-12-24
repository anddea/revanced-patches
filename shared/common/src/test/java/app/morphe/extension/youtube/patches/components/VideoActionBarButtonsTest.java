/*
 * Copyright (C) 2026 lavinhoque33
 * Licensed under the GNU General Public License v3.0.
 */
package app.morphe.extension.youtube.patches.components;

import static org.junit.Assert.*;
import static app.morphe.extension.youtube.patches.components.VideoActionBarButtons.ActionButton.*;

import java.io.ByteArrayOutputStream;
import java.util.Arrays;
import java.util.Base64;
import java.util.Collections;
import java.util.EnumSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.junit.Test;
import com.google.protobuf.ByteString;
import com.google.protobuf.CodedInputStream;
import com.google.protobuf.CodedOutputStream;
import com.google.protobuf.WireFormat;
import app.morphe.extension.youtube.innertube.FeedCardLayoutOuterClass.*;
import app.morphe.extension.youtube.patches.components.VideoActionBarButtons.ActionButton;

public class VideoActionBarButtonsTest {
    @Test
    public void hidesNonPlainAskButtonByItsPanelCommand() throws Exception {
        VideoActionBarItemContent ask = VideoActionBarItemContent.newBuilder()
                .setAccountLinkButton(ByteString.copyFromUtf8("PAyouchat")).build();
        assertTrue(VideoActionBarButtons.isHidden(ask, EnumSet.of(ASK)));
        assertFalse(VideoActionBarButtons.isHidden(ask, EnumSet.of(SHARE)));
    }

    private static VideoActionBarItemContent icon(String name) {
        return VideoActionBarItemContent.newBuilder().setButton(ButtonViewModel.newBuilder().setIconName(name)).build();
    }

    private static VideoActionBarItem item(VideoActionBarItemContent content) {
        return VideoActionBarItem.newBuilder().setContent(content).build();
    }

    private static Map<ActionButton, VideoActionBarItemContent> contentTypes() {
        Map<ActionButton, VideoActionBarItemContent> types = new LinkedHashMap<>();
        types.put(LIKE_DISLIKE, VideoActionBarItemContent.newBuilder().setLikeDislikeButtons(
                VideoActionBarLikeDislike.getDefaultInstance()).build());
        types.put(LIKE, VideoActionBarItemContent.newBuilder().setLikeButton(
                LikeButtonViewModel.getDefaultInstance()).build());
        types.put(DISLIKE, VideoActionBarItemContent.newBuilder().setDislikeButton(
                DislikeButtonViewModel.getDefaultInstance()).build());
        types.put(PLAYLIST, VideoActionBarItemContent.newBuilder().setSaveButton(
                AddToPlaylistButtonViewModel.getDefaultInstance()).build());
        types.put(DOWNLOAD, VideoActionBarItemContent.newBuilder().setDownloadButton(
                VideoActionBarDownloadButton.getDefaultInstance()).build());
        types.put(CLIP, VideoActionBarItemContent.newBuilder().setClipButton(ByteString.EMPTY).build());
        types.put(CONNECT, VideoActionBarItemContent.newBuilder().setAccountLinkButton(ByteString.EMPTY).build());
        types.put(CHANNEL_PROFILE, VideoActionBarItemContent.newBuilder().setSubscribeButton(ByteString.EMPTY).build());
        return types;
    }

    @Test
    public void selectsEachProtoButtonTypeIndependently() {
        for (Map.Entry<ActionButton, VideoActionBarItemContent> type : contentTypes().entrySet()) {
            assertEquals(type.getKey(), VideoActionBarButtons.classify(type.getValue()));
            assertTrue(VideoActionBarButtons.isHidden(type.getValue(), EnumSet.of(type.getKey())));
            assertFalse(VideoActionBarButtons.isHidden(type.getValue(), EnumSet.of(THANKS)));
        }
        // The fork's individual switches target standalone buttons, not the segmented pill.
        assertFalse(VideoActionBarButtons.isHidden(contentTypes().get(LIKE_DISLIKE), EnumSet.of(LIKE, DISLIKE)));
    }

    @Test
    public void recognizesForkAndMorpheIconVariantsButKeepsUnknownIcons() {
        String[] icons = {"yt_fill_spark", "yt_outline_message_bubble_right", "yt_outline_star_shooting",
                "yt_outline_megaphone", "yt_outline_experimental_remix", "yt_outline_flag",
                "yt_outline_account_link", "yt_outline_share", "yt_outline_bag",
                "yt_outline_slash_circle_left", "yt_outline_dollar_sign_heart"};
        ActionButton[] expected = {ASK, COMMENTS, HYPE, PROMOTE, REMIX, REPORT, REWARDS, SHARE, SHOP, STOP_ADS, THANKS};
        for (int index = 0; index < icons.length; index++) {
            assertEquals(expected[index], VideoActionBarButtons.classify(icon(icons[index] + "_black_24")));
        }
        assertEquals(UNKNOWN, VideoActionBarButtons.classify(icon("future_button_icon")));
        assertFalse(VideoActionBarButtons.isHidden(icon("future_button_icon"), EnumSet.of(SHARE)));
    }

    @Test
    public void removesSelectedActionsWithoutReorderingOrCopyingUnchangedList() {
        VideoActionBarItem like = item(contentTypes().get(LIKE));
        VideoActionBarItem share = item(icon("yt_outline_share"));
        VideoActionBarItem other = item(icon("future_icon"));
        List<VideoActionBarItem> actions = Arrays.asList(like, share, other);
        assertSame(actions, VideoActionBarButtons.getShownActions(actions, EnumSet.of(CLIP)));
        assertEquals(Arrays.asList(like, other), VideoActionBarButtons.getShownActions(actions, EnumSet.of(SHARE)));
    }

    private static VideoActionBarItem overflow(VideoActionBarItemContent... menuItems) {
        return item(VideoActionBarItemContent.newBuilder().setOverflow(VideoActionBarOverflow.newBuilder()
                .addAllMenuItems(Arrays.asList(menuItems)).addShownItems(contentTypes().get(LIKE))
                .addShownItems(icon("yt_outline_share"))).build());
    }

    @Test
    public void filtersMinimalMenuAndShownItemsTogether() {
        VideoActionBarItem menu = overflow(icon("yt_outline_share"), contentTypes().get(DOWNLOAD));
        List<VideoActionBarItem> result = VideoActionBarButtons.getShownActions(
                Collections.singletonList(menu), EnumSet.of(SHARE));
        VideoActionBarOverflow filtered = result.get(0).getContent().getOverflow();
        assertEquals(1, filtered.getMenuItemsCount());
        assertTrue(filtered.getMenuItems(0).hasDownloadButton());
        assertEquals(1, filtered.getShownItemsCount());
        assertTrue(filtered.getShownItems(0).hasLikeButton());
    }

    @Test
    public void removesEmptyHeaderOnlyAndExplicitlyHiddenOverflowMenus() {
        VideoActionBarItemContent header = VideoActionBarItemContent.newBuilder()
                .setMenuHeader(ByteString.EMPTY).build();
        assertTrue(VideoActionBarButtons.getShownActions(Collections.singletonList(overflow(header)),
                EnumSet.of(SHARE)).isEmpty());
        assertTrue(VideoActionBarButtons.getShownActions(Collections.singletonList(overflow(icon("yt_outline_share"))),
                EnumSet.of(SHARE)).isEmpty());
        assertTrue(VideoActionBarButtons.getShownActions(Collections.singletonList(overflow(contentTypes().get(DOWNLOAD))),
                EnumSet.of(MORE)).isEmpty());
    }

    private static Element element(boolean legacy, boolean channel, VideoActionBarItem... actions) {
        ElementModel.Builder model = ElementModel.newBuilder();
        if (legacy) {
            model.setVideoActionBarModel(VideoActionBarModel.newBuilder().setVideoActionBarData(
                    VideoActionBarData.newBuilder().addAllActions(Arrays.asList(actions))));
        } else {
            VideoActionBarViewModel.Builder bar = VideoActionBarViewModel.newBuilder()
                    .setLayoutStyle(6).addAllActions(Arrays.asList(actions));
            if (channel) bar.setSubscribeButton(contentTypes().get(CHANNEL_PROFILE));
            model.setLockupModel(LockupModel.newBuilder().setViewModel(
                    LockupViewModelHolder.newBuilder().setVideoActionBarViewModel(bar)));
        }
        return Element.newBuilder().setType(ElementType.newBuilder().setComponentType(ComponentType.newBuilder()
                .setTemplateConfig(TemplateConfig.newBuilder().setUriTemplateConfig(UriTemplateConfig.newBuilder()
                        .setUri(legacy ? "video_action_bar.eml" : "compactify_video_action_bar.eml")))
                .setModel(model))).build();
    }

    @Test
    public void filtersNestedActionsWithoutCreatingDirectActions() throws Exception {
        Element before = element(true, false, item(icon("yt_outline_share")), item(contentTypes().get(DOWNLOAD)));
        ComponentType component = before.getType().getComponentType();
        VideoActionBarData data = component.getModel().getVideoActionBarModel().getVideoActionBarData();
        VideoActionBarModel.Builder bar = VideoActionBarModel.newBuilder().setVideoActionBarDataHolder(
                VideoActionBarDataHolder.newBuilder().setVideoActionBarData(data));
        byte[] bytes = before.toBuilder().setType(before.getType().toBuilder().setComponentType(
                component.toBuilder().setModel(ElementModel.newBuilder().setVideoActionBarModel(bar))))
                .build().toByteArray();

        assertSame(bytes, VideoActionBarButtons.hide(bytes, EnumSet.of(CLIP)));
        Element after = Element.parseFrom(VideoActionBarButtons.hide(bytes, EnumSet.of(SHARE)));
        VideoActionBarModel model = after.getType().getComponentType().getModel().getVideoActionBarModel();
        assertFalse(model.hasVideoActionBarData());
        assertEquals(Collections.singletonList(data.getActions(1)),
                model.getVideoActionBarDataHolder().getVideoActionBarData().getActionsList());
    }

    @Test
    public void removesButtonsFromBothOldAndCompactifyModels() throws Exception {
        for (boolean legacy : new boolean[]{false, true}) {
            Element before = element(legacy, false, item(icon("yt_outline_share")), item(contentTypes().get(DOWNLOAD)));
            Element after = Element.parseFrom(VideoActionBarButtons.hide(before.toByteArray(), EnumSet.of(SHARE)));
            ElementModel model = after.getType().getComponentType().getModel();
            List<VideoActionBarItem> actions = legacy ? model.getVideoActionBarModel().getVideoActionBarData().getActionsList()
                    : model.getLockupModel().getViewModel().getVideoActionBarViewModel().getActionsList();
            assertEquals(1, actions.size());
            assertTrue(actions.get(0).getContent().hasDownloadButton());
            assertEquals(before.getType().getComponentType().getTemplateConfig(),
                    after.getType().getComponentType().getTemplateConfig());
        }
    }

    @Test
    public void retainsLeadingSlotOnlyWhileThereIsAnActionToRender() throws Exception {
        VideoActionBarItem slot = VideoActionBarItem.getDefaultInstance();
        VideoActionBarItem share = item(icon("yt_outline_share"));
        VideoActionBarItem download = item(contentTypes().get(DOWNLOAD));
        Element before = element(false, false, slot, share, download);
        byte[] filtered = VideoActionBarButtons.hide(before.toByteArray(), EnumSet.of(SHARE));
        var after = Element.parseFrom(filtered).getType().getComponentType().getModel().getLockupModel()
                .getViewModel().getVideoActionBarViewModel();
        assertEquals(List.of(slot, download), after.getActionsList());

        filtered = VideoActionBarButtons.hide(filtered, EnumSet.of(DOWNLOAD));
        var empty = Element.parseFrom(filtered).getType().getComponentType().getModel().getLockupModel()
                .getViewModel().getVideoActionBarViewModel();
        assertTrue(empty.getActionsList().isEmpty());
    }

    @Test
    public void removesOverflowWhenTheLastRenderableRowIsHidden() throws Exception {
        VideoActionBarItemContent report = icon("yt_outline_flag");
        VideoActionBarItemContent channel = contentTypes().get(CHANNEL_PROFILE);
        VideoActionBarItemContent listItem = VideoActionBarItemContent.newBuilder()
                .setMenuListItem(VideoActionBarListItem.getDefaultInstance()).build();

        Element empty = element(false, true, overflow(channel, report));
        Element filtered = Element.parseFrom(VideoActionBarButtons.hide(empty.toByteArray(), EnumSet.of(REPORT)));
        VideoActionBarViewModel bar = filtered.getType().getComponentType().getModel()
                .getLockupModel().getViewModel().getVideoActionBarViewModel();
        assertTrue(bar.hasSubscribeButton());
        assertFalse(bar.getActions(0).hasContent());

        var surviving = VideoActionBarButtons.getShownActions(
                List.of(overflow(channel, report, listItem)), EnumSet.of(REPORT));
        assertEquals(List.of(channel, listItem),
                surviving.get(0).getContent().getOverflow().getMenuItemsList());
    }

    @Test
    public void hidesCapturedListRowsIndependentlyAndDropsAnEmptyOverflow() throws Exception {
        // Captured 21.49.128 rows reduced to their leading-image fields or contextual row tag.
        // No display text, command parameters or identifiers from the test account are retained.
        var hype = capturedRow("ioqNzQ4tIisKKRonEiV5dF9vdXRsaW5lX2V4cGVyaW1lbnRhbF9oeXBlX2JsYWNrXzI0");
        var thanks = capturedRow("ioqNzQ46IjgKNho0EjJ5dF9vdXRsaW5lX2V4cGVyaW1lbnRhbF9kb2xs"
                + "YXJfc2lnbl9oZWFydF9ibGFja18yNA==");
        var ask = capturedRow("ioqNzQ4rIikKJxolEiN5dF9maWxsX2V4cGVyaW1lbnRhbF9zcGFya19ibGFja18yNA==");
        var watchAdFree = capturedRow("6sYHAA==");
        var report = icon("yt_outline_experimental_flag_black_24");
        var save = contentTypes().get(PLAYLIST);
        var download = contentTypes().get(DOWNLOAD);
        var more = overflow(watchAdFree, save, download, hype, thanks, report);
        more = more.toBuilder().setContent(more.getContent().toBuilder().setOverflow(
                more.getContent().getOverflow().toBuilder().addShownItems(ask))).build();
        var actions = List.of(item(ask), more);

        for (ActionButton hidden : List.of(HYPE, THANKS)) {
            var shown = VideoActionBarButtons.getShownActions(actions, EnumSet.of(hidden));
            var remaining = shown.get(1).getContent().getOverflow();
            assertEquals(List.of(watchAdFree, save, download, hidden == HYPE ? thanks : hype, report),
                    remaining.getMenuItemsList());
            assertEquals(ask, shown.get(0).getContent());
            assertEquals(ask, remaining.getShownItems(2));
        }

        var reportOnly = VideoActionBarButtons.getShownActions(actions, EnumSet.of(PLAYLIST, DOWNLOAD, HYPE, THANKS));
        assertEquals(List.of(watchAdFree, report),
                reportOnly.get(1).getContent().getOverflow().getMenuItemsList());
        assertEquals(List.of(item(ask)), VideoActionBarButtons.getShownActions(
                actions, EnumSet.of(PLAYLIST, DOWNLOAD, HYPE, THANKS, REPORT)));
    }

    private static VideoActionBarItemContent capturedRow(String base64) throws Exception {
        return VideoActionBarItemContent.parseFrom(Base64.getDecoder().decode(base64));
    }

    @Test
    public void minimalRetainsRenderingSentinelButTwoRowsCanHaveNoButtons() throws Exception {
        VideoActionBarItem like = item(contentTypes().get(LIKE));
        VideoActionBarItem share = item(icon("yt_outline_share"));
        for (boolean channel : new boolean[]{false, true}) {
            Element after = Element.parseFrom(VideoActionBarButtons.hide(element(false, channel, like, share)
                    .toByteArray(), EnumSet.of(LIKE, SHARE)));
            VideoActionBarViewModel bar = after.getType().getComponentType().getModel()
                    .getLockupModel().getViewModel().getVideoActionBarViewModel();
            assertEquals(channel ? 1 : 0, bar.getActionsCount());
            if (channel) assertFalse(bar.getActions(0).hasContent());
            assertEquals(channel, bar.hasSubscribeButton());
        }
    }

    @Test
    public void unrelatedAndUnchangedElementsKeepOriginalBytes() throws Exception {
        byte[] bytes = element(false, false, item(contentTypes().get(LIKE))).toByteArray();
        assertSame(bytes, VideoActionBarButtons.hide(bytes, EnumSet.noneOf(ActionButton.class)));
        assertSame(bytes, VideoActionBarButtons.hide(bytes, EnumSet.of(CLIP)));
        byte[] unrelated = Element.getDefaultInstance().toByteArray();
        assertSame(unrelated, VideoActionBarButtons.hide(unrelated, EnumSet.of(LIKE)));
        assertNull(VideoActionBarButtons.hide(null, EnumSet.of(LIKE)));
    }

    @Test
    public void preservesUnknownTopLevelFieldsWhenRemovingButtons() throws Exception {
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        bytes.write(element(false, false, item(icon("yt_outline_share")), item(contentTypes().get(LIKE))).toByteArray());
        CodedOutputStream output = CodedOutputStream.newInstance(bytes);
        output.writeUInt32(199, 42);
        output.flush();
        CodedInputStream input = CodedInputStream.newInstance(VideoActionBarButtons.hide(bytes.toByteArray(), EnumSet.of(SHARE)));
        boolean found = false;
        while (!input.isAtEnd()) {
            int tag = input.readTag();
            if (WireFormat.getTagFieldNumber(tag) == 199) {
                assertEquals(42, input.readUInt32());
                found = true;
            } else {
                input.skipField(tag);
            }
        }
        assertTrue(found);
    }

    private static ButtonImage.Builder numericImage(int number) {
        return ButtonImage.newBuilder().addSources(ButtonImageSource.newBuilder()
                .setType(ButtonImageType.newBuilder().setIcon(ButtonImageIcon.newBuilder()
                        .setNumber(ButtonImageIconNumber.newBuilder().setValue(number)))));
    }

    @Test
    public void hidesButtonsWithoutIconNamesIndependently() {
        var buttons = List.of(THANKS, DOWNLOAD, REPORT);
        var actions = new java.util.ArrayList<VideoActionBarItem>();
        for (int number : new int[]{148, 150, 169}) {
            actions.add(item(VideoActionBarItemContent.newBuilder()
                    .setButton(ButtonViewModel.newBuilder().setImage(numericImage(number))).build()));
        }
        for (int i = 0; i < buttons.size(); i++) {
            var expected = new java.util.ArrayList<>(actions);
            expected.remove(i);
            assertEquals(expected, VideoActionBarButtons.getShownActions(actions, EnumSet.of(buttons.get(i))));
        }
    }

    @Test
    public void numericIconTakesPriorityOverClassicLayoutFallback() {
        var image = numericImage(137);
        var button = ButtonViewModel.newBuilder().setIconName("yt_outline_flag").setImage(image);
        var content = VideoActionBarItemContent.newBuilder().setButton(button).build();
        assertEquals(STOP_ADS, VideoActionBarButtons.classify(content));
        assertEquals(REPORT, VideoActionBarButtons.classify(content.toBuilder()
                .setButton(button.clearImage()).build()));
    }
}
