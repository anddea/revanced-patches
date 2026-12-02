package app.morphe.extension.youtube.patches.video;

import app.morphe.extension.youtube.settings.YouTubeSettingsStrings;
import app.morphe.extension.youtube.settings.VideoPlaybackSpeedSettings;
import static app.morphe.extension.shared.utils.ResourceUtils.getString;

import android.content.Context;
import android.support.v7.widget.RecyclerView;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;

import org.apache.commons.lang3.ArrayUtils;

import java.util.Arrays;

import app.morphe.extension.shared.utils.Logger;
import app.morphe.extension.shared.utils.Utils;
import app.morphe.extension.youtube.patches.components.PlaybackSpeedMenuFilter;
import app.morphe.extension.youtube.utils.VideoUtils;
import app.reseam.runtime.Export;

@SuppressWarnings("unused")
public class CustomPlaybackSpeedPatch {

    public enum PlaybackSpeedMenuType {
        YOUTUBE_LEGACY,
        CUSTOM_NO_THEME,
        CUSTOM_LEGACY,
        CUSTOM_MODERN,
    }

    /**
     * Maximum playback speed, inclusive.  Custom speeds must be this or less.
     * <p>
     * Going over 8x does not increase the actual playback speed any higher,
     * and the UI selector starts flickering and acting weird.
     * Over 10x and the speeds show up out of order in the UI selector.
     */
    public static final float PLAYBACK_SPEED_MAXIMUM = 8;

    /**
     * How much +/- speed adjustment buttons change the current speed.
     */
    public static final double SPEED_ADJUSTMENT_CHANGE = 0.05;

    /**
     * Custom playback speeds.
     */
    private static float[] customPlaybackSpeeds;
    private static final float[] playbackSpeeds = {0.25f, 1.0f, 1.25f, 1.5f, 2.0f};

    private static final String[] defaultSpeedEntries;
    private static final String[] defaultSpeedEntryValues;

    private static String[] customSpeedEntries;
    private static String[] customSpeedEntryValues;

    private static String[] playbackSpeedEntries;
    private static String[] playbackSpeedEntryValues;

    /**
     * The last time the old playback menu was forcefully called.
     */
    private static long lastTimeOldPlaybackMenuInvoked;

    static {
        defaultSpeedEntries = new String[]{getString("quality_auto"), "0.25x", "0.5x", "0.75x", YouTubeSettingsStrings.INSTANCE.getRevancedPlaybackSpeedNormal(), "1.25x", "1.5x", "1.75x", "2.0x"};
        defaultSpeedEntryValues = new String[]{"-2.0", "0.25", "0.5", "0.75", "1.0", "1.25", "1.5", "1.75", "2.0"};
        loadCustomSpeeds();
    }

    public static float[] getArray() {
        return getArray(playbackSpeeds);
    }

    /**
     * Injection point.
     */
    @Export
    public static float[] getArray(float[] original) {
        return isCustomPlaybackSpeedEnabled() ? customPlaybackSpeeds : original;
    }

    public static int getLength() {
        return getLength(playbackSpeeds.length);
    }

    /**
     * Injection point.
     */
    @Export
    public static int getLength(int original) {
        return isCustomPlaybackSpeedEnabled() ? customPlaybackSpeeds.length : original;
    }

    /**
     * Injection point.
     */
    @Export
    public static int getSize(int original) {
        return isCustomPlaybackSpeedEnabled() ? 0 : original;
    }

    public static float[] getPlaybackSpeeds() {
        return isCustomPlaybackSpeedEnabled()
                ? customPlaybackSpeeds
                : playbackSpeeds;
    }

    public static float getPlaybackSpeedMinimum() {
        return isCustomPlaybackSpeedEnabled()
                ? customPlaybackSpeeds[0]
                : 0.25f;
    }

    public static float getPlaybackSpeedMaximum() {
        return isCustomPlaybackSpeedEnabled()
                ? customPlaybackSpeeds[customPlaybackSpeeds.length - 1]
                : 2.0f;
    }

    public static String[] getEntries() {
        return isCustomPlaybackSpeedEnabled()
                ? customSpeedEntries
                : defaultSpeedEntries;
    }

    public static String[] getEntryValues() {
        return isCustomPlaybackSpeedEnabled()
                ? customSpeedEntryValues
                : defaultSpeedEntryValues;
    }

    public static String[] getTrimmedEntries() {
        if (playbackSpeedEntries == null) {
            final String[] playbackSpeedWithAutoEntries = getEntries();
            playbackSpeedEntries = Arrays.copyOfRange(playbackSpeedWithAutoEntries, 1, playbackSpeedWithAutoEntries.length);
        }

        return playbackSpeedEntries;
    }

    public static String[] getTrimmedEntryValues() {
        if (playbackSpeedEntryValues == null) {
            final String[] playbackSpeedWithAutoEntryValues = getEntryValues();
            playbackSpeedEntryValues = Arrays.copyOfRange(playbackSpeedWithAutoEntryValues, 1, playbackSpeedWithAutoEntryValues.length);
        }

        return playbackSpeedEntryValues;
    }

    private static void resetCustomSpeeds(@NonNull String toastMessage) {
        Utils.showToastLong(toastMessage);
        Utils.showToastShort(YouTubeSettingsStrings.INSTANCE.getRevancedResetToDefaultToast());
        VideoPlaybackSpeedSettings.customPlaybackSpeeds.reset();
    }

