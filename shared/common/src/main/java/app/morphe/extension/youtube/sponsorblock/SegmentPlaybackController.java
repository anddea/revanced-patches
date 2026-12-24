/*
 * Copyright (C) 2026 anddea
 *
 * This file is part of the revanced-patches project:
 * https://github.com/anddea/revanced-patches
 *
 * Original author(s):
 * - anddea (https://github.com/anddea)
 * - inotia00 (https://github.com/inotia00)
 *
 * Licensed under the GNU General Public License v3.0.
 *
 * ------------------------------------------------------------------------
 * GPLv3 Section 7 – Additional Terms & Attribution Requirements
 * ------------------------------------------------------------------------
 *
 * This file contains substantial original work by the author(s) listed above.
 *
 * In accordance with Section 7 of the GNU General Public License v3.0,
 * the following additional terms apply to this file:
 *
 * 1. Source Credit Preservation (Section 7(b)): This specific copyright notice
 *    and the list of original authors above must be preserved in any copy
 *    or derivative work. You may add your own copyright notice below it,
 *    but you may not remove the original one.
 *
 * 2. Origin & Modification Marking (Section 7(c)): Modified versions must be
 *    clearly marked as such (e.g., by adding a "Modified by" line or a new
 *    copyright notice) and must not be misrepresented as the original work.
 *
 * 3. Version Control Attribution (Section 7(b)): Any ports or substantial
 *    modifications must retain historical authorship credit in version control
 *    systems (e.g., Git), listing original author(s) appropriately and
 *    modifiers as committers or co-authors.
 *
 * 4. User Interface Attribution (Section 7(b)): Any works containing or
 *    derived from this material must maintain a visible credit or
 *    acknowledgment to the original author(s) within the application's
 *    user interface (e.g., in an "About" or "Credits" section).
 */

package app.morphe.extension.youtube.sponsorblock;

import app.morphe.extension.youtube.settings.YouTubeSettingsStrings;
import app.morphe.extension.youtube.settings.SbSettings;
import app.morphe.extension.shared.settings.SettingValues;
import static app.morphe.extension.shared.utils.Utils.dipToPixels;
import static app.morphe.extension.youtube.shared.RootView.isAdProgressTextVisible;
import static app.morphe.extension.youtube.utils.VideoUtils.getFormattedTimeStamp;

import android.annotation.SuppressLint;
import android.app.Dialog;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Rect;
import android.graphics.drawable.ShapeDrawable;
import android.graphics.drawable.shapes.RoundRectShape;
import android.util.Range;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.view.WindowManager;
import android.view.animation.Animation;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import org.apache.commons.lang3.StringUtils;

import java.lang.ref.WeakReference;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Objects;

import app.morphe.extension.shared.utils.Logger;
import app.morphe.extension.shared.utils.ResourceUtils;
import app.morphe.extension.shared.utils.Utils;
import app.morphe.extension.youtube.shared.PlayerControlsVisibility;
import app.morphe.extension.youtube.shared.PlayerType;
import app.morphe.extension.youtube.shared.RootView;
import app.morphe.extension.youtube.shared.VideoInformation;
import app.morphe.extension.youtube.shared.VideoState;
import app.morphe.extension.youtube.patches.overlaybutton.LoopSegmentButton;
import app.morphe.extension.youtube.sponsorblock.objects.CategoryBehaviour;
import app.morphe.extension.youtube.sponsorblock.objects.SegmentCategory;
import app.morphe.extension.youtube.sponsorblock.objects.SponsorSegment;
import app.morphe.extension.youtube.sponsorblock.requests.SBRequester;
import app.morphe.extension.youtube.sponsorblock.ui.SponsorBlockViewController;
import app.morphe.extension.youtube.utils.ThemeUtils;
import app.morphe.extension.youtube.whitelist.Whitelist;
import app.reseam.runtime.Export;
import kotlin.Unit;

/**
 * Handles showing, scheduling, and skipping of all {@link SponsorSegment} for the current video.
 * <p>
 * Class is not thread safe. All methods must be called on the main thread unless otherwise specified.
 */
@SuppressWarnings("unused")
public class SegmentPlaybackController {
    /**
     * Enum for configurable durations (1 to 10 seconds) for skip button and toast display.
     */
    public enum SponsorBlockDuration {
        ONE_SECOND(1),
        TWO_SECONDS(2),
        THREE_SECONDS(3),
        FOUR_SECONDS(4),
        FIVE_SECONDS(5),
        SIX_SECONDS(6),
        SEVEN_SECONDS(7),
        EIGHT_SECONDS(8),
        NINE_SECONDS(9),
        TEN_SECONDS(10);

        /**
         * Duration, minus 200ms to adjust for exclusive end time checking in scheduled show/hides.
         */
        private final long adjustedDuration;

        SponsorBlockDuration(int seconds) {
            adjustedDuration = seconds * 1000L - 200;
        }
    }

    /*
     * Highlight segments have zero length as they are a point in time.
     * Draw them on screen using a fixed width bar.
     */
    private static final int HIGHLIGHT_SEGMENT_DRAW_BAR_WIDTH = dipToPixels(7);

    @NonNull
    private static String videoId = "";

