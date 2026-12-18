package app.morphe.extension.youtube.patches.shorts;

import app.morphe.extension.youtube.settings.ShortsSettings;
import app.morphe.extension.youtube.settings.ShortsPlayerComponentsSettings;
import app.morphe.extension.youtube.settings.ShortsPlayerComponentsActionButtonsSettings;
import app.morphe.extension.youtube.settings.ShortsExperimentalFlagsSettings;
import app.morphe.extension.shared.settings.SettingValues;
import static app.morphe.extension.shared.utils.Utils.hideViewUnderCondition;

import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;

import androidx.annotation.NonNull;

import com.google.android.libraries.youtube.rendering.ui.pivotbar.PivotBar;

import java.lang.ref.WeakReference;

import app.morphe.extension.shared.utils.Logger;
import app.morphe.extension.shared.utils.ResourceUtils;
import app.morphe.extension.youtube.patches.player.OpenVideosFullscreenHookPatch;
import app.morphe.extension.youtube.shared.NavigationBar.NavigationButton;
import app.morphe.extension.youtube.shared.ShortsPlayerState;
import app.morphe.extension.youtube.utils.VideoUtils;
import app.reseam.runtime.Export;
import kotlin.Unit;

@SuppressWarnings("unused")
public class ShortsPatch {
    public enum ShortsPlayerType {
        SHORTS_PLAYER,
        REGULAR_PLAYER,
        REGULAR_PLAYER_FULLSCREEN
    }

    private static final boolean ENABLE_SHORTS_TIME_STAMP =
            ShortsExperimentalFlagsSettings.enableShortsTimeStamp.getValue();
    private static final boolean ENABLE_SHORTS_CLEAR_MODE =
            ENABLE_SHORTS_TIME_STAMP && ShortsExperimentalFlagsSettings.enableShortsClearMode.getValue();
    public static final boolean HIDE_SHORTS_NAVIGATION_BAR =
            ShortsExperimentalFlagsSettings.hideShortsNavigationBar.getValue();
    private static final double NAVIGATION_BAR_HEIGHT_PERCENTAGE;
    private static int navigationBarHeight = -1;

    static {
        if (HIDE_SHORTS_NAVIGATION_BAR) {
            ShortsPlayerState.getOnChange().addObserver((ShortsPlayerState state) -> {
                setNavigationBarLayoutParams(state);
                return Unit.INSTANCE;
            });
        }

        final int heightPercentage = SettingValues.intValue(ShortsExperimentalFlagsSettings.shortsNavigationBarHeightPercentage);

        NAVIGATION_BAR_HEIGHT_PERCENTAGE = heightPercentage / 100d;
    }

    @Export
    public static boolean disableResumingStartupShortsPlayer() {
        return ShortsSettings.disableResumingShortsPlayer.getValue();
    }

    @Export(name = "disableResumingStartupShortsPlayerOverride")
    public static boolean disableResumingStartupShortsPlayer(boolean original) {
        return !ShortsSettings.disableResumingShortsPlayer.getValue() && original;
    }

    @Export
    public static boolean enableShortsTimeStamp(boolean original) {
        return ENABLE_SHORTS_TIME_STAMP || original;
    }

    // If this is not overridden, timestamps will not be enabled on Shorts played on the channel.
    @Export(name = "enableShortsTimeStampIndex")
    public static int enableShortsTimeStamp(int original) {
        return ENABLE_SHORTS_TIME_STAMP ? 10010 : original;
    }

    @Export
    public static boolean enableShortsTimeStampReverse(boolean original) {
        return !ENABLE_SHORTS_TIME_STAMP && original;
    }

    @Export
    public static boolean enableShortsClearMode(boolean original) {
        return ENABLE_SHORTS_CLEAR_MODE || original;
    }

    @Export
    public static void hideShortsCommentsButton(View view) {
        hideViewUnderCondition(ShortsPlayerComponentsActionButtonsSettings.hideShortsCommentsButton.getValue(), view);
    }

    public static ViewGroup hideShortsInfoPanel(ViewGroup viewGroup) {
        return ShortsPlayerComponentsSettings.hideShortsInfoPanel.getValue() ? null : viewGroup;
    }

    @Export
    public static boolean hideShortsLikeButton() {
        return ShortsPlayerComponentsActionButtonsSettings.hideShortsLikeButton.getValue();
    }

    @Export
    public static void hideShortsRemixButton(View view) {
        hideViewUnderCondition(ShortsPlayerComponentsActionButtonsSettings.hideShortsRemixButton.getValue(), view);
    }

    @Export
    public static void hideShortsShareButton(View view) {
        hideViewUnderCondition(ShortsPlayerComponentsActionButtonsSettings.hideShortsShareButton.getValue(), view);
    }

    @Export
    public static boolean hideShortsSoundButton() {
        return ShortsPlayerComponentsActionButtonsSettings.hideShortsSoundButton.getValue();
    }

    private static int zeroPaddingDimenId = -1;

