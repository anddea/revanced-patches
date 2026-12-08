package app.morphe.patches.all.misc.display.edgetoedge

import app.morphe.patches.all.UniversalPatchStrings
import app.reseam.patch.patch

@Suppress("unused")
val edgeToEdgeDisplayPatch = patch(UniversalPatchStrings.disableEdgeToEdgeDisplay) {
    description(UniversalPatchStrings.disableEdgeToEdgeDisplayDescription)

    execute {
        manifest.edit {
            val compileSdkVersion = root["android:compileSdkVersion"]?.toIntOrNull()
            when {
                compileSdkVersion == null -> log.warn("Failed to check compileSdkVersion")
                compileSdkVersion < 35 ->
                    log.warn("This app may not be forcing edge to edge display (compileSdkVersion: $compileSdkVersion)")
            }
        }

        manifest.setAttributeInt("uses-sdk", "targetSdkVersion", 34)
    }
}
