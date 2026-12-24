package app.morphe.extension.youtube.patches.feed;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertSame;

import com.google.protobuf.ByteString;

import org.junit.Test;

import app.morphe.extension.youtube.innertube.FeedCardLayoutOuterClass.*;

public class FeedCardBackgroundPatchTest {
    private static Element card(String uri) {
        return Element.newBuilder().setType(ElementType.newBuilder()
                .setComponentType(ComponentType.newBuilder()
                        .setTemplateConfig(TemplateConfig.newBuilder()
                                .setUriTemplateConfig(UriTemplateConfig.newBuilder().setUri(uri)))
                        .setModel(ElementModel.newBuilder().setLockupModel(LockupModel.newBuilder()
                                .setTheme(ByteString.copyFromUtf8("theme"))
                                .setViewModel(LockupViewModelHolder.newBuilder()
                                        .setLockupViewModel(LockupViewModel.newBuilder()
                                                .setContentId("video-id").setContentType(1)))
                                .setContext(ElementContext.newBuilder()
                                        .setElementsExperiments(ElementsExperiments.newBuilder()
                                                .setLockupExperiments(ByteString.copyFromUtf8("other flags"))
                                                .setCardLayoutExperiments(CardLayoutExperiments.newBuilder()
                                                        .setEnableMetadataBackground(true)
                                                        .setEnableColorSampledBackground(true)
                                                        .setEnableBlurredBottomBackground(true))))))))
                .build();
    }

    @Test
    public void normalizesBothTemplateExtensionsWithoutChangingCardContents() throws Exception {
        for (String uri : new String[]{"lockup.eml-fe|1234", "lockup.e-w|1234"}) {
            Element original = card(uri);
            Element result = Element.parseFrom(FeedCardBackgroundPatch.normalizeCardBackground(original.toByteArray()));
            var oldComponent = original.getType().getComponentType();
            var newComponent = result.getType().getComponentType();
            var oldCard = oldComponent.getModel().getLockupModel();
            var newCard = newComponent.getModel().getLockupModel();
            var flags = newCard.getContext().getElementsExperiments().getCardLayoutExperiments();
            assertFalse(flags.getEnableColorSampledBackground());
            assertFalse(flags.getEnableMetadataBackground());
            assertFalse(flags.getEnableBlurredBottomBackground());
            // Commands, metadata, theme, padding, subscriptions and unrelated experiments survive.
            assertEquals(original, result.toBuilder().setType(result.getType().toBuilder()
                    .setComponentType(newComponent.toBuilder().setModel(newComponent.getModel().toBuilder()
                            .setLockupModel(newCard.toBuilder().setContext(oldCard.getContext()))))).build());
            byte[] normalized = result.toByteArray();
            assertSame(normalized, FeedCardBackgroundPatch.normalizeCardBackground(normalized));
        }
    }

    @Test
    public void removesBlurEvenWhenTheEarlierPortAlreadyNormalizedMetadata() throws Exception {
        Element element = card("lockup.e-w|1234");
        var component = element.getType().getComponentType();
        var card = component.getModel().getLockupModel();
        var context = card.getContext();
        var experiments = context.getElementsExperiments();
        // The first port returned immediately for this state, leaving the blurred bottom enabled.
        byte[] previousPort = element.toBuilder().setType(element.getType().toBuilder()
                .setComponentType(component.toBuilder().setModel(component.getModel().toBuilder()
                        .setLockupModel(card.toBuilder().setContext(context.toBuilder()
                                .setElementsExperiments(experiments.toBuilder()
                                        .setCardLayoutExperiments(experiments.getCardLayoutExperiments().toBuilder()
                                                .setEnableMetadataBackground(false)))))))).build().toByteArray();
        var flags = Element.parseFrom(FeedCardBackgroundPatch.normalizeCardBackground(previousPort))
                .getType().getComponentType().getModel().getLockupModel()
                .getContext().getElementsExperiments().getCardLayoutExperiments();
        assertFalse(flags.getEnableBlurredBottomBackground());
        assertFalse(flags.getEnableColorSampledBackground());
        assertFalse(flags.getEnableMetadataBackground());
    }

    @Test
    public void leavesOtherTemplatesAndMissingCardModelsUntouched() {
        for (String uri : new String[]{"video_lockup_with_attachment.eml|1234", "lockup_metadata.e|1234",
                "lockup.element|1234", "lockup.eml_x|1234", "lockup.eml-js-fe|1234", "lockup.e"}) {
            byte[] original = card(uri).toByteArray();
            assertSame(uri, original, FeedCardBackgroundPatch.normalizeCardBackground(original));
        }
        Element element = card("lockup.eml-fe|1234");
        byte[] noModel = element.toBuilder().setType(element.getType().toBuilder()
                .setComponentType(element.getType().getComponentType().toBuilder().clearModel())).build().toByteArray();
        assertSame(noModel, FeedCardBackgroundPatch.normalizeCardBackground(noModel));
        assertSame(null, FeedCardBackgroundPatch.normalizeCardBackground(null));
    }
}
