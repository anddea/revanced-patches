package app.morphe.extension.shared.ui;

import static app.morphe.extension.shared.utils.Utils.dipToPixels;

import android.animation.Animator;
import android.animation.AnimatorListenerAdapter;
import android.animation.ValueAnimator;
import android.annotation.SuppressLint;
import android.app.Dialog;
import android.content.Context;
import android.graphics.Rect;
import android.graphics.Typeface;
import android.widget.TextView;
import android.graphics.drawable.ShapeDrawable;
import android.graphics.drawable.shapes.RoundRectShape;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.VelocityTracker;
import android.view.View;
import android.view.ViewConfiguration;
import android.view.ViewGroup;
import android.view.Window;
import android.view.WindowManager;
import android.view.animation.DecelerateInterpolator;
import android.widget.LinearLayout;
import android.widget.ListView;
import android.widget.ScrollView;
import android.widget.Scroller;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import java.util.ArrayList;
import java.util.List;

import app.morphe.extension.shared.utils.BaseThemeUtils;
import app.morphe.extension.shared.utils.Utils;
import app.morphe.extension.shared.patches.glassmenus.GlassMenusPatch;

/**
 * A utility class for creating a bottom sheet dialog that slides up from the bottom of the screen.
 * The dialog supports drag-to-dismiss functionality, animations, and nested scrolling for scrollable content.
 */
public class SheetBottomDialog {

    /**
     * Creates a {@link SlideDialog} that slides up from the bottom of the screen with a specified content view.
     * The dialog supports drag-to-dismiss functionality, allowing the user to drag it downward to close it,
     * with proper handling of nested scrolling for scrollable content (e.g., {@link ListView}).
     * It includes side margins, a top spacer for drag interaction, and can be dismissed by touching outside.
     *
     * @param context           The context used to create the dialog.
     * @param contentView       The {@link View} to be displayed inside the dialog, such as a {@link LinearLayout}
     *                          containing a {@link ListView}, buttons, or other UI elements.
     * @param animationDuration The duration of the slide-in and slide-out animations in milliseconds.
     * @return A configured {@link SlideDialog} instance ready to be shown.
     * @throws IllegalArgumentException If contentView is null.
     */
    public static SlideDialog createSlideDialog(@NonNull Context context, @NonNull View contentView, int animationDuration) {
        SlideDialog dialog = new SlideDialog(context);
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE);
        dialog.setCanceledOnTouchOutside(true);
        dialog.setCancelable(true);

        // Create wrapper layout for side margins.
        LinearLayout wrapperLayout = new LinearLayout(context);
        wrapperLayout.setOrientation(LinearLayout.VERTICAL);
        wrapperLayout.setGravity(Gravity.BOTTOM);

        // Create drag container.
        DraggableLinearLayout dragContainer = new DraggableLinearLayout(context, animationDuration);
        dragContainer.setOrientation(LinearLayout.VERTICAL);
        dragContainer.setDialog(dialog);

        // Add content view.
        ViewGroup parent = (ViewGroup) contentView.getParent();
        if (parent != null) parent.removeView(contentView);
        dragContainer.addView(contentView);

        // Add drag container to wrapper layout.
        wrapperLayout.addView(dragContainer);

        dialog.setContentView(wrapperLayout);

        // Configure dialog window.
        Window window = dialog.getWindow();
        if (window != null) {
            Utils.setDialogWindowParameters(window, Gravity.BOTTOM, 0, 100, false);
        }

        // Set up animation on drag container.
        dialog.setAnimView(dragContainer);
        dialog.setAnimationDuration(animationDuration);

