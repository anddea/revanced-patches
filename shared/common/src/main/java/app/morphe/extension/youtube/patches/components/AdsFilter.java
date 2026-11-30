/*
 * Copyright 2026 Morphe.
 * https://github.com/MorpheApp/morphe-patches
 *
 * Original hard forked code:
 * https://github.com/ReVanced/revanced-patches/commit/724e6d61b2ecd868c1a9a37d465a688e83a74799
 *
 * See the included NOTICE file for GPLv3 Section 7 terms that apply to Morphe contributions.
 */

package app.morphe.extension.youtube.patches.components;

import app.morphe.extension.shared.settings.BaseAppSettings;
import app.morphe.extension.youtube.settings.AdsSettings;
import java.nio.charset.StandardCharsets;
import app.morphe.extension.shared.utils.Logger;
import app.morphe.extension.youtube.innertube.FeedCardLayoutOuterClass.Element;
import app.morphe.extension.youtube.innertube.FeedCardLayoutOuterClass.ElementModel;
import app.morphe.extension.youtube.patches.utils.FeedVideoCards;

import app.morphe.extension.shared.patches.components.ByteArrayFilterGroup;
import app.morphe.extension.shared.patches.components.Filter;
import app.morphe.extension.shared.patches.components.StringFilterGroup;
import app.morphe.extension.youtube.patches.spoof.SpoofOSNamePatch;
import app.reseam.runtime.Export;

/**
 * If A/B testing is applied, ad components can only be filtered by identifier
 * <p>
 * Before A/B testing:
 * Identifier: video_display_button_group_layout.
 * Path: video_display_button_group_layout.e|ContainerType|....
 * (Path always starts with an Identifier)
 * <p>
 * After A/B testing:
 * Identifier: video_display_button_group_layout.
 * Path: video_lockup_with_attachment.e|ContainerType|....
 * (Path does not contain an Identifier)
 */
@SuppressWarnings("unused")
public final class AdsFilter extends Filter {

    /**
     * Injection point for Premium promotions delivered as feed cards.
     * Malformed or unrelated elements retain their original bytes.
     */
    @Export
    public static byte[] hidePremiumPromotionCard(byte[] bytes) {
        try {
            final String elementText = FeedVideoCards.getElementText(bytes);
            if (elementText.contains(PREMIUM_BROWSE_ID) && elementText.contains(PROMOTION_IMAGE_PATH)
                    && AdsSettings.hideYoutubePremiumPromotion.getValue()) {
                // The accounts of a newer A/B test of the feed cards get the Premium promotion as a card,
                // with a promotion image instead of the thumbnail of a video.
                ElementModel model = Element.parseFrom(bytes).getType().getComponentType().getModel();
                if (model.hasLockupModel() && model.getLockupModel().getViewModel().getLockupViewModel()
                        .getContentImage().getThumbnailViewModel().getImage()
                        .toString(StandardCharsets.ISO_8859_1).contains(PROMOTION_IMAGE_PATH)) {
                    Logger.printDebug(() -> "Hiding YouTube Premium promotion card");
                    return EMPTY_BYTE_ARRAY;
                }
            }

        } catch (Exception ex) {
            Logger.printException(() -> "hidePremiumPromotionCard failure", ex);
        }
        return bytes;
    }

    /**
     * Browse id of the Premium page, opened by the buttons of the Premium promotions.
     */
    private static final String PREMIUM_BROWSE_ID = "SPunlimited";
    /**
     * Images of the YouTube promotions, such as https://www.gstatic.com/youtube/img/promos/growth/abc_960x300.png.
     * The images of the videos are on other hosts.
     */
    private static final String PROMOTION_IMAGE_PATH = "gstatic.com/youtube/img/promos/";

    private static final byte[] EMPTY_BYTE_ARRAY = new byte[0];

    /**
     * Injection point.
     * <p>
     * The ads of the Shorts feed are placed between the Shorts of every channel,
     * so they are not ads of a whitelisted channel.
     */
    @Export
    public static String hideShortsAds(String osName) {
        return SpoofOSNamePatch.getOSName(AdsSettings.hideVideoAds.getValue());
    }

