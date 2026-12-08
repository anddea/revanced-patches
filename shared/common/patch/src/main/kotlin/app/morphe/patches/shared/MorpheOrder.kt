package app.morphe.patches.shared

import app.morphe.extension.music.patches.casting.bindings.CastingPatch
import app.morphe.extension.music.patches.actionbar.bindings.ActionBarPatch
import app.morphe.extension.music.patches.bindings.ForceOriginalAudioPatch as MusicForceOriginalAudioPatch
import app.morphe.extension.music.patches.bindings.MusicGlassMiniplayer
import app.morphe.extension.music.patches.downloads.bindings.LocalDownloadManager
import app.morphe.extension.music.patches.flyout.bindings.FlyoutPatch
import app.morphe.extension.music.patches.applemusicartwork.bindings.AppleMusicArtworkPatch
import app.morphe.extension.music.patches.lyrics.bindings.LockScreenLyrics
import app.morphe.extension.music.patches.lyrics.bindings.LyricsPatch
import app.morphe.extension.music.patches.lyrics.bindings.MiniPlayerLyrics
import app.morphe.extension.music.patches.spoof.bindings.SpoofVideoStreamsPatch as MusicSpoofVideoStreamsPatch
import app.morphe.extension.music.patches.utils.bindings.DrawableColorPatch as MusicDrawableColorPatch
import app.morphe.extension.music.patches.utils.bindings.InitializationPatch
import app.morphe.extension.shared.patches.bindings.AutoCaptionsPatch
import app.morphe.extension.shared.patches.bindings.CustomBrandingPatch
import app.morphe.extension.shared.patches.bindings.GmsCoreSupport
import app.morphe.extension.youtube.ambientlight.bindings.AmbientLightController
import app.morphe.extension.youtube.patches.bindings.AppRefreshRatePatch
import app.morphe.extension.youtube.patches.bindings.CaptionMenu
import app.morphe.extension.youtube.patches.bindings.CopyTextPatch
import app.morphe.extension.youtube.patches.bindings.FeedVideoActionsPatch
import app.morphe.extension.youtube.patches.bindings.ForceOriginalAudioPatch as YouTubeForceOriginalAudioPatch
import app.morphe.extension.youtube.patches.bindings.FullscreenVideoScalePatch
import app.morphe.extension.youtube.patches.bindings.InAppDownloadsPatch
import app.morphe.extension.youtube.patches.bindings.OpenChannelOfLiveAvatarPatch
import app.morphe.extension.youtube.patches.bindings.PlaylistPatch
import app.morphe.extension.youtube.patches.bindings.PostImageDownloadPatch
import app.morphe.extension.youtube.patches.bindings.PreferredCaptionLanguagePatch
import app.morphe.extension.youtube.patches.bindings.ReloadVideoPatch
import app.morphe.extension.youtube.patches.components.bindings.CommentsFilter
import app.morphe.extension.youtube.patches.components.bindings.FeedComponentsFilter
import app.morphe.extension.youtube.patches.general.bindings.DownloadActionsPatch
import app.morphe.extension.youtube.patches.general.bindings.GeneralPatch
import app.morphe.extension.youtube.patches.general.bindings.NavigationButtonsPatch
import app.morphe.extension.youtube.patches.general.offline.bindings.OfflineScreens
import app.morphe.extension.youtube.patches.player.bindings.PlayerPatch
import app.morphe.extension.youtube.patches.shorts.bindings.CustomActionsPatch
import app.morphe.extension.youtube.patches.shorts.bindings.ShortsPatch
import app.morphe.extension.youtube.patches.shorts.bindings.ShortsRepeatStatePatch
import app.morphe.extension.youtube.patches.spoof.bindings.SpoofVideoStreamsPatch as YouTubeSpoofVideoStreamsPatch
import app.morphe.extension.youtube.patches.theme.bindings.StatusBarPatch
import app.morphe.extension.youtube.patches.theme.bindings.ThemePatch
import app.morphe.extension.youtube.patches.utils.bindings.FeedVideoCards
import app.morphe.extension.youtube.patches.utils.bindings.PlayerTypeHookPatch
import app.morphe.extension.youtube.patches.video.bindings.AdvancedVideoQualityMenuPatch
import app.morphe.extension.youtube.patches.video.bindings.CustomPlaybackSpeedPatch
import app.morphe.extension.youtube.patches.video.bindings.VideoQualityPatch
import app.morphe.extension.youtube.patches.voiceovertranslation.bindings.TranslationPlaybackController
import app.morphe.extension.youtube.shared.bindings.VideoInformation
import app.morphe.extension.youtube.sponsorblock.bindings.SponsorBlockOfflineStorage
import app.morphe.extension.youtube.sponsorblock.ui.bindings.SponsorBlockViewController
import app.reseam.patch.ExtMethod
import app.reseam.patch.MethodTarget
import app.reseam.patch.RunList
import app.reseam.patch.patch

/**
 * These hooks in [order], the order Morphe applied them in. Hooks that several patches add at one
 * place change the same value in turn, and Morphe added them in its own patch order, which the
 * extension relies on. Reseam runs patches in another order, so the place applies this list.
 */
