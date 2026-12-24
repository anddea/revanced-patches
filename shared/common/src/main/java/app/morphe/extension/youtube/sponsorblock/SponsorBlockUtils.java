package app.morphe.extension.youtube.sponsorblock;

import app.morphe.extension.youtube.settings.YouTubeSettingsStrings;
import app.morphe.extension.youtube.settings.SbSettings;
import app.morphe.extension.shared.settings.SettingValues;
import static app.morphe.extension.shared.utils.Utils.setAlertDialogThemeAndShow;

import android.app.AlertDialog;
import android.content.Context;
import android.content.DialogInterface;
import android.graphics.Color;
import android.text.Spannable;
import android.text.SpannableString;
import android.text.SpannableStringBuilder;
import android.text.style.ForegroundColorSpan;
import android.text.style.StyleSpan;
import android.widget.EditText;
import android.widget.FrameLayout;

import com.google.android.material.textfield.TextInputLayout;

import java.lang.ref.WeakReference;
import java.text.NumberFormat;
import java.time.Duration;
import java.util.Arrays;
import java.util.Locale;
import java.util.concurrent.TimeUnit;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import app.morphe.extension.shared.utils.Logger;
import app.morphe.extension.shared.utils.Utils;
import app.morphe.extension.youtube.shared.VideoInformation;
import app.morphe.extension.youtube.shared.VideoState;
import app.morphe.extension.youtube.sponsorblock.objects.CategoryBehaviour;
import app.morphe.extension.youtube.sponsorblock.objects.SegmentCategory;
import app.morphe.extension.youtube.sponsorblock.objects.SponsorSegment;
import app.morphe.extension.youtube.sponsorblock.objects.SponsorSegment.SegmentVote;
import app.morphe.extension.youtube.sponsorblock.requests.SBRequester;
import app.morphe.extension.youtube.sponsorblock.requests.SBRequester.SegmentSubmitAction;
import app.morphe.extension.youtube.sponsorblock.ui.SponsorBlockViewController;

/**
 * Not thread safe. All fields/methods must be accessed from the main thread.
 */
public class SponsorBlockUtils {
    private static final int LOCKED_COLOR = Color.parseColor("#FFC83D");

    private static final String MANUAL_EDIT_TIME_TEXT_HINT = "hh:mm:ss.sss";
    private static final Pattern manualEditTimePattern
            = Pattern.compile("((\\d{1,2}):)?(\\d{1,2}):(\\d{2})(\\.(\\d{1,3}))?");
    private static final NumberFormat statsNumberFormatter = NumberFormat.getNumberInstance();