    @Nullable
    private static SponsorSegment[] segments;
    /**
     * Highlight segment, if one exists and the skip behavior is not set to {@link CategoryBehaviour#SHOW_IN_SEEKBAR}.
     */
    @Nullable
    private static SponsorSegment highlightSegment;
    /**
     * Because loading can take time, show the skip to highlight for a few seconds after the segments load.
     * This is the system time (in milliseconds) to no longer show the initial display skip to highlight.
     * Value is zero if no highlight segment exists, or if the system time to show the highlight has passed.
     */
    private static long highlightSegmentInitialShowEndTime;
    /**
     * Currently playing (non-highlight) segment that user can manually skip.
     */
    @Nullable
    private static SponsorSegment segmentCurrentlyPlaying;
    /**
     * Currently playing manual skip segment that is scheduled to hide.
     * This is always NULL or equal to {@link #segmentCurrentlyPlaying}.
     */
    @Nullable
    private static SponsorSegment scheduledHideSegment;
    /**
     * Upcoming segment that is scheduled to either autoskip or show the manual skip button.
     */
    @Nullable
    private static SponsorSegment scheduledUpcomingSegment;
    private static SponsorSegment previewSegment;
    /**
     * Used to prevent re-showing a previously hidden skip button when exiting an embedded segment.
     * Only used when {@link SbSettings#sbAutoHideSkipButton} is enabled.
     * A collection of segments that have automatically hidden the skip button for, and all segments in this list
     * contain the current video time.  Segment are removed when playback exits the segment.
     */
    private static final List<SponsorSegment> hiddenSkipSegmentsForCurrentVideoTime = new ArrayList<>();
    /**
     * Current segments that have been auto skipped.
     * If field is non-null then the range will always contain the current video time.
     * Range is used to prevent auto-skipping after undo.
     * Android Range object has inclusive end time, unlike {@link SponsorSegment}.
     */
    @Nullable
    private static Range<Long> undoAutoSkipRange;
    /**
     * Range to undo if the toast is tapped.
     * Is always null or identical to the last non-null value of {@link #undoAutoSkipRange}.
     */
    @Nullable
    private static Range<Long> undoAutoSkipRangeToast;
    /**
     * System time (in milliseconds) of when to hide the skip button of {@link #segmentCurrentlyPlaying}.
     * Value is zero if playback is not inside a segment ({@link #segmentCurrentlyPlaying} is null),
     * or if {@link SbSettings#sbAutoHideSkipButton} is not enabled.
     */
    private static long skipSegmentButtonEndTime;
    @Nullable
    private static String timeWithoutSegments;
    private static int sponsorBarAbsoluteLeft;
    private static int sponsorAbsoluteBarRight;
    private static int sponsorBarThickness;

    @Nullable
    private static SponsorSegment lastSegmentSkipped;
    private static long lastSegmentSkippedTime;

    @Nullable
    private static SponsorSegment toastSegmentSkipped;
    private static int toastNumberOfSegmentsSkipped;

    /**
     * The last toast dialog showing on screen.
     */
    private static WeakReference<Dialog> toastDialogRef = new WeakReference<>(null);

    static {
        // Dismiss toast if app changes to PiP while undo skip is shown.
        PlayerType.getOnChange().addObserver((PlayerType type) -> {
            if (type == PlayerType.WATCH_WHILE_PICTURE_IN_PICTURE && dismissUndoToast()) {
                Logger.printDebug(() -> "Dismissed undo toast as playback is PiP");
            }

            return Unit.INSTANCE;
        });
    }

    /**
     * @return If the toast was on screen and is now dismissed.
     */
    private static boolean dismissUndoToast() {
        Dialog toastDialog = toastDialogRef.get();
        if (toastDialog != null && toastDialog.isShowing()) {
            toastDialog.dismiss();
            return true;
        }

        return false;
    }

    /**
     * @return The adjusted duration to show the skip button, in milliseconds.
     */
    private static long getSkipButtonDuration() {
        return SettingValues.enumValue(SbSettings.sbAutoHideSkipButtonDuration, SponsorBlockDuration.class).adjustedDuration;
    }

    /**
     * @return The adjusted duration to show the skipped toast, in milliseconds.
     */
    private static long getToastDuration() {
        return SettingValues.enumValue(SbSettings.sbToastOnSkipDuration, SponsorBlockDuration.class).adjustedDuration;
    }

    @Nullable
    static SponsorSegment[] getSegments() {
        return segments;
    }

    private static void setSegments(SponsorSegment[] videoSegments) {
        Arrays.sort(videoSegments);
        segments = videoSegments;
        calculateTimeWithoutSegments();

        if (SegmentCategory.HIGHLIGHT.behaviour == CategoryBehaviour.SKIP_AUTOMATICALLY
                || SegmentCategory.HIGHLIGHT.behaviour == CategoryBehaviour.MANUAL_SKIP) {
            for (SponsorSegment segment : videoSegments) {
                if (segment.category == SegmentCategory.HIGHLIGHT) {
                    highlightSegment = segment;
                    return;
                }
            }
        }
        highlightSegment = null;
    }

    static void addUnsubmittedSegment(SponsorSegment segment) {
        previewSegment = Objects.requireNonNull(segment);
        scheduledUpcomingSegment = null;
        if (segments == null) {
            segments = new SponsorSegment[1];
        } else {
            segments = Arrays.copyOf(segments, segments.length + 1);
        }
        segments[segments.length - 1] = segment;
        setSegments(segments);
    }

    static void removeUnsubmittedSegments() {
        if (scheduledUpcomingSegment == previewSegment) scheduledUpcomingSegment = null;
        previewSegment = null;
        if (segments == null || segments.length == 0) {
            return;
        }

        List<SponsorSegment> replacement = new ArrayList<>();
        for (SponsorSegment segment : segments) {
            if (segment.category != SegmentCategory.UNSUBMITTED) {
                replacement.add(segment);
            }
        }
        if (replacement.size() != segments.length) {
            setSegments(replacement.toArray(new SponsorSegment[0]));
        }
    }

    public static boolean videoHasSegments() {
        return segments != null && segments.length > 0;
    }

    /**
     * Clear all data.
     */
    public static void clearData() {
        videoId = "";
        ShortsSponsorBlockController.clear();
        segments = null;
        previewSegment = null;
        highlightSegment = null;
        highlightSegmentInitialShowEndTime = 0;
        timeWithoutSegments = null;
        segmentCurrentlyPlaying = null;
        scheduledUpcomingSegment = null;
        scheduledHideSegment = null;
        skipSegmentButtonEndTime = 0;
        toastSegmentSkipped = null;
        toastNumberOfSegmentsSkipped = 0;
        undoAutoSkipRange = null;
        undoAutoSkipRangeToast = null;
        hiddenSkipSegmentsForCurrentVideoTime.clear();
    }

    /**
     * Injection point.
     * Initializes SponsorBlock when the video player starts playing a new video.
     */
    @Export
    public static void initialize() {
        try {
            Utils.verifyOnMainThread();
            SponsorBlockSettings.initialize();
            clearData();
            SponsorBlockViewController.hideAll();
            SponsorBlockUtils.clearUnsubmittedSegmentTimes();
            Logger.printDebug(() -> "Initialized SponsorBlock");
        } catch (Exception ex) {
            Logger.printException(() -> "initialize failure", ex);
        }
    }

