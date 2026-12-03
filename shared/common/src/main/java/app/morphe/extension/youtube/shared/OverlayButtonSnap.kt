package app.morphe.extension.youtube.shared

/** Chooses the boundary that leaves the larger visible portion of an edge button in view. */
internal object OverlayButtonSnap {
    fun nearestOffset(scroll: Int, maxScroll: Int, buttonOffsets: IntArray): Int {
        if (maxScroll <= 0) return 0
        val position = scroll.coerceIn(0, maxScroll)
        var nearest = 0
        var distance = position
        for (offset in buttonOffsets + maxScroll) {
            val candidate = offset.coerceIn(0, maxScroll)
            val candidateDistance = kotlin.math.abs(position - candidate)
            if (candidateDistance < distance || candidateDistance == distance && candidate < nearest) {
                nearest = candidate
                distance = candidateDistance
            }
        }
        return nearest
    }
}