    private static long newSponsorSegmentDialogShownMillis;
    private static long newSponsorSegmentStartMillis = -1;
    private static long newSponsorSegmentEndMillis = -1;
    private static boolean newSponsorSegmentPreviewed;
    private static final DialogInterface.OnClickListener newSponsorSegmentDialogListener = new DialogInterface.OnClickListener() {
        @Override
        public void onClick(DialogInterface dialog, int which) {
            switch (which) {
                // Start.
                case DialogInterface.BUTTON_NEGATIVE ->
                        newSponsorSegmentStartMillis = newSponsorSegmentDialogShownMillis;
                // End.
                case DialogInterface.BUTTON_POSITIVE -> {
                    final long videoLength = VideoInformation.getVideoLength();
                    newSponsorSegmentEndMillis =
                            VideoState.getCurrent() == VideoState.ENDED && videoLength > 0
                                    ? videoLength
                                    : newSponsorSegmentDialogShownMillis;
                }
            }
            dialog.dismiss();
        }
    };
    private static SegmentCategory newUserCreatedSegmentCategory;
    private static final DialogInterface.OnClickListener segmentTypeListener = new DialogInterface.OnClickListener() {
        @Override
        public void onClick(DialogInterface dialog, int which) {
            try {
                SegmentCategory category = SegmentCategory.categoriesWithoutUnsubmitted()[which];
                final boolean enableButton;
                if (category.behaviour == CategoryBehaviour.IGNORE) {
                    Utils.showToastLong(YouTubeSettingsStrings.INSTANCE.getRevancedSbNewSegmentDisabledCategory());
                    enableButton = false;
                } else {
                    newUserCreatedSegmentCategory = category;
                    enableButton = true;
                }

                ((AlertDialog) dialog)
                        .getButton(DialogInterface.BUTTON_POSITIVE)
                        .setEnabled(enableButton);
            } catch (Exception ex) {
                Logger.printException(() -> "segmentTypeListener failure", ex);
            }
        }
    };
    private static final DialogInterface.OnClickListener segmentReadyDialogButtonListener = new DialogInterface.OnClickListener() {
        @Override
        public void onClick(DialogInterface dialog, int which) {
            try {
                SponsorBlockViewController.hideNewSegmentLayout();
                Context context = ((AlertDialog) dialog).getContext();
                dialog.dismiss();

                SegmentCategory[] categories = SegmentCategory.categoriesWithoutUnsubmitted();
                CharSequence[] titles = new CharSequence[categories.length];
                for (int i = 0, length = categories.length; i < length; i++) {
                    titles[i] = categories[i].getTitleWithColorDot();
                }

                newUserCreatedSegmentCategory = null;
                AlertDialog.Builder builder = new AlertDialog.Builder(context)
                        .setTitle(YouTubeSettingsStrings.INSTANCE.getRevancedSbNewSegmentChooseCategory())
                        .setSingleChoiceItems(titles, -1, segmentTypeListener)
                        .setNegativeButton(android.R.string.cancel, null)
                        .setPositiveButton(android.R.string.ok, segmentCategorySelectedDialogListener);

                AlertDialog alertDialog = setAlertDialogThemeAndShow(builder);
                alertDialog.getButton(DialogInterface.BUTTON_POSITIVE)
                        .setEnabled(false);
            } catch (Exception ex) {
                Logger.printException(() -> "segmentReadyDialogButtonListener failure", ex);
            }
        }
    };
    private static final DialogInterface.OnClickListener segmentCategorySelectedDialogListener = (dialog, which) -> {
        dialog.dismiss();
        submitNewSegment();
    };
    private static final EditByHandSaveDialogListener editByHandSaveDialogListener = new EditByHandSaveDialogListener();
    private static final DialogInterface.OnClickListener editByHandDialogListener = (dialog, which) -> {
        try {
            Context context = ((AlertDialog) dialog).getContext();

            final boolean isStart = DialogInterface.BUTTON_NEGATIVE == which;

            final EditText textView = new EditText(context);
            textView.setHint(MANUAL_EDIT_TIME_TEXT_HINT);
            if (isStart) {
                if (newSponsorSegmentStartMillis >= 0)
                    textView.setText(formatSegmentTime(newSponsorSegmentStartMillis));
            } else {
                if (newSponsorSegmentEndMillis >= 0)
                    textView.setText(formatSegmentTime(newSponsorSegmentEndMillis));
            }

            TextInputLayout textInputLayout = new TextInputLayout(context);
            textInputLayout.setLayoutParams(Utils.getLayoutParams());
            textInputLayout.addView(textView);

            FrameLayout container = new FrameLayout(context);
            container.addView(textInputLayout);

            editByHandSaveDialogListener.settingStart = isStart;
            editByHandSaveDialogListener.editTextRef = new WeakReference<>(textView);
            AlertDialog.Builder builder = new AlertDialog.Builder(context)
                    .setTitle((isStart ? YouTubeSettingsStrings.INSTANCE.getRevancedSbNewSegmentTimeStart() : YouTubeSettingsStrings.INSTANCE.getRevancedSbNewSegmentTimeEnd()))
                    .setView(container)
                    .setNegativeButton(android.R.string.cancel, null)
                    .setNeutralButton(YouTubeSettingsStrings.INSTANCE.getRevancedSbNewSegmentNow(), editByHandSaveDialogListener)
                    .setPositiveButton(android.R.string.ok, editByHandSaveDialogListener);
            setAlertDialogThemeAndShow(builder);

            dialog.dismiss();
        } catch (Exception ex) {
            Logger.printException(() -> "editByHandDialogListener failure", ex);
        }
    };
    private static void showVoteOptions(DialogInterface dialog, SponsorSegment segment) {
        try {
            final Context context = ((AlertDialog) dialog).getContext();
            SponsorSegment[] current = SegmentPlaybackController.getSegments();
            if (current == null || Arrays.stream(current).noneMatch(item -> item == segment)) return;

            SegmentVote[] voteOptions = (segment.category == SegmentCategory.HIGHLIGHT)
                    ? SegmentVote.voteTypesWithoutCategoryChange // Highlight segments cannot change category.
                    : SegmentVote.values();
            final int voteOptionsLength = voteOptions.length;
            final boolean userIsVip = SbSettings.sbUserIsVip.getValue();
            CharSequence[] items = new CharSequence[voteOptionsLength];

            for (int i = 0; i < voteOptionsLength; i++) {
                SegmentVote voteOption = voteOptions[i];
                CharSequence title = voteOption.title.get();
                if (userIsVip && segment.isLocked && voteOption.highlightIfVipAndVideoIsLocked) {
                    SpannableString coloredTitle = new SpannableString(title);
                    coloredTitle.setSpan(new ForegroundColorSpan(LOCKED_COLOR),
                            0, title.length(), Spannable.SPAN_EXCLUSIVE_EXCLUSIVE);
                    title = coloredTitle;
                }
                items[i] = title;
            }

            AlertDialog.Builder builder = new AlertDialog.Builder(context).setItems(items, (dialog1, which1) -> {
                SegmentVote voteOption = voteOptions[which1];
                switch (voteOption) {
                    case UPVOTE:
                    case DOWNVOTE:
                        SBRequester.voteForSegmentOnBackgroundThread(segment, voteOption);
                        break;
                    case CATEGORY_CHANGE:
                        onNewCategorySelect(segment, context);
                        break;
                }
            });
            setAlertDialogThemeAndShow(builder);
        } catch (Exception ex) {
            Logger.printException(() -> "showVoteOptions failure", ex);
        }
    }

