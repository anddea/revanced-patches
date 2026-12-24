package app.morphe.patches.music.utils.webview

import app.reseam.patch.klass
import app.reseam.patch.method

internal val carAppPermissionActivityOnCreateFingerprint = method("carAppPermissionActivityOnCreateFingerprint") {
    inClass(klass("Landroidx/car/app/CarAppPermissionActivity;"))
    returns("V")
    params("Landroid/os/Bundle;")
    name("onCreate")
}