        if (GlassMenusPatch.isPatchIncluded()) {
            GlassMenusPatch.onSlideDialog(dialog, contentView, context);
        }
        return dialog;
    }

    /**
     * Creates a {@link DraggableLinearLayout} with a rounded background and a centered handle bar,
     * styled for use as the main layout in a {@link SlideDialog}. The layout has vertical orientation,
     * includes padding, and supports drag-to-dismiss functionality with proper handling of nested scrolling
     * for scrollable content (e.g., {@link ListView}) or clickable elements (e.g., buttons, {@link android.widget.SeekBar}).
     *
     * @param context         The context used to create the layout.
     * @param backgroundColor The background color for the layout as an {@link Integer}, or null to use
     *                        the default dialog background color.
     * @return A configured {@link DraggableLinearLayout} with a handle bar and styled background.
     */
    public static DraggableLinearLayout createMainLayout(@NonNull Context context, @Nullable Integer backgroundColor) {
        // Preset size constants.
        final int dip4 = dipToPixels(4);   // Handle bar height.
        final int dip8 = dipToPixels(8);   // Dialog padding.
        final int dip40 = dipToPixels(40); // Handle bar width.

        DraggableLinearLayout mainLayout = new DraggableLinearLayout(context);
        mainLayout.setOrientation(LinearLayout.VERTICAL);
        LinearLayout.LayoutParams layoutParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        layoutParams.setMargins(dip8, 0, dip8, dip8);
        mainLayout.setLayoutParams(layoutParams);

        ShapeDrawable background = new ShapeDrawable(new RoundRectShape(
                Utils.createCornerRadii(12), null, null));
        int color = (backgroundColor != null) ? backgroundColor : BaseThemeUtils.getDialogBackgroundColor();
        background.getPaint().setColor(color);
        mainLayout.setBackground(background);

        // Add handle bar.
        LinearLayout handleContainer = new LinearLayout(context);
        LinearLayout.LayoutParams containerParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        containerParams.setMargins(0, dip8, 0, dip8);
        handleContainer.setLayoutParams(containerParams);
        handleContainer.setGravity(Gravity.CENTER_HORIZONTAL | Gravity.BOTTOM);
        View handleBar = new View(context);
        ShapeDrawable handleBackground = new ShapeDrawable(new RoundRectShape(
                Utils.createCornerRadii(4), null, null));
        handleBackground.getPaint().setColor(BaseThemeUtils.adjustColorBrightness(color, 0.9f, 1.25f));
        LinearLayout.LayoutParams handleParams = new LinearLayout.LayoutParams(dip40, dip4);
        handleBar.setLayoutParams(handleParams);
        handleBar.setBackground(handleBackground);

        handleContainer.addView(handleBar);
        mainLayout.addView(handleContainer);
        mainLayout.addDragRegion(handleContainer);

        return mainLayout;
    }

    /**
     * Share of the screen height a scrollable dialog content takes up at most.
     */
    public static final int DEFAULT_MAX_HEIGHT_PERCENT = 75;

    /**
     * @see #createCappedScrollView(Context, int)
     */
    public static ScrollView createCappedScrollView(@NonNull Context context) {
        return createCappedScrollView(context, DEFAULT_MAX_HEIGHT_PERCENT);
    }

    /**
     * Creates a {@link ScrollView} that never grows past a share of the screen, so that a long
     * list still leaves the dialog usable, including in landscape.
     *
     * @param context          The context used to create the view.
     * @param maxHeightPercent Share of the screen height the content may take up. Pass one only
     *                         when this dialog has a reason to differ from the default.
     */
    public static ScrollView createCappedScrollView(@NonNull Context context, int maxHeightPercent) {
        ScrollView scrollView = new ScrollView(context) {
            @Override
            protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
                final int maxHeight = Dim.getScreenHeight() * maxHeightPercent / 100;
                // A smaller height of the parent is kept, so a layout weight can shrink the scroll view
                // to leave room for the views below it.
                if (MeasureSpec.getMode(heightMeasureSpec) == MeasureSpec.UNSPECIFIED
                        || MeasureSpec.getSize(heightMeasureSpec) > maxHeight) {
                    heightMeasureSpec = MeasureSpec.makeMeasureSpec(maxHeight, MeasureSpec.AT_MOST);
                }
                super.onMeasure(widthMeasureSpec, heightMeasureSpec);
            }
        };
        scrollView.setVerticalScrollBarEnabled(false);

        return scrollView;
    }

    /**
     * Creates a centered bold title for a sheet.
     */
    public static TextView createTitle(Context context, String text, int fgColor) {
        TextView tv = new TextView(context);
        tv.setText(text);
        tv.setTextSize(18);
        tv.setTypeface(Typeface.DEFAULT_BOLD);
        tv.setTextColor(fgColor);
        tv.setGravity(Gravity.CENTER_HORIZONTAL);
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        params.setMargins(0, Dim.dp8, 0, Dim.dp16);
        tv.setLayoutParams(params);
        return tv;
    }


    /**
     * A custom {@link LinearLayout} that provides drag-to-dismiss functionality for a {@link SlideDialog}.
     * This layout intercepts touch events to allow dragging the dialog downward to dismiss it when the
     * content cannot scroll upward. It ensures compatibility with scrollable content (e.g., {@link ListView},
     * {@link ScrollView}) and clickable elements (e.g., buttons, {@link android.widget.SeekBar}) by prioritizing
     * their touch events to prevent conflicts.
     *
     * <p>Dragging is enabled only after the dialog's slide-in animation completes. The dialog is dismissed
     * if dragged beyond 50% of its height or with a downward fling velocity exceeding 800 px/s.</p>
     */
    public static class DraggableLinearLayout extends LinearLayout {
        private static final int MIN_FLING_VELOCITY = 800; // px/s
        private static final float DISMISS_HEIGHT_FRACTION = 0.5f; // 50% of height.

        private float initialTouchRawY; // Raw Y on ACTION_DOWN.
        private float dragOffset; // Current drag translation.
        private boolean isDragging;
        private boolean isDragEnabled;
        private boolean touchStartedInDragRegion;

        private final int animationDuration;
        private final Scroller scroller;
        private final VelocityTracker velocityTracker;
        private final Runnable settleRunnable;
        private final List<View> dragRegions = new ArrayList<>();

        private SlideDialog dialog;
        private float dismissThreshold;
        @Nullable
        private View touchedScrollableChild;

        /**
         * Constructs a new {@link DraggableLinearLayout} with the specified context.
         */
        public DraggableLinearLayout(@NonNull Context context) {
            this(context, 0);
        }

        /**
         * Constructs a new {@link DraggableLinearLayout} with the specified context and animation duration.
         *
         * @param context      The context used to initialize the layout.
         * @param animDuration The duration of the drag animation in milliseconds.
         */
        public DraggableLinearLayout(@NonNull Context context, int animDuration) {
            super(context);
            scroller = new Scroller(context, new DecelerateInterpolator());
            velocityTracker = VelocityTracker.obtain();
            animationDuration = animDuration;
            settleRunnable = this::runSettleAnimation;

            setClickable(true);

            // Enable drag only after slide-in animation finishes.
            isDragEnabled = false;
            postDelayed(() -> isDragEnabled = true, animationDuration + 50);
        }

        /**
         * Sets the {@link SlideDialog} associated with this layout for dismissal.
         */
        public void setDialog(@NonNull SlideDialog dialog) {
            this.dialog = dialog;
        }

        /**
         * Registers a child or overlay region that should always behave like a drag handle, even if
         * it sits above a scrollable view.
         */
        public void addDragRegion(@NonNull View view) {
            dragRegions.add(view);
        }

        /**
         * Updates the dismissal threshold when the layout's size changes.
         */
        @Override
        protected void onSizeChanged(int w, int h, int oldw, int oldh) {
            super.onSizeChanged(w, h, oldw, oldh);
            dismissThreshold = h * DISMISS_HEIGHT_FRACTION;
        }

        /**
         * Intercepts touch events to initiate dragging when the content cannot scroll upward and the
         * touch movement exceeds the system's touch slop.
         */
        @Override
        public boolean onInterceptTouchEvent(MotionEvent ev) {
            if (dialog == null || !isDragEnabled) return false;

            switch (ev.getActionMasked()) {
                case MotionEvent.ACTION_DOWN:
                    initialTouchRawY = ev.getRawY();
                    float initialTouchX = ev.getX();
                    float initialTouchY = ev.getY();
                    isDragging = false;
                    touchStartedInDragRegion = isTouchInsideDragRegion(ev.getRawX(), ev.getRawY());
                    scroller.forceFinished(true);
                    removeCallbacks(settleRunnable);
                    velocityTracker.clear();
                    velocityTracker.addMovement(ev);
                    dragOffset = getTranslationY();
                    touchedScrollableChild = touchStartedInDragRegion
                            ? null
                            : findScrollableChildUnder(this, (int) initialTouchX, (int) initialTouchY);
                    break;

                case MotionEvent.ACTION_MOVE:
                    float dy = ev.getRawY() - initialTouchRawY;
                    if (dy > ViewConfiguration.get(getContext()).getScaledTouchSlop()
                            && (touchStartedInDragRegion || canStartDrag())) {
                        isDragging = true;
                        return true; // Intercept touches for drag.
                    }
                    break;
            }
            return false;
        }

        /**
         * Handles touch events to perform dragging or trigger dismissal/return animations based on
         * drag distance or fling velocity.
         */
        @SuppressLint("ClickableViewAccessibility")
        @Override
        public boolean onTouchEvent(MotionEvent ev) {
            if (dialog == null || !isDragEnabled) return super.onTouchEvent(ev);
            velocityTracker.addMovement(ev);

            switch (ev.getActionMasked()) {
                case MotionEvent.ACTION_MOVE:
                    if (isDragging) {
                        float deltaY = ev.getRawY() - initialTouchRawY;
                        dragOffset = Math.max(0, deltaY); // Prevent upward drag.
                        setTranslationY(dragOffset); // 1:1 following finger.
                    }
                    return true;

                case MotionEvent.ACTION_UP:
                case MotionEvent.ACTION_CANCEL:
                    velocityTracker.computeCurrentVelocity(1000);
                    float velocityY = velocityTracker.getYVelocity();

                    if (dragOffset > dismissThreshold || velocityY > MIN_FLING_VELOCITY) {
                        startDismissAnimation();
                    } else {
                        startReturnAnimation();
                    }
                    isDragging = false;
                    touchStartedInDragRegion = false;
                    return true;
            }
            // Consume the touch event to prevent focus changes on child views.
            return true;
        }

        /**
         * Starts an animation to dismiss the dialog by sliding it downward.
         */
        private void startDismissAnimation() {
            scroller.startScroll(0, (int) dragOffset,
                    0, getHeight() - (int) dragOffset, animationDuration);
            post(settleRunnable);
        }

        /**
         * Starts an animation to return the dialog to its original position.
         */
        private void startReturnAnimation() {
            scroller.startScroll(0, (int) dragOffset,
                    0, -(int) dragOffset, animationDuration);
            post(settleRunnable);
        }

        /**
         * Runs the settle animation, updating the layout's translation until the animation completes.
         * Dismisses the dialog if the drag offset reaches the view's height.
         */
        private void runSettleAnimation() {
            if (scroller.computeScrollOffset()) {
                dragOffset = scroller.getCurrY();
                setTranslationY(dragOffset);

                if (dragOffset >= getHeight() && dialog != null) {
                    dialog.dismiss();
                    scroller.forceFinished(true);
                } else {
                    post(settleRunnable);
                }
            } else {
                dragOffset = getTranslationY();
            }
        }

        /**
         * Checks if any child view can scroll upward, preventing drag if scrolling is possible.
         *
         * @return True if a child can scroll upward, false otherwise.
         */
        private boolean canStartDrag() {
            return touchedScrollableChild == null || !touchedScrollableChild.canScrollVertically(-1);
        }

        /**
         * Recursively searches for a scrollable child under the given touch point.
         *
         * @param group The view group to search.
         * @param x     The X coordinate relative to the current group.
         * @param y     The Y coordinate relative to the current group.
         * @return The scrollable child view under the touch point, or null if none found.
         */
        @Nullable
        private View findScrollableChildUnder(@NonNull ViewGroup group, int x, int y) {
            for (int i = group.getChildCount() - 1; i >= 0; i--) {
                View child = group.getChildAt(i);
                if (child.getVisibility() != View.VISIBLE || !isPointInsideChild(child, x, y)) {
                    continue;
                }

                int childX = x - child.getLeft() + child.getScrollX();
                int childY = y - child.getTop() + child.getScrollY();

                if (child instanceof ViewGroup) {
                    View scroll = findScrollableChildUnder((ViewGroup) child, childX, childY);
                    if (scroll != null) return scroll;
                }

                if (child.canScrollVertically(-1) || child.canScrollVertically(1)) {
                    return child;
                }
            }
            return null;
        }

        private boolean isPointInsideChild(@NonNull View child, int x, int y) {
            Rect bounds = new Rect(child.getLeft(), child.getTop(), child.getRight(), child.getBottom());
            return bounds.contains(x, y);
        }

        private boolean isTouchInsideDragRegion(float rawX, float rawY) {
            int[] location = new int[2];
            for (View dragRegion : dragRegions) {
                if (dragRegion.getVisibility() != View.VISIBLE) {
                    continue;
                }

                dragRegion.getLocationOnScreen(location);
                float left = location[0];
                float top = location[1];
                float right = left + dragRegion.getWidth();
                float bottom = top + dragRegion.getHeight();
                if (rawX >= left && rawX <= right && rawY >= top && rawY <= bottom) {
                    return true;
                }
            }
            return false;
        }
    }

    /**
     * A custom dialog that slides up from the bottom of the screen with animation. It supports
     * drag-to-dismiss functionality and ensures smooth dismissal animations without overlapping
     * dismiss calls. The dialog animates a specified view during show and dismiss operations.
     */
    public static class SlideDialog extends Dialog {
        /** Activity teardown must not leave a dismiss animation attached to the old window. */
        public void dismissWithoutAnimation() {
            if (animView != null) {
                animView.animate().setListener(null);
                animView.animate().cancel();
            }
            isDismissing = false;
            try { super.dismiss(); }
            catch (IllegalArgumentException ex) { app.morphe.extension.shared.utils.Logger.printDebug(() -> "Dialog window was already removed", ex); }
        }

        private View animView;
        private boolean isDismissing = false;
        private int duration;
        private final int screenHeight;

        /**
         * Constructs a new {@link SlideDialog} with the specified context.
         */
        public SlideDialog(@NonNull Context context) {
            super(context);
            screenHeight = context.getResources().getDisplayMetrics().heightPixels;
        }

        /**
         * Sets the view to animate during show and dismiss operations.
         */
        public void setAnimView(@NonNull View view) {
            this.animView = view;
        }

        /**
         * Sets the duration of the slide-in and slide-out animations.
         */
        public void setAnimationDuration(int duration) {
            this.duration = duration;
        }

        /**
         * Displays the dialog with a slide-up animation for the animated view, if set.
         */
        @Override
        public void show() {
            super.show();
            if (animView == null) return;

            animView.setTranslationY(screenHeight);
            animView.animate()
                    .translationY(0)
                    .setDuration(duration)
                    .setListener(null)
                    .start();
        }

        /**
         * Cancels the dialog, triggering a dismissal animation.
         */
        @Override
        public void cancel() {
            dismiss();
        }

        /**
         * Dismisses the dialog with a slide-down animation for the animated view, if set.
         * Ensures that dismissal is not triggered multiple times concurrently.
         */
        @Override
        public void dismiss() {
            if (isDismissing) return;
            isDismissing = true;

            Window window = getWindow();
            if (window == null) {
                super.dismiss();
                isDismissing = false;
                return;
            }

            WindowManager.LayoutParams params = window.getAttributes();
            float startDim = params != null ? params.dimAmount : 0f;

            // Animate dimming effect.
            ValueAnimator dimAnimator = ValueAnimator.ofFloat(startDim, 0f);
            dimAnimator.setDuration(duration);
            dimAnimator.addUpdateListener(animation -> {
                if (params != null) {
                    params.dimAmount = (float) animation.getAnimatedValue();
                    window.setAttributes(params);
                }
            });

            if (animView == null) {
                dimAnimator.addListener(new AnimatorListenerAdapter() {
                    @Override
                    public void onAnimationEnd(Animator animation) {
                        SlideDialog.super.dismiss();
                        isDismissing = false;
                    }
                });
                dimAnimator.start();
                return;
            }

            dimAnimator.start();
            animView.animate()
                    .translationY(screenHeight)
                    .setDuration(duration)
                    .setListener(new AnimatorListenerAdapter() {
                        @Override
                        public void onAnimationEnd(Animator animation) {
                            SlideDialog.super.dismiss();
                            isDismissing = false;
                        }
                    })
                    .start();
        }
    }
}