    /**
     * Injection point.
     */
    @Export
    public static void newVideoStarted(@NonNull String newlyLoadedChannelId, @NonNull String newlyLoadedChannelName,
                                       @NonNull String newlyLoadedVideoId, @NonNull String newlyLoadedVideoTitle,
                                       final long newlyLoadedVideoLength, boolean newlyLoadedLiveStreamValue) {
        try {
            if (Objects.equals(videoId, newlyLoadedVideoId)) {
                return;
            }
            clearData();
            Utils.runOnMainThreadNowOrLater(SponsorBlockViewController::hideAll);
            if (!SbSettings.sbEnabled.getValue()) {
                return;
            }
            if (!Utils.isNetworkConnected() && !SponsorBlockOfflineStorage.hasSavedSegments(newlyLoadedVideoId)) {
                Logger.printDebug(() -> "Network not connected, ignoring video");
                return;
            }

            videoId = newlyLoadedVideoId;
            Logger.printDebug(() -> "newVideoStarted: " + newlyLoadedVideoId);

            if (Whitelist.isChannelWhitelistedSponsorBlock(newlyLoadedChannelId)) {
                return;
            }

            Utils.runOnBackgroundThread(() -> {
                try {
                    executeDownloadSegments(newlyLoadedVideoId);
                } catch (Exception e) {
                    Logger.printException(() -> "Failed to download segments", e);
                }
            });
        } catch (Exception ex) {
            Logger.printException(() -> "setCurrentVideoId failure", ex);
        }
    }

    /**
     * ID of the last video opened.  Includes Shorts.
     *
     * @return The id of the video, or an empty string if no videos have been opened yet.
     */
    @NonNull
    public static String getVideoId() {
        return videoId;
    }

    /**
     * Length of the current video playing. Includes Shorts.
     *
     * @return The length of the video in milliseconds.
     * If the video is not yet loaded, or if the video is playing in the background with no video visible,
     * then this returns zero.
     * The value is read from {@link VideoInformation} because YouTube may publish the final duration
     * after the early video-start callback.
     */
    public static long getVideoLength() {
        return VideoInformation.getVideoLength();
    }

    /**
     * Must be called off main thread.
     */
    static void executeDownloadSegments(String newlyLoadedVideoId) {
        Objects.requireNonNull(newlyLoadedVideoId);
        Utils.verifyOffMainThread();

        SponsorSegment[] segments;
        if (Utils.isNetworkConnected()) {
            segments = SBRequester.getSegments(newlyLoadedVideoId);
            // Keep the saved segments of downloaded videos up to date.
            if (segments.length > 0 && SponsorBlockOfflineStorage.hasSavedSegments(newlyLoadedVideoId)) {
                SponsorBlockOfflineStorage.saveSegments(newlyLoadedVideoId, segments);
            }
        } else {
            segments = SponsorBlockOfflineStorage.loadSegments(newlyLoadedVideoId);
        }

        Utils.runOnMainThread(() -> {
            if (!newlyLoadedVideoId.equals(videoId)) {
                // user changed videos before get segments network call could complete
                Logger.printDebug(() -> "Ignoring segments for prior video: " + newlyLoadedVideoId);
                return;
            }
            // A server response may arrive after the user started a local preview.
            setSegments(segments);
            if (previewSegment != null) {
                addUnsubmittedSegment(previewSegment);
                return;
            }

            final long videoTime = VideoInformation.getVideoTime();
            if (highlightSegment != null) {
                // If the current video time is before the highlight.
                final long timeUntilHighlight = highlightSegment.start - videoTime;
                if (timeUntilHighlight > 0) {
                    if (highlightSegment.shouldAutoSkip() && !LoopSegmentButton.isSegmentActive()) {
                        skipSegment(highlightSegment, false);
                        return;
                    }
                    highlightSegmentInitialShowEndTime = System.currentTimeMillis() + Math.min(
                            (long) (timeUntilHighlight / VideoInformation.getPlaybackSpeed()),
                            getSkipButtonDuration());
                }
            }

            // check for any skips now, instead of waiting for the next update to setVideoTime()
            setVideoTime(videoTime);
        });
    }