    private SponsorBlockUtils() {
    }

    static void setNewSponsorSegmentPreviewed() {
        newSponsorSegmentPreviewed = true;
    }

    static void clearUnsubmittedSegmentTimes() {
        newSponsorSegmentDialogShownMillis = 0;
        newSponsorSegmentEndMillis = newSponsorSegmentStartMillis = -1;
        newSponsorSegmentPreviewed = false;
    }

    private static void submitNewSegment() {
        try {
            Utils.verifyOnMainThread();
            final long start = newSponsorSegmentStartMillis;
            final String videoId = SegmentPlaybackController.getVideoId();
            final long videoLength = SegmentPlaybackController.getVideoLength();
            final SegmentCategory segmentCategory = newUserCreatedSegmentCategory;
            if (start < 0 || videoLength <= 0 || videoId.isEmpty() || segmentCategory == null) {
                Logger.printException(() -> "invalid parameters");
                return;
            }
            final boolean isHighlight = segmentCategory == SegmentCategory.HIGHLIGHT;
            final long end = isHighlight ? start : newSponsorSegmentEndMillis;
            if (!isHighlight && (end < 0 || start >= end)) {
                Logger.printException(() -> "invalid parameters");
                return;
            }
            SegmentSubmitAction submitAction = isHighlight ? SegmentSubmitAction.HIGHLIGHT : SegmentSubmitAction.SKIP;
            clearUnsubmittedSegmentTimes();
            Utils.runOnBackgroundThread(() -> {
                try {
                    SBRequester.submitSegments(videoId, segmentCategory, submitAction, start, end, videoLength);
                    SegmentPlaybackController.executeDownloadSegments(videoId);
                } catch (Exception ex) {
                    Logger.printException(() -> "submitNewSegment failure", ex);
                }
            });
        } catch (Exception ex) {
            Logger.printException(() -> "submitNewSegment failure", ex);
        }
    }

