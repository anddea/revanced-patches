package app.morphe.patches.shared.webview

import app.reseam.patch.method

internal val webViewHostActivityOnCreateFingerprint = method("webViewHostActivityOnCreateFingerprint") {
    returns("V")
    params("Landroid/os/Bundle;")
    name("onCreate")
    custom { owner.endsWith("/WebViewHostActivity;") }
}