    /**
     * Injection point.
     * Updates SponsorBlock every 100ms.
     * When changing videos, this is first called with value 0 and then the video is changed.
     */
    @Export
    public static void setVideoTime(long millis) {
        try {
            if (!SbSettings.sbEnabled.getValue()
                    || (PlayerType.getCurrent().isNoneOrHidden() && !RootView.isShortsActive())
                    || segments == null || segments.length == 0
                    || isAdProgressTextVisible()
                    || LoopSegmentButton.isSegmentActive()) {
                if (LoopSegmentButton.isSegmentActive()) {
                    SponsorBlockViewController.hideAll();
                }
                return;
            }
            Logger.printDebug(() -> "setVideoTime: " + getFormattedTimeStamp(millis));

            updateHiddenSegments(millis);

            final float playbackSpeed = VideoInformation.getPlaybackSpeed();
            // Amount of time to look ahead for the next segment,
            // and the threshold to determine if a scheduled show/hide is at the correct video time when it's run.
            //
            // This value must be greater than the largest time between calls to this method (1000ms),
            // and must be adjusted for the video speed.
            //
            // To debug the stale skip logic, set this to a very large value (5000 or more)
            // then try manually seeking just before playback reaches a segment skip.
            final long speedAdjustedTimeThreshold = (long) (playbackSpeed * 1000);
            final long startTimerLookAheadThreshold = millis + speedAdjustedTimeThreshold;

            SponsorSegment foundSegmentCurrentlyPlaying = null;
            SponsorSegment foundUpcomingSegment = null;

            for (final SponsorSegment segment : segments) {
                if (segment.category.behaviour == CategoryBehaviour.SHOW_IN_SEEKBAR
                        || segment.category.behaviour == CategoryBehaviour.IGNORE
                        || segment.category == SegmentCategory.HIGHLIGHT) {
                    continue;
                }
                if (segment.end <= millis) {
                    continue; // Past this segment.
                }

                final boolean segmentShouldAutoSkip = shouldAutoSkipAndUndoSkipNotActive(segment, millis);

                if (segment.start <= millis) {
                    // We are in the segment!
                    if (segmentShouldAutoSkip) {
                        skipSegment(segment, false);
                        return; // Must return, as skipping causes a recursive call back into this method.
                    }

                    // First found segment, or it's an embedded segment and fully inside the outer segment.
                    if (foundSegmentCurrentlyPlaying == null || foundSegmentCurrentlyPlaying.containsSegment(segment)) {
                        // If the found segment is not currently displayed, then do not show if the segment is nearly over.
                        // This check prevents the skip button text from rapidly changing when multiple segments end at nearly the same time.
                        // Also prevents showing the skip button if user seeks into the last 800ms of the segment.
                        final long minMillisOfSegmentRemainingThreshold = 800;
                        if (segmentCurrentlyPlaying == segment
                                || !segment.endIsNear(millis, minMillisOfSegmentRemainingThreshold)) {
                            foundSegmentCurrentlyPlaying = segment;
                        } else {
                            Logger.printDebug(() -> "Ignoring segment that ends very soon: " + segment);
                        }
                    }
                    // Keep iterating and looking. There may be an upcoming autoskip,
                    // or there may be another smaller segment nested inside this segment.
                    continue;
                }

                // Segment is upcoming.
                if (startTimerLookAheadThreshold < segment.start) {
                    // Segment is not close enough to schedule, and no segments after this are of interest.
                    break;
                }
                if (segmentShouldAutoSkip) {
                    foundUpcomingSegment = segment;
                    break; // Must stop here.
                }

                // Upcoming manual skip.

                // Do not schedule upcoming segment, if it is not fully contained inside the current segment.
                if ((foundSegmentCurrentlyPlaying == null || foundSegmentCurrentlyPlaying.containsSegment(segment))
                        // Use the most inner upcoming segment.
                        && (foundUpcomingSegment == null || foundUpcomingSegment.containsSegment(segment))) {

                    // Only schedule, if the segment start time is not near the end time of the current segment.
                    // This check is needed to prevent scheduled hide and show from clashing with each other.
                    // Instead, the upcoming segment will be handled when the current segment scheduled hide calls back into this method.
                    final long minTimeBetweenStartEndOfSegments = 1000;
                    if (foundSegmentCurrentlyPlaying == null
                            || !foundSegmentCurrentlyPlaying.endIsNear(segment.start, minTimeBetweenStartEndOfSegments)) {
                        foundUpcomingSegment = segment;
                    } else {
                        Logger.printDebug(() -> "Not scheduling segment (start time is near end of current segment): " + segment);
                    }
                }
            }

            if (highlightSegment != null) {
                if (millis < getSkipButtonDuration() || (highlightSegmentInitialShowEndTime != 0
                        && System.currentTimeMillis() < highlightSegmentInitialShowEndTime)) {
                    SponsorBlockViewController.showSkipHighlightButton(highlightSegment);
                } else {
                    highlightSegmentInitialShowEndTime = 0;
                    SponsorBlockViewController.hideSkipHighlightButton();
                }
            }

            if (segmentCurrentlyPlaying != foundSegmentCurrentlyPlaying) {
                setSegmentCurrentlyPlaying(foundSegmentCurrentlyPlaying);
            } else if (foundSegmentCurrentlyPlaying != null
                    && skipSegmentButtonEndTime != 0
                    && skipSegmentButtonEndTime <= System.currentTimeMillis()) {
                Logger.printDebug(() -> "Auto hiding skip button for segment: " + segmentCurrentlyPlaying);
                skipSegmentButtonEndTime = 0;
                hiddenSkipSegmentsForCurrentVideoTime.add(foundSegmentCurrentlyPlaying);
                SponsorBlockViewController.hideSkipSegmentButton();
            }

            // Schedule a hide, but only if the segment end is near.
            final SponsorSegment segmentToHide = (foundSegmentCurrentlyPlaying != null &&
                    foundSegmentCurrentlyPlaying.endIsNear(millis, speedAdjustedTimeThreshold))
                    ? foundSegmentCurrentlyPlaying
                    : null;

            if (scheduledHideSegment != segmentToHide) {
                if (segmentToHide == null) {
                    Logger.printDebug(() -> "Clearing scheduled hide: " + scheduledHideSegment);
                    scheduledHideSegment = null;
                } else {
                    scheduledHideSegment = segmentToHide;
                    Logger.printDebug(() -> "Scheduling hide segment: " + segmentToHide + " playbackSpeed: " + playbackSpeed);
                    final long delayUntilHide = (long) ((segmentToHide.end - millis) / playbackSpeed);
                    Utils.runOnMainThreadDelayed(() -> {
                        if (scheduledHideSegment != segmentToHide) {
                            Logger.printDebug(() -> "Ignoring old scheduled hide segment: " + segmentToHide);
                            return;
                        }
                        scheduledHideSegment = null;
                        if (VideoState.getCurrent() != VideoState.PLAYING) {
                            Logger.printDebug(() -> "Ignoring scheduled hide segment as video is paused: " + segmentToHide);
                            return;
                        }

                        final long videoTime = VideoInformation.getVideoTime();
                        if (!segmentToHide.endIsNear(videoTime, speedAdjustedTimeThreshold)) {
                            // Current video time is not what's expected. User paused playback.
                            Logger.printDebug(() -> "Ignoring outdated scheduled hide: " + segmentToHide
                                    + " videoInformation time: " + videoTime);
                            return;
                        }
                        Logger.printDebug(() -> "Running scheduled hide segment: " + segmentToHide);
                        // Need more than just hide the skip button, as this may have been an embedded segment
                        // Instead call back into setVideoTime to check everything again.
                        // Should not use VideoInformation time as it is less accurate,
                        // but this scheduled handler was scheduled precisely so we can just use the segment end time.
                        setSegmentCurrentlyPlaying(null);
                        setVideoTime(segmentToHide.end);
                    }, delayUntilHide);
                }
            }

            if (scheduledUpcomingSegment != foundUpcomingSegment) {
                if (foundUpcomingSegment == null) {
                    Logger.printDebug(() -> "Clearing scheduled segment: " + scheduledUpcomingSegment);
                    scheduledUpcomingSegment = null;
                } else {
                    scheduledUpcomingSegment = foundUpcomingSegment;
                    final SponsorSegment segmentToSkip = foundUpcomingSegment;

                    Logger.printDebug(() -> "Scheduling segment: " + segmentToSkip + " playbackSpeed: " + playbackSpeed);
                    final long delayUntilSkip = (long) ((segmentToSkip.start - millis) / playbackSpeed);
                    Utils.runOnMainThreadDelayed(() -> {
                        if (scheduledUpcomingSegment != segmentToSkip) {
                            Logger.printDebug(() -> "Ignoring old scheduled segment: " + segmentToSkip);
                            return;
                        }
                        scheduledUpcomingSegment = null;
                        if (VideoState.getCurrent() != VideoState.PLAYING) {
                            Logger.printDebug(() -> "Ignoring scheduled hide segment as video is paused: " + segmentToSkip);
                            return;
                        }

                        final long videoTime = VideoInformation.getVideoTime();
                        if (!segmentToSkip.startIsNear(videoTime, speedAdjustedTimeThreshold)) {
                            // Current video time is not what's expected. User paused playback.
                            Logger.printDebug(() -> "Ignoring outdated scheduled segment: " + segmentToSkip
                                    + " videoInformation time: " + videoTime);
                            return;
                        }
                        if (shouldAutoSkipAndUndoSkipNotActive(segmentToSkip, videoTime)) {
                            Logger.printDebug(() -> "Running scheduled skip segment: " + segmentToSkip);
                            skipSegment(segmentToSkip, false);
                        } else {
                            Logger.printDebug(() -> "Running scheduled show segment: " + segmentToSkip);
                            setSegmentCurrentlyPlaying(segmentToSkip);
                        }
                    }, delayUntilSkip);
                }
            }

            // Clear undo range if video time is outside the segment. Must check last.
            if (undoAutoSkipRange != null && !undoAutoSkipRange.contains(millis)) {
                Logger.printDebug(() -> "Clearing undo range as current time is now outside range: " + undoAutoSkipRange);
                undoAutoSkipRange = null;
            }
        } catch (Exception e) {
            Logger.printException(() -> "setVideoTime failure", e);
        }
    }

