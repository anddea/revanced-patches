package app.morphe.patches.music.utils.webview

import app.morphe.patches.music.utils.extension.sharedExtensionPatch
import app.morphe.patches.shared.webview.webViewPatch

val webViewPatch = webViewPatch(
    block = {
        dependsOn(sharedExtensionPatch)
    },
    targetActivityFingerprint = carAppPermissionActivityOnCreateFingerprint,
)
