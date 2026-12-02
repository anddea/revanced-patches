package app.morphe.patches.music.utils.mainactivity

import app.reseam.patch.method

// YouTube Music 9.40 moved both strings out of MusicActivity.onCreate,
// so the launcher activity class itself is accepted as well.
private const val MUSIC_ACTIVITY_CLASS_DESCRIPTOR =
    "Lcom/google/android/apps/youtube/music/activities/MusicActivity;"

internal val mainActivityFingerprint = method("mainActivityFingerprint") {
    returns("V")
    params("Landroid/os/Bundle;")
    name("onCreate")
    custom {
        owner.endsWith("Activity;") && (
                owner == MUSIC_ACTIVITY_CLASS_DESCRIPTOR || (
                        indexOfFirstString("android.intent.action.MAIN") != null &&
                                indexOfFirstString("FEmusic_home") != null
                        )
                )
    }
}