    public static void onMarkLocationClicked() {
        try {
            Utils.verifyOnMainThread();
            newSponsorSegmentDialogShownMillis = VideoInformation.getVideoTime();

            AlertDialog.Builder builder = new AlertDialog.Builder(SponsorBlockViewController.getOverLaysViewGroupContext())
                    .setTitle(YouTubeSettingsStrings.INSTANCE.getRevancedSbNewSegmentTitle())
                    .setMessage(YouTubeSettingsStrings.INSTANCE.revancedSbNewSegmentMarkCurrentTimeAsQuestion(formatSegmentTime(newSponsorSegmentDialogShownMillis)))
                    .setNeutralButton(android.R.string.cancel, null)
                    .setNegativeButton(YouTubeSettingsStrings.INSTANCE.getRevancedSbNewSegmentMarkStart(), newSponsorSegmentDialogListener)
                    .setPositiveButton(YouTubeSettingsStrings.INSTANCE.getRevancedSbNewSegmentMarkEnd(), newSponsorSegmentDialogListener);
            setAlertDialogThemeAndShow(builder);
        } catch (Exception ex) {
            Logger.printException(() -> "onMarkLocationClicked failure", ex);
        }
    }

    public static void onPublishClicked() {
        try {
            Utils.verifyOnMainThread();
            final boolean hasStart = newSponsorSegmentStartMillis >= 0;
            final boolean hasEnd = newSponsorSegmentEndMillis >= 0;
            if (!hasStart && !hasEnd) {
                Utils.showToastShort(YouTubeSettingsStrings.INSTANCE.getRevancedSbNewSegmentMarkLocationsFirst());
            } else if (hasStart && !hasEnd) {
                AlertDialog.Builder builder = new AlertDialog.Builder(SponsorBlockViewController.getOverLaysViewGroupContext())
                        .setTitle(YouTubeSettingsStrings.INSTANCE.getRevancedSbNewSegmentHighlightSubmit())
                        .setMessage(YouTubeSettingsStrings.INSTANCE.revancedSbNewSegmentHighlightContent(formatSegmentTime(newSponsorSegmentStartMillis)))
                        .setNegativeButton(android.R.string.cancel, null)
                        .setPositiveButton(YouTubeSettingsStrings.INSTANCE.getRevancedSbNewSegmentHighlightSubmit(), (dialog, which) -> {
                            newUserCreatedSegmentCategory = SegmentCategory.HIGHLIGHT;
                            newSponsorSegmentEndMillis = newSponsorSegmentStartMillis;
                            submitNewSegment();
                        });
                setAlertDialogThemeAndShow(builder);
            } else if (!hasStart) {
                Utils.showToastShort(YouTubeSettingsStrings.INSTANCE.getRevancedSbNewSegmentMarkLocationsFirst());
            } else if (newSponsorSegmentStartMillis >= newSponsorSegmentEndMillis) {
                Utils.showToastShort(YouTubeSettingsStrings.INSTANCE.getRevancedSbNewSegmentStartIsBeforeEnd());
            } else if (!newSponsorSegmentPreviewed) {
                Utils.showToastLong(YouTubeSettingsStrings.INSTANCE.getRevancedSbNewSegmentPreviewSegmentFirst());
            } else {
                final long segmentLength = (newSponsorSegmentEndMillis - newSponsorSegmentStartMillis) / 1000;
                AlertDialog.Builder builder = new AlertDialog.Builder(SponsorBlockViewController.getOverLaysViewGroupContext())
                        .setTitle(YouTubeSettingsStrings.INSTANCE.getRevancedSbNewSegmentConfirmTitle())
                        .setMessage(YouTubeSettingsStrings.INSTANCE.revancedSbNewSegmentConfirmContents(formatSegmentTime(newSponsorSegmentStartMillis), formatSegmentTime(newSponsorSegmentEndMillis), getTimeSavedString(segmentLength)))
                        .setNegativeButton(android.R.string.cancel, null)
                        .setPositiveButton(android.R.string.ok, segmentReadyDialogButtonListener);
                setAlertDialogThemeAndShow(builder);
            }
        } catch (Exception ex) {
            Logger.printException(() -> "onPublishClicked failure", ex);
        }
    }