    /**
     * Removes all previously hidden segments that are no longer contained in the given video time.
     */
    private static void updateHiddenSegments(long currentVideoTime) {
        // If you want to maintain compatibility with RVX Android 6, use Iterator.
        hiddenSkipSegmentsForCurrentVideoTime.removeIf(segment -> {
            if (!segment.containsTime(currentVideoTime)) {
                Logger.printDebug(() -> "Resetting hide skip button: " + segment);
                return true;
            }
            return false;
        });
    }

    private static void setSegmentCurrentlyPlaying(@Nullable SponsorSegment segment) {
        if (segment == null) {
            if (segmentCurrentlyPlaying != null) {
                Logger.printDebug(() -> "Hiding segment: " + segmentCurrentlyPlaying);
            }
            segmentCurrentlyPlaying = null;
            skipSegmentButtonEndTime = 0;
            SponsorBlockViewController.hideSkipSegmentButton();
            return;
        }

        segmentCurrentlyPlaying = segment;
        skipSegmentButtonEndTime = 0;

        if (SbSettings.sbAutoHideSkipButton.getValue()) {
            if (hiddenSkipSegmentsForCurrentVideoTime.contains(segment)) {
                // Playback exited a nested segment and the outer segment skip button was previously hidden.
                Logger.printDebug(() -> "Ignoring previously auto-hidden segment: " + segment);
                SponsorBlockViewController.hideSkipSegmentButton();
                return;
            }
            skipSegmentButtonEndTime = System.currentTimeMillis() + getSkipButtonDuration();
        }
        Logger.printDebug(() -> "Showing segment: " + segment);
        SponsorBlockViewController.showSkipSegmentButton(segment);
    }

    /**
     * Injection point.
     */
    @Export
    public static void setVisibility(boolean visible, boolean animated) {
        onPlayerControlsVisibilityChanged(visible, false);
    }

    /**
     * Injection point.
     */
    @Export
    public static void setVisibilityImmediate(boolean visible) {
        onPlayerControlsVisibilityChanged(visible, true);
    }

    /**
     * Injection point.
     */
    @Export
    public static void setVisibilityNegatedImmediate() {
        if (PlayerControlsVisibility.getCurrent() == PlayerControlsVisibility.PLAYER_CONTROLS_VISIBILITY_HIDDEN)
            onPlayerControlsVisibilityChanged(false, true);
    }

    /**
     * Handles changes in player control visibility and manages the skip segment button accordingly.
     *
     * <p>This method is called whenever the visibility state of the player controls changes.
     * If auto-hide is enabled and there is a currently playing sponsor segment, it will show
     * the skip segment button when the controls are visible and schedule recursive checks
     * to hide the button after a defined duration.</p>
     *
     * @param visible   if true, player controls are visible (The user touched the player when the player controls were invisible)
     * @param immediate if true, player controls are invisible (The user touched the player when the player controls were visible)
     */
    private static void onPlayerControlsVisibilityChanged(boolean visible, boolean immediate) {
        if (!SbSettings.sbEnabled.getValue()
                || !SbSettings.sbAutoHideSkipButton.getValue()
                || segmentCurrentlyPlaying == null
                || isAdProgressTextVisible()
                // When the player button appears after the skip button is hidden
                || !hiddenSkipSegmentsForCurrentVideoTime.contains(segmentCurrentlyPlaying)) {
            return;
        }

        if (visible) {
            SponsorBlockViewController.showSkipSegmentButton(segmentCurrentlyPlaying);
            skipSegmentButtonEndTime = System.currentTimeMillis() + 2000; // Player buttons are hidden after 2000ms
            checkPlayerControlsVisibilityRecursive(segmentCurrentlyPlaying);
        } else if (immediate) {
            // Hide the skip segment button and reset the end time
            skipSegmentButtonEndTime = 0;
            SponsorBlockViewController.hideSkipSegmentButton();
        }
    }

