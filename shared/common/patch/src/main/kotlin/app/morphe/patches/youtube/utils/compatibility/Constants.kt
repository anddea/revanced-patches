package app.morphe.patches.youtube.utils.compatibility

import app.reseam.patch.invoke

object Constants {
    const val YOUTUBE_PACKAGE_NAME = "com.google.android.youtube"

    val COMPATIBILITY_YOUTUBE = YOUTUBE_PACKAGE_NAME(
        "21.51.370",
        "21.45.90",
        "21.39.525",
        "21.13.164",
        "20.21.37",
        "20.05.46",
        "19.28.42",
    )

    val COMPATIBILITY_YOUTUBE_RELOAD_VIDEO = COMPATIBILITY_YOUTUBE
}
