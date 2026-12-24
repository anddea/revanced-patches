package app.morphe.extension.youtube.patches.spans;

import app.morphe.extension.youtube.settings.GeneralSnackBarSettings;
import android.text.SpannableString;
import android.text.style.ForegroundColorSpan;

import app.morphe.extension.shared.patches.spans.Filter;
import app.morphe.extension.shared.patches.spans.SpanType;
import app.morphe.extension.shared.patches.spans.StringFilterGroup;
import app.morphe.extension.shared.utils.ResourceUtils;
import app.morphe.extension.youtube.utils.ThemeUtils;

@SuppressWarnings({"unused", "FieldCanBeLocal"})
public final class SnackBarFilter extends Filter {
    private static final boolean HIDE_SNACK_BAR =
            GeneralSnackBarSettings.hideSnackBar.getValue() || GeneralSnackBarSettings.hideServerSideSnackBar.getValue();
    private static final boolean CHANGE_SERVER_SIDE_SNACK_BAR_BACKGROUND =
            !HIDE_SNACK_BAR && GeneralSnackBarSettings.changeServerSideSnackBarBackground.getValue();
    private static final boolean INVERT_SNACK_BAR_THEME =
            !HIDE_SNACK_BAR && GeneralSnackBarSettings.invertSnackBarTheme.getValue();

    private final ForegroundColorSpan foregroundColorSpanBlack =
            new ForegroundColorSpan(ResourceUtils.getColor("yt_black1"));
    private final ForegroundColorSpan foregroundColorSpanWhite =
            new ForegroundColorSpan(ResourceUtils.getColor("yt_white1"));

    public SnackBarFilter() {
        addCallbacks(
                new StringFilterGroup(
                        GeneralSnackBarSettings.changeServerSideSnackBarBackground,
                        "snackbar."
                )
        );
    }

    private ForegroundColorSpan getForegroundColorSpan() {
        if (INVERT_SNACK_BAR_THEME) {
            return ThemeUtils.isDarkModeEnabled()
                    ? foregroundColorSpanWhite
                    : foregroundColorSpanBlack;
        }
        return ThemeUtils.isDarkModeEnabled()
                ? foregroundColorSpanBlack
                : foregroundColorSpanWhite;
    }

    @Override
    public boolean skip(String conversionContext, SpannableString spannableString, Object span,
                        int start, int end, int flags, boolean isWord, SpanType spanType, StringFilterGroup matchedGroup) {
        if (CHANGE_SERVER_SIDE_SNACK_BAR_BACKGROUND && spanType == SpanType.FOREGROUND_COLOR) {
            spannableString.setSpan(
                    getForegroundColorSpan(),
                    start,
                    end,
                    flags
            );
            return true;
        }

        return false;
    }
}