    public static void onVotingClicked(Context context) {
        try {
            Utils.verifyOnMainThread();
            SponsorSegment[] current = SegmentPlaybackController.getSegments();
            final SponsorSegment[] segments = current == null ? new SponsorSegment[0]
                    : Arrays.stream(current).filter(s -> s.category != SegmentCategory.UNSUBMITTED)
                            .toArray(SponsorSegment[]::new);
            if (segments.length == 0) {
                // Button is hidden if no segments exist.
                // But if prior video had segments, and current video does not,
                // then the button persists until the overlay fades out (this is intentional, as abruptly hiding the button is jarring).
                Utils.showToastShort(YouTubeSettingsStrings.INSTANCE.getRevancedSbVoteNoSegments());
                return;
            }

            final int numberOfSegments = segments.length;
            CharSequence[] titles = new CharSequence[numberOfSegments];
            for (int i = 0; i < numberOfSegments; i++) {
                SponsorSegment segment = segments[i];

                SpannableStringBuilder spannableBuilder = new SpannableStringBuilder();

                spannableBuilder.append(segment.category.getTitleWithColorDot());
                spannableBuilder.append('\n');

                String startTime = formatSegmentTime(segment.start);
                if (segment.category == SegmentCategory.HIGHLIGHT) {
                    spannableBuilder.append(startTime);
                } else {
                    String toFromString = YouTubeSettingsStrings.INSTANCE.revancedSbVoteSegmentTimeToFrom(startTime, formatSegmentTime(segment.end));
                    spannableBuilder.append(toFromString);
                }

                if (i + 1 != numberOfSegments) {
                    // Prevents trailing new line after last segment.
                    spannableBuilder.append('\n');
                }

                spannableBuilder.setSpan(new StyleSpan(android.graphics.Typeface.BOLD),
                        0, spannableBuilder.length(), Spannable.SPAN_EXCLUSIVE_EXCLUSIVE);

                titles[i] = spannableBuilder;
            }

            AlertDialog.Builder builder = new AlertDialog.Builder(context).setItems(titles,
                    (dialog, which) -> showVoteOptions(dialog, segments[which]));
            setAlertDialogThemeAndShow(builder);
        } catch (Exception ex) {
            Logger.printException(() -> "onVotingClicked failure", ex);
        }
    }

    private static void onNewCategorySelect(SponsorSegment segment, Context context) {
        try {
            Utils.verifyOnMainThread();
            final SegmentCategory[] values = SegmentCategory.categoriesWithoutHighlights();
            CharSequence[] titles = new CharSequence[values.length];
            for (int i = 0; i < values.length; i++) {
                titles[i] = values[i].getTitleWithColorDot();
            }

            AlertDialog.Builder builder = new AlertDialog.Builder(context)
                    .setTitle(YouTubeSettingsStrings.INSTANCE.getRevancedSbNewSegmentChooseCategory())
                    .setItems(titles, (dialog, which) -> SBRequester.voteToChangeCategoryOnBackgroundThread(segment, values[which]));
            setAlertDialogThemeAndShow(builder);
        } catch (Exception ex) {
            Logger.printException(() -> "onNewCategorySelect failure", ex);
        }
    }

    public static void onPreviewClicked() {
        try {
            Utils.verifyOnMainThread();
            if (newSponsorSegmentStartMillis < 0 || newSponsorSegmentEndMillis < 0) {
                Utils.showToastShort(YouTubeSettingsStrings.INSTANCE.getRevancedSbNewSegmentMarkLocationsFirst());
            } else if (newSponsorSegmentStartMillis >= newSponsorSegmentEndMillis) {
                Utils.showToastShort(YouTubeSettingsStrings.INSTANCE.getRevancedSbNewSegmentStartIsBeforeEnd());
            } else {
                SegmentPlaybackController.removeUnsubmittedSegments(); // If user hits preview more than once before playing.
                SegmentPlaybackController.addUnsubmittedSegment(
                        new SponsorSegment(SegmentCategory.UNSUBMITTED, null,
                                newSponsorSegmentStartMillis, newSponsorSegmentEndMillis, false));
                if (!VideoInformation.seekTo(Math.max(0, newSponsorSegmentStartMillis - 2000),
                        SegmentPlaybackController.getVideoLength())) {
                    SegmentPlaybackController.removeUnsubmittedSegments();
                }
            }
        } catch (Exception ex) {
            Logger.printException(() -> "onPreviewClicked failure", ex);
        }
    }