    @Export
    public static int getShortsSoundButtonDimenId(int dimenId) {
        if (!ShortsPlayerComponentsActionButtonsSettings.hideShortsSoundButton.getValue()) {
            return dimenId;
        }
        if (zeroPaddingDimenId == -1) {
            zeroPaddingDimenId = ResourceUtils.getDimenIdentifier("revanced_zero_padding");
        }
        return zeroPaddingDimenId != 0 ? zeroPaddingDimenId : dimenId;
    }

    @Export
    public static int hideShortsSubscribeButton(int original) {
        return ShortsPlayerComponentsSettings.hideShortsSubscribeButton.getValue() ? 0 : original;
    }

    // YouTube 18.29.38 ~ YouTube 19.28.42
    @Export
    public static boolean hideShortsPausedHeader() {
        return ShortsPlayerComponentsSettings.hideShortsPausedHeader.getValue();
    }

    // YouTube 19.29.42 ~
    @Export(name = "hideShortsPausedHeaderOverride")
    public static boolean hideShortsPausedHeader(boolean original) {
        return ShortsPlayerComponentsSettings.hideShortsPausedHeader.getValue() || original;
    }

    @Export
    public static boolean hideShortsToolBar(boolean original) {
        return !ShortsExperimentalFlagsSettings.hideShortsToolbar.getValue() && original;
    }

    /**
     * BottomBarContainer is the parent view of {@link PivotBar},
     * And can be hidden using {@link View#setVisibility} only when it is initialized.
     * <p>
     * If it was not hidden with {@link View#setVisibility} when it was initialized,
     * it should be hidden with {@link FrameLayout.LayoutParams}.
     * <p>
     * When Shorts is opened, {@link FrameLayout.LayoutParams} should be changed to 0dp,
     * When Shorts is closed, {@link FrameLayout.LayoutParams} should be changed to the original.
     */
    private static WeakReference<View> bottomBarContainerRef = new WeakReference<>(null);

    private static FrameLayout.LayoutParams originalLayoutParams;
    private static final FrameLayout.LayoutParams zeroLayoutParams =
            new FrameLayout.LayoutParams(0, 0);

    @Export
    public static void setNavigationBar(View view) {
        if (!HIDE_SHORTS_NAVIGATION_BAR) {
            return;
        }
        bottomBarContainerRef = new WeakReference<>(view);
        if (!(view.getLayoutParams() instanceof FrameLayout.LayoutParams lp)) {
            return;
        }
        if (originalLayoutParams == null) {
            originalLayoutParams = lp;
        }
    }

    @Export
    public static int setNavigationBarHeight(int original) {
        if (HIDE_SHORTS_NAVIGATION_BAR) {
            if (navigationBarHeight == -1) {
                navigationBarHeight = (int) Math.round(original * NAVIGATION_BAR_HEIGHT_PERCENTAGE);
            }
            return navigationBarHeight;
        }
        return original;
    }

    private static void setNavigationBarLayoutParams(@NonNull ShortsPlayerState shortsPlayerState) {
        final View navigationBar = bottomBarContainerRef.get();
        if (navigationBar == null) {
            return;
        }
        if (!(navigationBar.getLayoutParams() instanceof FrameLayout.LayoutParams lp)) {
            return;
        }
        navigationBar.setLayoutParams(
                shortsPlayerState.isClosed()
                        ? originalLayoutParams
                        : zeroLayoutParams
        );
    }

    @Export
    public static boolean restoreShortsOldPlayerLayout() {
        return !ShortsExperimentalFlagsSettings.restoreShortsOldPlayerLayout.getValue();
    }

    @Export
    public static boolean openShortInRegularPlayer(String videoId) {
        try {
            ShortsPlayerType shortsPlayerType = SettingValues.enumValue(ShortsSettings.shortsPlayerType, ShortsPlayerType.class);
            if (shortsPlayerType == ShortsPlayerType.SHORTS_PLAYER) {
                return false; // Default unpatched behavior.
            }

            if (videoId.isEmpty()) {
                // Shorts was opened using launcher app shortcut.
                //
                // This check will not detect if the Shorts app shortcut is used
                // while the app is running in the background (instead the regular player is opened).
                // To detect that the hooked method map parameter can be checked
                // if integer key 'com.google.android.apps.youtube.app.endpoint.flags'
                // has bitmask 16 set.
                //
                // This use case seems unlikely if the user has the Shorts
                // set to open in the regular player, so it's ignored as
                // checking the map makes the patch more complicated.
                Logger.printDebug(() -> "Ignoring Short with no videoId");
                return false;
            }

            if (NavigationButton.getSelectedNavigationButton() == NavigationButton.SHORTS) {
                return false; // Always use Shorts player for the Shorts nav button.
            }

            OpenVideosFullscreenHookPatch.setOpenNextVideoFullscreen(
                    shortsPlayerType == ShortsPlayerType.REGULAR_PLAYER_FULLSCREEN
            );
            VideoUtils.openVideo(videoId, true);
            return true;
        } catch (Exception ex) {
            OpenVideosFullscreenHookPatch.setOpenNextVideoFullscreen(null);
            Logger.printException(() -> "openShortInRegularPlayer failure", ex);
            return false;
        }
    }

}