fun <T> List<T>.inMorpheOrder(order: List<ExtMethod>, hook: (T) -> ExtMethod): List<T> = sortedBy { value ->
    order.indexOf(hook(value)).also { require(it >= 0) { "${hook(value)} has no place in Morphe's order" } }
}

fun List<ExtMethod>.inMorpheOrder(order: List<ExtMethod>): List<ExtMethod> = inMorpheOrder(order) { it }

private class PlacedHook(val method: String, val hook: ExtMethod, val prepends: Boolean, val attach: () -> Unit)

private val placedHooks = RunList<PlacedHook>()

private val placedOrder = listOf(
    ThemePatch.setActivityTheme,
    ReloadVideoPatch.setMainActivity,
    OpenChannelOfLiveAvatarPatch.setMainActivity,
    StatusBarPatch.initialize,
    MusicDrawableColorPatch.setTheme,
    GmsCoreSupport.checkGmsCore,
    ShortsRepeatStatePatch.setMainActivity,
    YouTubeForceOriginalAudioPatch.setEnabled,
    MusicForceOriginalAudioPatch.setEnabled,
    YouTubeSpoofVideoStreamsPatch.setClientOrderToUse,
    MusicSpoofVideoStreamsPatch.setClientOrderToUse,
    CustomBrandingPatch.setBranding,
    CustomBrandingPatch.applyYouTubeSplashAnimation,
    CustomBrandingPatch.applySplashAnimation,
    AppRefreshRatePatch.initialize,
    InitializationPatch.onCreate,
    AutoCaptionsPatch.videoInformationLoaded,
    AutoCaptionsPatch.setCaptionsButtonStatus,
    PreferredCaptionLanguagePatch.videoInformationLoaded,
    TranslationPlaybackController.nativeVideoLoaded,
    VideoInformation.setChannelId,
    OfflineScreens.openLibraryInsteadOfCommand,
    InAppDownloadsPatch.replaceDownloadActionCommand,
    DownloadActionsPatch.inAppVideoDownloadButtonOnClick,
    SponsorBlockOfflineStorage.offlineVideoAction,
    PlaylistPatch.onComponentHostTouch,
    FeedVideoActionsPatch.onComponentHostTouch,
    PostImageDownloadPatch.onComponentHostTouch,
    CopyTextPatch.onComponentHostTouch,
    VideoQualityPatch.onVideoIntentLoaded,
    OpenChannelOfLiveAvatarPatch.openChannel,
    ShortsPatch.openShortInRegularPlayer,
    FlyoutPatch.commandResolverOnClick,
    ActionBarPatch.inAppDownloadButtonOnClick,
    SponsorBlockViewController.initialize,
    AmbientLightController.initialize,
    CommentsFilter.hideInComments,
    CaptionMenu.onDialog,
    DownloadActionsPatch.setQueueBottomSheetFlyout,
    FeedVideoCards.onComponentHostLayout,
    FeedVideoActionsPatch.onComponentHostLayout,
    PlaylistPatch.onComponentHostLayout,
    FullscreenVideoScalePatch.attachPlayerOverlay,
    PlayerTypeHookPatch.setPlayerType,
    PlayerPatch.onVideoDescriptionCreate,
    CustomActionsPatch.onFlyoutMenuCreate,
    CustomPlaybackSpeedPatch.onFlyoutMenuCreate,
    AdvancedVideoQualityMenuPatch.onFlyoutMenuCreate,
    GeneralPatch.setSearchBarBackButtonActive,
    PlaylistPatch.clearBrowseId,
    FeedComponentsFilter.clearBrowseId,
    NavigationButtonsPatch.watchSlimStatusBar,
    StatusBarPatch.apply,
    NavigationButtonsPatch.setNavigationBarOpaque,
    NavigationButtonsPatch.setNavigationBarGlass,
    NavigationButtonsPatch.hideNavigationBar,
    ShortsPatch.setNavigationBar,
    LocalDownloadManager.onSetMetadata,
    CastingPatch.onSetMetadata,
    CastingPatch.onSetPlaybackState,
    LyricsPatch.onSetMetadata,
    AppleMusicArtworkPatch.onSetMetadata,
    AppleMusicArtworkPatch.onSetPlaybackState,
    MiniPlayerLyrics.onMediaSessionSetMetadata,
    LockScreenLyrics.onMediaSessionSetMetadata,
    MusicGlassMiniplayer.onSetPlaybackState,
    LyricsPatch.onSetPlaybackState,
)

/**
 * Runs [attach], which adds code calling [hook] at one place of [method], once every patch has
 * registered its own: hooks that several patches add at one method's start, or at one call in it,
 * then run in Morphe's order. Code added after a call runs ahead of code added there before, so such
 * hooks pass [prepends]. Patches calling this depend on [morpheOrderPatch].
 */
fun addInMorpheOrder(method: MethodTarget, hook: ExtMethod, prepends: Boolean = false, attach: () -> Unit) =
    placedHooks.add(PlacedHook("${method.owner}->${method.name}${method.proto}", hook, prepends, attach))

val morpheOrderPatch = patch {
    afterDependents {
        placedHooks.values.groupBy { it.method }.values.forEach { hooks ->
            val prepends = hooks.map { it.prepends }.distinct().single()
            hooks.inMorpheOrder(placedOrder) { it.hook }.let { if (prepends) it.reversed() else it }.forEach { it.attach() }
        }
    }
}