    private final ByteArrayFilterGroup creatorStoreShelfBuffer;
    private final StringFilterGroup creatorStoreShelf;

    public AdsFilter() {
        // Identifiers.

        final StringFilterGroup alertBannerPromo = new StringFilterGroup(
                BaseAppSettings.hidePromotionAlertBanner,
                "alert_banner_promo."
        );

        final StringFilterGroup generalAds = new StringFilterGroup(
                AdsSettings.hideGeneralAds,
                "_ad_with",
                "_buttoned_layout",
                "ads_video_with_context",
                "banner_text_icon",
                "brand_video_shelf",
                "brand_video_singleton",
                "carousel_ad",
                "carousel_footered_layout",
                "carousel_headered_layout",
                "compact_landscape_image_layout", // Tablet layout search results.
                "composite_concurrent_carousel_layout",
                "full_width_portrait_image_layout",
                // full_width_square_image_button_group_layout, landscape_image_button_group_layout, text_image_button_group_layout
                "full_width_square_image_carousel_layout",
                "full_width_square_image_layout",
                "hero_promo_image",
                "image_button_group_layout",
                "landscape_image_carousel_layout",
                "landscape_image_wide_button_layout",
                "legal_disclosure",
                "lumiere_promo_carousel",
                "primetime_promo",
                "product_details",
                "shopping_timely_shelf.", // Injection point below hides the empty space.
                "square_image_layout",
                "text_image_button_layout",
                "text_image_no_button_layout", // Tablet layout search results.
                "video_display_button_group_layout",
                "video_display_carousel_button_group_layout",
                "video_display_carousel_buttoned_short_dr_layout",
                "video_display_full_buttoned_short_dr_layout",
                "video_display_full_layout",
                "watch_metadata_app_promo"
        );

        final StringFilterGroup merchandise = new StringFilterGroup(
                AdsSettings.hideMerchandiseShelf,
                "product_carousel",
                "shopping_carousel"
        );

        final StringFilterGroup promotionBanner = new StringFilterGroup(
                AdsSettings.hideYoutubePremiumPromotion,
                "statement_banner"
        );

        final StringFilterGroup selfSponsor = new StringFilterGroup(
                AdsSettings.hideSelfSponsorCards,
                "cta_shelf_card"
        );

        final StringFilterGroup shoppingLinks = new StringFilterGroup(
                AdsSettings.hideShoppingLinks,
                "shopping_description_shelf"
        );

        final StringFilterGroup viewProducts = new StringFilterGroup(
                AdsSettings.hideViewProducts,
                "product_item",
                "products_in_video",
                "shopping_overlay"
        );

        final StringFilterGroup webSearchPanel = new StringFilterGroup(
                AdsSettings.hideWebSearchResults,
                "web_link_panel",
                "web_result_panel"
        );

        addIdentifierCallbacks(
                alertBannerPromo,
                merchandise,
                promotionBanner,
                selfSponsor,
                shoppingLinks,
                viewProducts,
                webSearchPanel
        );

        // Path.

        creatorStoreShelf = new StringFilterGroup(
                null,
                "horizontal_shelf."
        );

        creatorStoreShelfBuffer = new ByteArrayFilterGroup(
                AdsSettings.hideCreatorStoreShelf,
                "shopping_item_card_list."
        );

        final StringFilterGroup paidContent = new StringFilterGroup(
                AdsSettings.hidePaidPromotionLabel,
                "paid_content_overlay",
                "reel_player_disclosure",
                "shorts_disclosure"
        );

        addPathCallbacks(
                creatorStoreShelf,
                generalAds,
                paidContent,
                viewProducts
        );
    }

    @Override
    public boolean isFiltered(String path, String identifier, String allValue, byte[] buffer,
                              StringFilterGroup matchedGroup, FilterContentType contentType, int contentIndex) {
        if (matchedGroup == creatorStoreShelf) {
            return contentIndex == 0 && creatorStoreShelfBuffer.check(buffer).isFiltered();
        }
        return true;
    }
}