    private static void loadCustomSpeeds() {
        try {
            if (!VideoPlaybackSpeedSettings.enableCustomPlaybackSpeed.getValue()) {
                return;
            }

            String[] speedStrings = VideoPlaybackSpeedSettings.customPlaybackSpeeds.getValue().split("\\s+");
            Arrays.sort(speedStrings);
            if (speedStrings.length == 0) {
                throw new IllegalArgumentException();
            }
            customPlaybackSpeeds = new float[speedStrings.length];
            int i = 0;
            for (String speedString : speedStrings) {
                final float speedFloat = Float.parseFloat(speedString);
                if (speedFloat <= 0 || ArrayUtils.contains(customPlaybackSpeeds, speedFloat)) {
                    throw new IllegalArgumentException();
                }

                if (speedFloat > PLAYBACK_SPEED_MAXIMUM) {
                    resetCustomSpeeds(YouTubeSettingsStrings.INSTANCE.revancedCustomPlaybackSpeedsInvalid(String.valueOf(PLAYBACK_SPEED_MAXIMUM)));
                    loadCustomSpeeds();
                    return;
                }

                customPlaybackSpeeds[i] = speedFloat;
                i++;
            }

            if (customSpeedEntries != null) return;

            customSpeedEntries = new String[customPlaybackSpeeds.length + 1];
            customSpeedEntryValues = new String[customPlaybackSpeeds.length + 1];
            customSpeedEntries[0] = getString("quality_auto");
            customSpeedEntryValues[0] = "-2.0";

            i = 1;
            for (float speed : customPlaybackSpeeds) {
                String speedString = String.valueOf(speed);
                customSpeedEntries[i] = speed != 1.0f
                        ? speedString + "x"
                        : YouTubeSettingsStrings.INSTANCE.getRevancedPlaybackSpeedNormal();
                customSpeedEntryValues[i] = speedString;
                i++;
            }
        } catch (Exception ex) {
            Logger.printInfo(() -> "Parse error", ex);
            resetCustomSpeeds(YouTubeSettingsStrings.INSTANCE.getRevancedCustomPlaybackSpeedsParseException());
            loadCustomSpeeds();
        }
    }

    private static boolean isCustomPlaybackSpeedEnabled() {
        return VideoPlaybackSpeedSettings.enableCustomPlaybackSpeed.getValue() &&
                customPlaybackSpeeds != null &&
                customPlaybackSpeeds.length > 0;
    }

    /**
     * Injection point.
     */
    @Export
    public static void onFlyoutMenuCreate(RecyclerView recyclerView) {
        if (!VideoPlaybackSpeedSettings.enableCustomPlaybackSpeed.getValue()) {
            return;
        }

        recyclerView.getViewTreeObserver().addOnDrawListener(() -> {
            try {
                if (PlaybackSpeedMenuFilter.isOldPlaybackSpeedMenuVisible) {
                    if (hideLithoMenuAndShowOldSpeedMenu(recyclerView, 8)) {
                        PlaybackSpeedMenuFilter.isOldPlaybackSpeedMenuVisible = false;
                    }
                    return;
                }
            } catch (Exception ex) {
                Logger.printException(() -> "isOldPlaybackSpeedMenuVisible failure", ex);
            }

            try {
                if (PlaybackSpeedMenuFilter.isPlaybackRateSelectorMenuVisible) {
                    if (hideLithoMenuAndShowOldSpeedMenu(recyclerView, 5)) {
                        PlaybackSpeedMenuFilter.isPlaybackRateSelectorMenuVisible = false;
                    }
                }
            } catch (Exception ex) {
                Logger.printException(() -> "isPlaybackRateSelectorMenuVisible failure", ex);
            }
        });
    }

    private static boolean hideLithoMenuAndShowOldSpeedMenu(RecyclerView recyclerView, int expectedChildCount) {
        if (recyclerView.getChildCount() == 0) {
            return false;
        }

        if (!(recyclerView.getChildAt(0) instanceof ViewGroup playbackSpeedParentView)) {
            return false;
        }

        if (playbackSpeedParentView.getChildCount() != expectedChildCount) {
            return false;
        }

        if (!(Utils.getParentView(recyclerView, 3) instanceof ViewGroup parentView3rd)) {
            return false;
        }

        if (!(parentView3rd.getParent() instanceof ViewGroup parentView4th)) {
            return false;
        }

        // Dismiss View [R.id.touch_outside] is the 1st ChildView of the 4th ParentView.
        // This only shows in phone layout.
        Utils.clickView(parentView4th.getChildAt(0));

        // In tablet layout there is no Dismiss View, instead we just hide all two parent views.
        parentView3rd.setVisibility(View.GONE);
        parentView4th.setVisibility(View.GONE);

        // Show old playback speed menu.
        showCustomPlaybackSpeedMenu(recyclerView.getContext());

        return true;
    }

    /**
     * This method is sometimes used multiple times
     * To prevent this, ignore method reuse within 1 second.
     *
     * @param context Context for [playbackSpeedDialogListener]
     */
    private static void showCustomPlaybackSpeedMenu(@NonNull Context context) {
        // This method is sometimes used multiple times.
        // To prevent this, ignore method reuse within 1 second.
        final long now = System.currentTimeMillis();
        if (now - lastTimeOldPlaybackMenuInvoked < 1000) {
            return;
        }
        lastTimeOldPlaybackMenuInvoked = now;

        VideoUtils.showPlaybackSpeedDialog(context, VideoPlaybackSpeedSettings.customPlaybackSpeedMenuType);
    }

    /**
     * Injection point.
     * With audio offload the device hardware decodes the audio, and usually does not support changing the pitch.
     */
    @Export
    public static boolean disableAudioOffload(boolean original) {
        return original && !VideoPlaybackSpeedSettings.enablePlaybackAudioPitch.getValue();
    }
}
