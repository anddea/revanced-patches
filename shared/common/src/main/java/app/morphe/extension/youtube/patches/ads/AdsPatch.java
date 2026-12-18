package app.morphe.extension.youtube.patches.ads;

import app.morphe.extension.youtube.settings.AdsSettings;
import static app.morphe.extension.shared.utils.Utils.hideViewBy0dpUnderCondition;
import static app.morphe.extension.shared.utils.Utils.hideViewUnderCondition;

import android.view.View;
import android.widget.TextView;

import java.util.ArrayList;
import java.util.List;

import app.morphe.extension.shared.utils.Logger;
import app.morphe.extension.shared.utils.Utils;
import app.morphe.extension.youtube.shared.VideoInformation;
import app.morphe.extension.youtube.utils.ExtendedUtils;
import app.morphe.extension.youtube.whitelist.Whitelist;
import app.morphe.extension.youtube.whitelist.Whitelist.WhitelistType;
import app.reseam.runtime.Export;

@SuppressWarnings("unused")
public class AdsPatch {
    private static final boolean HIDE_END_SCREEN_STORE_BANNER =
            AdsSettings.hideEndScreenStoreBanner.getValue();
    private static final boolean HIDE_GENERAL_ADS =
            AdsSettings.hideGeneralAds.getValue();
    // https://github.com/ReVanced/revanced-patches/issues/1091
    private static final boolean HIDE_GET_PREMIUM =
            AdsSettings.hideYoutubePremiumPromotion.getValue();
    private static final boolean HIDE_VIDEO_ADS =
            AdsSettings.hideVideoAds.getValue();
    private static final String[] PLAYER_POPUP_AD_PANEL_IDS = {
            "PAproduct", // Shopping.
            "jumpahead" // Premium promotion.
    };

    // https://encrypted-tbn0.gstatic.com/shopping?q=tbn
    private static final String STORE_BANNER_DOMAIN =
            "gstatic.com/shopping";

    /**
     * Injection point.
     * Hide the view, which shows ads in the homepage.
     *
     * @param view The view, which shows ads.
     */
    @Export
    public static void hideAdAttributionView(View view) {
        hideViewBy0dpUnderCondition(HIDE_GENERAL_ADS, view);
    }

    /**
     * Injection point.
     *
     * @param elementsList List of components of the end screen container.
     * @param protobufList Component (ProtobufList).
     */
    @Export
    public static void hideEndScreenStoreBanner(List<Object> elementsList, Object protobufList) {
        if (HIDE_END_SCREEN_STORE_BANNER &&
                protobufList.toString().contains(STORE_BANNER_DOMAIN)) {
            Logger.printDebug(() -> "Hiding store banner");
            return;
        }

        elementsList.add(protobufList);
    }

    /**
     * Injection point.
     */
    @Export
    public static boolean hideGetPremium() {
        return HIDE_GET_PREMIUM;
    }

    /**
     * Injection point.
     */
    @Export
    public static boolean hideAds() {
        return HIDE_GENERAL_ADS;
    }

    /**
     * Injection point.
     *
     * Requests are built before their channel is known. Keep them available when
     * an ad whitelist exists so hideVideoAds() can filter ads per channel.
     */
    @Export
    public static boolean hideShortsAds(boolean original) {
        return (HIDE_VIDEO_ADS && Whitelist.isEmpty(WhitelistType.ADS)) || original;
    }

    /**
     * Injection point.
     */
    @Export
    public static boolean hidePlayerPopupAds(String panelId) {
        return AdsSettings.hidePlayerPopupAds.getValue()
                && Utils.containsAny(panelId, PLAYER_POPUP_AD_PANEL_IDS);
    }

    /**
     * Injection point.
     */
    @Export
    public static void hideShortsPaidPromotionLabel(TextView textView) {
        hideViewUnderCondition(AdsSettings.hidePaidPromotionLabel.getValue(), textView);
    }

    /**
     * Injection point.
     */
    @Export
    public static boolean hideVideoAds() {
        if (!HIDE_VIDEO_ADS) {
            return false;
        }

        final String channelId = VideoInformation.getChannelId();
        final boolean whitelisted = Whitelist.isChannelWhitelistedAds(channelId);
        Logger.printDebug(() -> (whitelisted ? "Allowing" : "Hiding")
                + " video ads of channel: " + channelId);
        return !whitelisted;
    }

    /**
     * Category of the activated ad slot triggers that expire the slot.
     */
    private static final int SLOT_EXPIRATION_TRIGGER_CATEGORY = 6;

    /**
     * Injection point.
     * <p>
     * Only the triggers that expire the ad slots are kept, so no ad slot is entered.
     * The slots are kept by the app until they expire, so without these triggers
     * every video adds its ad slots to the slots that are kept until the app closes.
     */
    @Export
    public static List<?> filterVideoAdTriggers(List<?> triggers) {
        if (!hideVideoAds()) return triggers;
        List<Object> expirationTriggers = new ArrayList<>();
        for (Object trigger : triggers) {
            if (AdTriggers.triggerCategory(trigger) == SLOT_EXPIRATION_TRIGGER_CATEGORY) {
                expirationTriggers.add(trigger);
            }
        }
        return expirationTriggers;
    }

    /**
     * Injection point.
     * <p>
     * Only used by old clients.
     * It is presumed to have been deprecated, and if it is confirmed that it is no longer used, remove it.
     */
    @Export(name = "hideVideoAdsOverride")
    public static boolean hideVideoAds(boolean original) {
        return !hideVideoAds() && original;
    }

    /**
     * Injection point.
     * <p>
     * Toolbar buttons (including the YouTube logo) and navigation bar buttons depend on the
     * '<a href="https://www.youtube.com/youtubei/v1/guide">'/guide' endpoint</a>' requests.
     * <p>
     * Therefore, the patch works if the 'osName' value is spoofed only in '/guide' endpoint requests.
     *
     * @return osName.
     */
    @Export
    public static String overrideOSName() {
        return ExtendedUtils.getOSName();
    }
}
