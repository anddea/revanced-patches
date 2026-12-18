/*
 * Copyright (C) 2026 lavinhoque33
 * Copyright 2026 Morphe.
 * https://github.com/MorpheApp/morphe-patches
 *
 * Adapted from lavinhoque33/revanced-patches FeedCardLayoutPatch.
 * See NOTICE for GPLv3 Section 7 terms that apply to Morphe contributions.
 */

package app.morphe.extension.youtube.patches.feed;

import java.util.regex.Pattern;

import app.morphe.extension.shared.utils.ByteTrieSearch;
import app.morphe.extension.shared.utils.Logger;
import app.morphe.extension.youtube.innertube.FeedCardLayoutOuterClass.Element;
import app.reseam.runtime.Export;

/** Lets native feed card metadata use the selected app background, just like the title. */
public final class FeedCardBackgroundPatch {
    private static final ByteTrieSearch CARD_SEARCH = new ByteTrieSearch(
            ByteTrieSearch.convertStringsToBytes("lockup.e"));
    // Both extensions are sent by the server. JavaScript templates keep their own rendering.
    private static final Pattern CARD_TEMPLATE = Pattern.compile(
            "^lockup\\.e(?:ml)?(?!-js-)(?:-[\\p{L}\\p{N}_-]+)?\\|");

    private FeedCardBackgroundPatch() {
    }

    @Export
    public static byte[] normalizeCardBackground(byte[] bytes) {
        if (bytes == null || !CARD_SEARCH.matches(bytes)) return bytes;
        try {
            Element element = Element.parseFrom(bytes);
            var component = element.getType().getComponentType();
            if (!CARD_TEMPLATE.matcher(component.getTemplateConfig().getUriTemplateConfig().getUri())
                    .find() || !component.getModel().hasLockupModel()) {
                return bytes;
            }

            var card = component.getModel().getLockupModel();
            var context = card.getContext();
            var experiments = context.getElementsExperiments();
            var cardExperiments = experiments.getCardLayoutExperiments();
            if (!cardExperiments.getEnableColorSampledBackground()
                    && !cardExperiments.getEnableMetadataBackground()
                    && !cardExperiments.getEnableBlurredBottomBackground()) return bytes;

            // The newer blurred-bottom experiment is independent of Lavin's metadata flag.
            // Leaving it enabled preserves the dark rounded image behind the channel/actions.
            // Sampled backgrounds also have their own colors, so remove both image layers and the
            // opaque metadata surface to show the same themed background as the rest of the feed.
            return element.toBuilder()
                    .setType(element.getType().toBuilder()
                            .setComponentType(component.toBuilder()
                                    .setModel(component.getModel().toBuilder()
                                            .setLockupModel(card.toBuilder()
                                                    .setContext(context.toBuilder()
                                                            .setElementsExperiments(experiments.toBuilder()
                                                                    .setCardLayoutExperiments(cardExperiments.toBuilder()
                                                                            .setEnableColorSampledBackground(false)
                                                                            .clearEnableBlurredBottomBackground()
                                                                            .setEnableMetadataBackground(false))))))))
                    .build().toByteArray();
        } catch (Exception ex) {
            Logger.printException(() -> "normalizeCardBackground failure", ex);
            return bytes;
        }
    }
}
