package app.morphe.patches.youtube.utils.webview

import app.reseam.patch.klass
import app.reseam.patch.method

internal val vrWelcomeActivityOnCreateFingerprint = method("vrWelcomeActivityOnCreateFingerprint") {
    inClass(klass("Lcom/google/android/libraries/youtube/player/features/gl/vr/VrWelcomeActivity;"))
    name("onCreate")
    returns("V")
    params("Landroid/os/Bundle;")
}
