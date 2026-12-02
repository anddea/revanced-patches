package app.morphe.extension.music.patches.components;

import app.morphe.extension.shared.settings.BaseAppSettings;
import app.morphe.extension.music.settings.AdsSettings;
import app.morphe.extension.shared.patches.components.ByteArrayFilterGroup;
import app.morphe.extension.shared.patches.components.Filter;
import app.morphe.extension.shared.patches.components.StringFilterGroup;

@SuppressWarnings("unused")
public final class AdsFilter extends Filter {
    private final StringFilterGroup compactBanner;
    private final ByteArrayFilterGroup circleIconButton;

    public AdsFilter() {
        final StringFilterGroup alertBannerPromo = new StringFilterGroup(
                BaseAppSettings.hidePromotionAlertBanner,
                "alert_banner_promo."
        );

        final StringFilterGroup paidPromotionLabel = new StringFilterGroup(
                AdsSettings.hidePaidPromotionLabel,
                "music_paid_content_overlay."
        );

        addIdentifierCallbacks(alertBannerPromo, paidPromotionLabel);

        compactBanner = new StringFilterGroup(
                BaseAppSettings.hidePromotionAlertBanner,
                "music_compact_banner."
        );

        final StringFilterGroup statementBanner = new StringFilterGroup(
                AdsSettings.hideGeneralAds,
                "statement_banner"
        );

        circleIconButton = new ByteArrayFilterGroup(
                BaseAppSettings.hidePromotionAlertBanner,
                "music_circle_icon_button."
        );

        addPathCallbacks(compactBanner, statementBanner);
    }

    @Override
    public boolean isFiltered(String path, String identifier, String allValue, byte[] buffer,
                              StringFilterGroup matchedGroup, FilterContentType contentType, int contentIndex) {
        if (matchedGroup == compactBanner) {
            return contentIndex == 0 && circleIconButton.check(buffer).isFiltered();
        }

        return true;
    }
}