    /**
     * Recursively checks whether the skip segment button should remain visible or be hidden.
     *
     * <p>This method continues checking at a fixed interval (500 milliseconds) if the button
     * should be hidden. The recursion stops if the current segment changes or the duration
     * to show the button has expired.</p>
     *
     * @param segment the sponsor segment associated with the current check
     */
    private static void checkPlayerControlsVisibilityRecursive(SponsorSegment segment) {
        if (skipSegmentButtonEndTime == 0
                // Stop recursion if the current segment has changed
                || segment != segmentCurrentlyPlaying) {
            return;
        }

        // Continue recursion if the button's visibility duration has not expired
        if (skipSegmentButtonEndTime > System.currentTimeMillis()) {
            Utils.runOnMainThreadDelayed(() -> checkPlayerControlsVisibilityRecursive(segment), 500);
        } else {
            // Hide the skip segment button and reset the end time
            skipSegmentButtonEndTime = 0;
            hiddenSkipSegmentsForCurrentVideoTime.add(segment);
            SponsorBlockViewController.hideSkipSegmentButton();
        }
    }

    private static void skipSegment(SponsorSegment segmentToSkip, boolean userManuallySkipped) {
        try {
            if (LoopSegmentButton.isSegmentActive()
                    || (RootView.isShortsActive() && !ShortsSponsorBlockController.canSeek())) {
                return;
            }
            SponsorBlockViewController.hideSkipHighlightButton();
            SponsorBlockViewController.hideSkipSegmentButton();

            final long now = System.currentTimeMillis();
            if (lastSegmentSkipped == segmentToSkip) {
                // If trying to seek to end of the video, YouTube can seek just before of the actual end.
                // (especially if the video does not end on a whole second boundary).
                // This causes additional segment skip attempts, even though it cannot seek any closer to the desired time.
                // Check for and ignore repeated skip attempts of the same segment over a small time period.
                final long minTimeBetweenSkippingSameSegment = Math.max(500, (long) (500 / VideoInformation.getPlaybackSpeed()));
                if (now - lastSegmentSkippedTime < minTimeBetweenSkippingSameSegment) {
                    Logger.printDebug(() -> "Ignoring skip segment request (already skipped as close as possible): " + segmentToSkip);
                    return;
                }
            }

            Logger.printDebug(() -> "Skipping segment: " + segmentToSkip + " videoState: " + VideoState.getCurrent());
            lastSegmentSkipped = segmentToSkip;
            lastSegmentSkippedTime = now;
            setSegmentCurrentlyPlaying(null);
            scheduledHideSegment = null;
            scheduledUpcomingSegment = null;
            if (segmentToSkip == highlightSegment) {
                highlightSegmentInitialShowEndTime = 0;
            }

            // Set or update undo skip range.
            Range<Long> range = segmentToSkip.getUndoRange();
            if (undoAutoSkipRange == null) {
                Logger.printDebug(() -> "Setting new undo range to: " + range);
                undoAutoSkipRange = range;
            } else {
                Range<Long> extendedRange = undoAutoSkipRange.extend(range);
                Logger.printDebug(() -> "Extending undo range from: " + undoAutoSkipRange +
                        " to: " + extendedRange);
                undoAutoSkipRange = extendedRange;
            }
            undoAutoSkipRangeToast = undoAutoSkipRange;

            // If the seek is successful, then the seek causes a recursive call back into this class.
            final boolean seekSuccessful = seekTo(segmentToSkip.end);
            if (!seekSuccessful) {
                // Can happen when switching videos and is normal.
                Logger.printDebug(() -> "Could not skip segment (seek unsuccessful): " + segmentToSkip);
                return;
            }

            if (!userManuallySkipped) {
                // Check for any smaller embedded segments, and count those as auto-skipped.
                final boolean showSkipToast = SbSettings.sbToastOnSkip.getValue();
                for (SponsorSegment otherSegment : Objects.requireNonNull(segments)) {
                    if (otherSegment.end <= segmentToSkip.start) {
                        // Other segment does not overlap, and is before this skipped segment.
                        // This situation can only happen if a video is opened and adjusted to
                        // a later time in the video where earlier auto skip segments
                        // have not been encountered yet.
                        continue;
                    }
                    if (segmentToSkip.end <= otherSegment.start) {
                        break; // No other segments can be contained.
                    }

                    if (otherSegment == segmentToSkip ||
                            (otherSegment.category != SegmentCategory.HIGHLIGHT && segmentToSkip.containsSegment(otherSegment))) {
                        otherSegment.didAutoSkipped = true;
                        if (showSkipToast) {
                            showSkippedSegmentToast(otherSegment);
                        }
                    }
                }
            }

            if (segmentToSkip.category == SegmentCategory.UNSUBMITTED) {
                removeUnsubmittedSegments();
                SponsorBlockUtils.setNewSponsorSegmentPreviewed();
            } else if (VideoState.getCurrent() != VideoState.PAUSED) {
                SponsorBlockUtils.sendViewRequestAsync(segmentToSkip);
            }
        } catch (Exception ex) {
            Logger.printException(() -> "skipSegment failure", ex);
        }
    }

    /**
     * Checks if the segment should be auto-skipped _and_ if undo autoskip is not active.
     */
    private static boolean shouldAutoSkipAndUndoSkipNotActive(SponsorSegment segment, long currentVideoTime) {
        // An existing sponsor segment can cover both the lead-in and the entire
        // preview. Do not jump over the draft before it can be evaluated.
        if (previewSegment != null && currentVideoTime >= previewSegment.start - 2000
                && currentVideoTime < previewSegment.end) {
            return segment == previewSegment;
        }
        if (!segment.shouldAutoSkip()) {
            return false;
        }
        if (segment.category.behaviour == CategoryBehaviour.SKIP_AUTOMATICALLY) {
            return true;
        }
        return undoAutoSkipRange == null || !undoAutoSkipRange.contains(currentVideoTime);
    }

