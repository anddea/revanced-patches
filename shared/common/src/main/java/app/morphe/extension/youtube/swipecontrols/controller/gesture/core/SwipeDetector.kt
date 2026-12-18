package app.morphe.extension.youtube.swipecontrols.controller.gesture.core

import android.view.MotionEvent
import kotlin.math.abs
import kotlin.math.pow

/**
 * describes a class that can detect swipes and their directionality
 */
interface SwipeDetector {
    /**
     * the currently detected swipe
     */
    val currentSwipe: SwipeDirection

    /**
     * submit a onScroll event for swipe detection
     *
     * @param from start event
     * @param to end event
     * @param distanceX horizontal scroll distance
     * @param distanceY vertical scroll distance
     */
    fun submitForSwipe(
        from: MotionEvent,
        to: MotionEvent,
        distanceX: Float,
        distanceY: Float,
    )

    /**
     * reset the swipe detection
     */
    fun resetSwipe()

    /**
     * direction of a swipe
     */
    enum class SwipeDirection {
        /**
         * swipe has no direction or no swipe
         */
        NONE,

        /**
         * swipe along the X- Axes
         */
        HORIZONTAL,

        /**
         * swipe along the Y- Axes
         */
        VERTICAL,
    }
}

/**
 * Classifies a movement by its dominant axis.
 *
 * @param horizontalDominance how many times larger than the vertical movement the horizontal movement must be
 * to count as [SwipeDetector.SwipeDirection.HORIZONTAL]. Movement between the two axes is ambiguous
 * and is reported as [SwipeDetector.SwipeDirection.NONE]. The default of 1 never reports an ambiguous movement.
 */
fun classifySwipe(
    deltaX: Float,
    deltaY: Float,
    horizontalDominance: Float = 1f,
): SwipeDetector.SwipeDirection {
    val absoluteX = abs(deltaX)
    val absoluteY = abs(deltaY)

    return when {
        absoluteY > absoluteX -> SwipeDetector.SwipeDirection.VERTICAL
        absoluteX >= absoluteY * horizontalDominance -> SwipeDetector.SwipeDirection.HORIZONTAL
        else -> SwipeDetector.SwipeDirection.NONE
    }
}

/**
 * detector that can detect swipes and their directionality
 *
 * @param swipeMagnitudeThreshold minimum magnitude before a swipe is detected as such
 * @param horizontalDominance see [classifySwipe]. Read for every movement, because the Shorts surface differs.
 */
class SwipeDetectorImpl(
    private val swipeMagnitudeThreshold: Double,
    private val horizontalDominance: () -> Float = { 1f },
) : SwipeDetector {
    override var currentSwipe = SwipeDetector.SwipeDirection.NONE

    override fun submitForSwipe(
        from: MotionEvent,
        to: MotionEvent,
        distanceX: Float,
        distanceY: Float,
    ) {
        submitDisplacement(to.x - from.x, to.y - from.y)
    }

    internal fun submitDisplacement(x: Float, y: Float) {
        if (currentSwipe == SwipeDetector.SwipeDirection.NONE) {
            // no swipe direction was detected yet, try to detect one
            // if the user did not swipe far enough, we cannot detect what direction they swiped
            // so we wait until a greater distance was swiped
            // NOTE: sqrt() can be high- cost, so using squared magnitudes here
            val swipeMagnitudeSquared = abs(x).pow(2) + abs(y).pow(2)
            if (swipeMagnitudeSquared > swipeMagnitudeThreshold.pow(2)) {
                currentSwipe = classifySwipe(x, y, horizontalDominance())
            }
        }
    }

    override fun resetSwipe() {
        currentSwipe = SwipeDetector.SwipeDirection.NONE
    }
}