    static void sendViewRequestAsync(SponsorSegment segment) {
        if (segment.recordedAsSkipped || segment.category == SegmentCategory.UNSUBMITTED) {
            return;
        }
        segment.recordedAsSkipped = true;
        final long totalTimeSkipped = SettingValues.longValue(SbSettings.sbLocalTimeSavedMilliseconds) + segment.length();
        SettingValues.save(SbSettings.sbLocalTimeSavedMilliseconds, totalTimeSkipped);
        SettingValues.save(SbSettings.sbLocalTimeSavedNumberSegments, SettingValues.intValue(SbSettings.sbLocalTimeSavedNumberSegments) + 1);

        if (SbSettings.sbTrackSkipCount.getValue() && Utils.isNetworkConnected()) {
            Utils.runOnBackgroundThread(() -> SBRequester.sendSegmentSkippedViewedRequest(segment));
        }
    }

    public static void showErrorDialog(String dialogMessage) {
        Utils.runOnMainThreadNowOrLater(() -> {
            AlertDialog.Builder builder = new AlertDialog.Builder(SponsorBlockViewController.getOverLaysViewGroupContext())
                    .setMessage(dialogMessage)
                    .setPositiveButton(android.R.string.ok, null)
                    .setCancelable(false);
            setAlertDialogThemeAndShow(builder);
        });
    }

    public static void onEditByHandClicked() {
        try {
            Utils.verifyOnMainThread();
            AlertDialog.Builder builder = new AlertDialog.Builder(SponsorBlockViewController.getOverLaysViewGroupContext())
                    .setTitle(YouTubeSettingsStrings.INSTANCE.getRevancedSbNewSegmentEditByHandTitle())
                    .setMessage(YouTubeSettingsStrings.INSTANCE.getRevancedSbNewSegmentEditByHandContent())
                    .setNeutralButton(android.R.string.cancel, null)
                    .setNegativeButton(YouTubeSettingsStrings.INSTANCE.getRevancedSbNewSegmentMarkStart(), editByHandDialogListener)
                    .setPositiveButton(YouTubeSettingsStrings.INSTANCE.getRevancedSbNewSegmentMarkEnd(), editByHandDialogListener);
            setAlertDialogThemeAndShow(builder);
        } catch (Exception ex) {
            Logger.printException(() -> "onEditByHandClicked failure", ex);
        }
    }

    public static String getNumberOfSkipsString(int viewCount) {
        return statsNumberFormatter.format(viewCount);
    }

    @SuppressWarnings("ConstantConditions")
    private static long parseSegmentTime(String time) {
        Matcher matcher = manualEditTimePattern.matcher(time);
        if (!matcher.matches()) {
            return -1;
        }
        String hoursStr = matcher.group(2); // Hours is optional.
        String minutesStr = matcher.group(3);
        String secondsStr = matcher.group(4);
        String millisecondsStr = matcher.group(6); // Milliseconds is optional.

        try {
            final int hours = (hoursStr != null) ? Integer.parseInt(hoursStr) : 0;
            final int minutes = Integer.parseInt(minutesStr);
            final int seconds = Integer.parseInt(secondsStr);
            final int milliseconds;
            if (millisecondsStr != null) {
                // Pad out with zeros if not all decimal places were used.
                millisecondsStr = String.format(Locale.US, "%-3s", millisecondsStr).replace(' ', '0');
                milliseconds = Integer.parseInt(millisecondsStr);
            } else {
                milliseconds = 0;
            }

            return (hours * 3600000L) + (minutes * 60000L) + (seconds * 1000L) + milliseconds;
        } catch (NumberFormatException ex) {
            Logger.printInfo(() -> "Time format exception: " + time, ex);
            return -1;
        }
    }

