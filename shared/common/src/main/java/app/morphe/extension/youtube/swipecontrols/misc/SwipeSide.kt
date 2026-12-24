/*
 * Copyright (C) 2026 lavinhoque33
 * Licensed under the GNU General Public License v3.0.
 * Written by lavinhoque33, 2026-12-04.
 */

package app.morphe.extension.youtube.swipecontrols.misc

/**
 * A side of the player as the user sees it. Touches arrive in screen coordinates, so a side never mirrors
 * with the layout direction.
 */
enum class SwipeSide {
    LEFT,
    RIGHT;

    /** The other side. */
    val opposite: SwipeSide
        get() = if (this == LEFT) RIGHT else LEFT
}