    private static void showSkippedSegmentToast(SponsorSegment segment) {
        Utils.verifyOnMainThread();
        toastSegmentSkipped = segment;
        if (toastNumberOfSegmentsSkipped++ > 0) {
            return; // Toast is already scheduled.
        }

        // Maximum time between skips to be considered skipping multiple segments.
        final long delayToToastMilliseconds = 250;
        Utils.runOnMainThreadDelayed(() -> {
            try {
                // Do not show a toast if the user is scrubbing thru a paused video.
                // Cannot do this video state check in setTime or before calling this method,
                // as the video state may not be up to date. So instead, only ignore the toast
                // just before it's about to show since the video state is up to date.
                if (VideoState.getCurrent() == VideoState.PAUSED) {
                    Logger.printDebug(() -> "Ignoring scheduled toast as video state is paused");
                    return;
                }

                if (PlayerType.getCurrent() == PlayerType.WATCH_WHILE_PICTURE_IN_PICTURE) {
                    Logger.printDebug(() -> "Not showing autoskip toast as playback is PiP");
                    return;
                }

                if (toastSegmentSkipped == null || undoAutoSkipRangeToast == null) {
                    // Video was changed immediately after skipping segment.
                    Logger.printDebug(() -> "Ignoring old scheduled show toast");
                    return;
                }
                String message = toastNumberOfSegmentsSkipped == 1
                        ? toastSegmentSkipped.getSkippedToastText()
                        : YouTubeSettingsStrings.INSTANCE.getRevancedSbSkippedMultipleSegments();

                showAutoSkipToast(message, undoAutoSkipRangeToast);
            } finally {
                toastNumberOfSegmentsSkipped = 0;
                toastSegmentSkipped = null;
            }
        }, delayToToastMilliseconds);
    }

    private static void showAutoSkipToast(String messageToToast, Range<Long> rangeToUndo) {
        Objects.requireNonNull(messageToToast);
        Utils.verifyOnMainThread();

        Context currentContext = RootView.isShortsActive()
                ? ShortsSponsorBlockController.getPlayerContext()
                : SponsorBlockViewController.getOverLaysViewGroupContext();
        if (currentContext == null) {
            // The player overlay is not initialized for feed autoplay.
            return;
        }

        Logger.printDebug(() -> "Showing toast: " + messageToToast);

        Dialog dialog = new Dialog(currentContext);
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE);
        // Do not dismiss dialog if tapped outside the dialog bounds.
        dialog.setCanceledOnTouchOutside(false);

        LinearLayout mainLayout = new LinearLayout(currentContext);
        mainLayout.setOrientation(LinearLayout.VERTICAL);
        final int dip8 = dipToPixels(8);
        final int dip16 = dipToPixels(16);
        mainLayout.setPadding(dip16, dip8, dip16, dip8);
        mainLayout.setGravity(Gravity.CENTER);
        mainLayout.setMinimumHeight(dipToPixels(48));

        ShapeDrawable background = new ShapeDrawable(new RoundRectShape(
                Utils.createCornerRadii(20), null, null));
        background.getPaint().setColor(ThemeUtils.getDialogBackgroundColor());
        mainLayout.setBackground(background);