    private static String formatSegmentTime(long segmentTime) {
        // Use same time formatting as shown in the video player.
        final long videoLength = SegmentPlaybackController.getVideoLength();

        // Cannot use DateFormatter, as videos over 24 hours will rollover and not display correctly.
        final long hours = TimeUnit.MILLISECONDS.toHours(segmentTime);
        final long minutes = TimeUnit.MILLISECONDS.toMinutes(segmentTime) % 60;
        final long seconds = TimeUnit.MILLISECONDS.toSeconds(segmentTime) % 60;
        final long milliseconds = segmentTime % 1000;

        final String formatPattern;
        Object[] formatArgs = {minutes, seconds, milliseconds};

        if (videoLength < (10 * 60 * 1000)) {
            formatPattern = "%01d:%02d.%03d"; // Less than 10 minutes.
        } else if (videoLength < (60 * 60 * 1000)) {
            formatPattern = "%02d:%02d.%03d"; // Less than 1 hour.
        } else if (videoLength < (10 * 60 * 60 * 1000)) {
            formatPattern = "%01d:%02d:%02d.%03d"; // Less than 10 hours.
            formatArgs = new Object[]{hours, minutes, seconds, milliseconds};
        } else {
            formatPattern = "%02d:%02d:%02d.%03d"; // Why is this on YouTube?
            formatArgs = new Object[]{hours, minutes, seconds, milliseconds};
        }

        return String.format(Locale.US, formatPattern, formatArgs);
    }

    public static String getTimeSavedString(long totalSecondsSaved) {
        long hours;
        long minutes;
        long seconds;

        if (Utils.isSDKAbove(26)) {
            final Duration duration = Duration.ofSeconds(totalSecondsSaved);

            hours = duration.toHours();
            minutes = duration.toMinutes() % 60;
            seconds = duration.getSeconds() % 60;
        } else {
            hours = totalSecondsSaved / (60 * 60);
            minutes = (totalSecondsSaved / 60) % 60;
            seconds = totalSecondsSaved % 60;
        }

        // Format all numbers so non-western numbers use a consistent appearance.
        String minutesFormatted = statsNumberFormatter.format(minutes);
        if (hours > 0) {
            String hoursFormatted = statsNumberFormatter.format(hours);
            return YouTubeSettingsStrings.INSTANCE.revancedSbStatsSavedHourFormat(hoursFormatted, minutesFormatted);
        }
        String secondsFormatted = statsNumberFormatter.format(seconds);
        if (minutes > 0) {
            return YouTubeSettingsStrings.INSTANCE.revancedSbStatsSavedMinuteFormat(minutesFormatted, secondsFormatted);
        }
        return YouTubeSettingsStrings.INSTANCE.revancedSbStatsSavedSecondFormat(secondsFormatted);
    }

    private static class EditByHandSaveDialogListener implements DialogInterface.OnClickListener {
        private boolean settingStart;
        private WeakReference<EditText> editTextRef = new WeakReference<>(null);

        @Override
        public void onClick(DialogInterface dialog, int which) {
            try {
                final EditText editText = editTextRef.get();
                if (editText == null) return;

                final long time;
                if (which == DialogInterface.BUTTON_NEUTRAL) {
                    time = VideoInformation.getVideoTime();
                } else {
                    time = parseSegmentTime(editText.getText().toString());
                    if (time < 0) {
                        Utils.showToastLong(YouTubeSettingsStrings.INSTANCE.getRevancedSbNewSegmentEditByHandParseError());
                        return;
                    }
                }

                if (settingStart) {
                    newSponsorSegmentStartMillis = Math.max(time, 0);
                } else {
                    newSponsorSegmentEndMillis = time;
                }

                if (which == DialogInterface.BUTTON_NEUTRAL)
                    editByHandDialogListener.onClick(dialog, settingStart ?
                            DialogInterface.BUTTON_NEGATIVE :
                            DialogInterface.BUTTON_POSITIVE);
            } catch (Exception ex) {
                Logger.printException(() -> "EditByHandSaveDialogListener failure", ex);
            }
        }
    }
}