        TextView textView = new TextView(currentContext);
        textView.setText(messageToToast);
        textView.setTextSize(14);
        textView.setTextColor(ThemeUtils.getAppForegroundColor());
        textView.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams textParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
        );
        textParams.gravity = Gravity.CENTER;
        textView.setLayoutParams(textParams);
        mainLayout.addView(textView);
        mainLayout.setAlpha(0.8f); // Opacity for the entire dialog.

        final int fadeDurationFast = ResourceUtils.getInteger("fade_duration_fast");
        Animation fadeIn = ResourceUtils.getAnimation("fade_in");
        Animation fadeOut = ResourceUtils.getAnimation("fade_out");
        if (fadeIn != null && fadeOut != null) {
            fadeIn.setDuration(fadeDurationFast);
            fadeOut.setDuration(fadeDurationFast);
            fadeOut.setAnimationListener(new Animation.AnimationListener() {
                public void onAnimationStart(Animation animation) {
                }

                public void onAnimationEnd(Animation animation) {
                    if (dialog.isShowing()) {
                        dialog.dismiss();
                    }
                }

                public void onAnimationRepeat(Animation animation) {
                }
            });
        }

        mainLayout.setOnClickListener(v -> {
            try {
                Logger.printDebug(() -> "Undoing autoskip using range: " + rangeToUndo);
                // Restore undo autoskip range since it's already cleared by now.
                undoAutoSkipRange = rangeToUndo;
                seekTo(rangeToUndo.getLower());

                mainLayout.startAnimation(fadeOut);
            } catch (Exception ex) {
                Logger.printException(() -> "showToastShortWithTapAction setOnClickListener failure", ex);
                dialog.dismiss();
            }
        });
        mainLayout.setClickable(true);
        dialog.setContentView(mainLayout);

        Window window = dialog.getWindow();
        if (window != null) {
            window.setWindowAnimations(0); // Remove window animations and use custom fade animation.
            window.addFlags(WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL);
            window.addFlags(WindowManager.LayoutParams.FLAG_WATCH_OUTSIDE_TOUCH);

            Utils.setDialogWindowParameters(window, Gravity.BOTTOM, 72, 60, true);
        }

        if (dismissUndoToast()) {
            Logger.printDebug(() -> "Dismissed previous skip toast that was still on screen");
        }
        toastDialogRef = new WeakReference<>(dialog);

        mainLayout.startAnimation(fadeIn);
        dialog.show();

        // Fade out and dismiss the dialog if the user does not undo the skip.
        Utils.runOnMainThreadDelayed(() -> {
            if (dialog.isShowing()) {
                mainLayout.startAnimation(fadeOut);
            }
        }, getToastDuration());
    }

    /**
     * @param segment can be either a highlight or a regular manual skip segment.
     */
    public static void onSkipSegmentClicked(SponsorSegment segment) {
        try {
            if (segment != highlightSegment && segment != segmentCurrentlyPlaying) {
                Logger.printException(() -> "error: segment not available to skip"); // Should never happen.
                SponsorBlockViewController.hideSkipSegmentButton();
                SponsorBlockViewController.hideSkipHighlightButton();
                return;
            }
            skipSegment(segment, true);
        } catch (Exception ex) {
            Logger.printException(() -> "onSkipSegmentClicked failure", ex);
        }
    }

    /**
     * Injection point
     */
    @Export
    public static void setSponsorBarRect(Object self) {
        if (SbSettings.sbEnabled.getValue()) {
            try {
                Rect rect = Objects.requireNonNull(SeekbarFields.sponsorBarRect(self));
                setSponsorBarAbsoluteLeft(rect);
                setSponsorBarAbsoluteRight(rect);
            } catch (Exception ex) {
                Logger.printException(() -> "setSponsorBarRect failure", ex);
            }
        }
    }

    private static void setSponsorBarAbsoluteLeft(Rect rect) {
        final int left = rect.left;
        if (sponsorBarAbsoluteLeft != left) {
            sponsorBarAbsoluteLeft = left;
        }
    }

    private static void setSponsorBarAbsoluteRight(Rect rect) {
        final int right = rect.right;
        if (sponsorAbsoluteBarRight != right) {
            sponsorAbsoluteBarRight = right;
        }
    }

    /**
     * Injection point
     */
    @Export
    public static void setSponsorBarThickness(int thickness) {
        if (SbSettings.sbEnabled.getValue() && sponsorBarThickness != thickness) {
            sponsorBarThickness = thickness;
        }
    }

    /**
     * Injection point.
     */
    @Export
    public static String appendTimeWithoutSegments(String totalTime) {
        try {
            if (SbSettings.sbEnabled.getValue() && SbSettings.sbVideoLengthWithoutSegments.getValue()
                    && !StringUtils.isAnyEmpty(totalTime, timeWithoutSegments)
                    && !isAdProgressTextVisible()) {
                // Force LTR layout, to match the same LTR video time/length layout YouTube uses for all languages
                return "\u202D" + totalTime + timeWithoutSegments; // u202D = left to right override
            }
        } catch (Exception ex) {
            Logger.printException(() -> "appendTimeWithoutSegments failure", ex);
        }

        return totalTime;
    }

    @SuppressLint("DefaultLocale")
    private static void calculateTimeWithoutSegments() {
        final long videoLength = getVideoLength();
        if (!SbSettings.sbVideoLengthWithoutSegments.getValue() || videoLength <= 0
                || segments == null || segments.length == 0) {
            timeWithoutSegments = null;
            return;
        }

        boolean foundNonhighlightSegments = false;
        long timeWithoutSegmentsValue = videoLength;

        for (int i = 0, length = segments.length; i < length; i++) {
            SponsorSegment segment = segments[i];
            if (segment.category == SegmentCategory.HIGHLIGHT) {
                continue;
            }
            foundNonhighlightSegments = true;
            long start = segment.start;
            final long end = segment.end;
            // To prevent nested segments from incorrectly counting additional time,
            // check if the segment overlaps any earlier segments.
            for (int j = 0; j < i; j++) {
                start = Math.max(start, segments[j].end);
            }
            if (start < end) {
                timeWithoutSegmentsValue -= (end - start);
            }
        }

        if (!foundNonhighlightSegments) {
            timeWithoutSegments = null;
            return;
        }

        final long hours = timeWithoutSegmentsValue / 3600000;
        final long minutes = (timeWithoutSegmentsValue / 60000) % 60;
        final long seconds = (timeWithoutSegmentsValue / 1000) % 60;
        if (hours > 0) {
            timeWithoutSegments = String.format(Locale.ENGLISH, "\u2009(%d:%02d:%02d)", hours, minutes, seconds);
        } else {
            timeWithoutSegments = String.format(Locale.ENGLISH, "\u2009(%d:%02d)", minutes, seconds);
        }
    }

    /** Shorts must seek through their active timebar instead of a preloaded player controller. */
    private static boolean seekTo(long time) {
        return RootView.isShortsActive()
                ? ShortsSponsorBlockController.seekTo(time)
                : VideoInformation.seekTo(time, getVideoLength());
    }

    /**
     * Injection point.
     */
    @Export
    public static void drawSponsorTimeBars(final Canvas canvas, final float posY) {
        try {
            final long videoLength = getVideoLength();
            if (!SbSettings.sbEnabled.getValue()
                    || RootView.isShortsActive()
                    || segments == null
                    || videoLength <= 0
                    || isAdProgressTextVisible()) {
                return;
            }

            final int thicknessDiv2 = sponsorBarThickness / 2; // rounds down
            final float top = posY - (sponsorBarThickness - thicknessDiv2);
            final float bottom = posY + thicknessDiv2;
            drawTimeBars(canvas, sponsorBarAbsoluteLeft, top, sponsorAbsoluteBarRight, bottom, videoLength);
        } catch (Exception ex) {
            Logger.printException(() -> "drawSponsorTimeBars failure", ex);
        }
    }

    /** Draws Shorts even when YouTube suppresses the thumb or uses a custom playhead bitmap. */
    @Export
    public static void drawShortsTimeBars(View view, Canvas canvas, Rect bar) {
        long duration = getVideoLength();
        if (!ShortsSponsorBlockController.isCurrentSeekbar(view)
                || !SbSettings.sbEnabled.getValue() || segments == null
                || duration <= 0 || bar.isEmpty() || isAdProgressTextVisible()) {
            return;
        }
        drawTimeBars(canvas, bar.left, bar.top, bar.right, bar.bottom, duration);
    }

    private static void drawTimeBars(Canvas canvas, float leftPadding, float top,
                                     float barRight, float bottom, long duration) {
        final float videoMillisecondsToPixels = (barRight - leftPadding) / duration;
        assert segments != null;
        for (SponsorSegment segment : segments) {
            final float left = leftPadding + segment.start * videoMillisecondsToPixels;
            final float right = segment.category == SegmentCategory.HIGHLIGHT
                    ? left + HIGHLIGHT_SEGMENT_DRAW_BAR_WIDTH
                    : leftPadding + segment.end * videoMillisecondsToPixels;
            canvas.drawRect(Math.max(leftPadding, left), top, Math.min(barRight, right), bottom, segment.category.paint);
        }
    }
}
