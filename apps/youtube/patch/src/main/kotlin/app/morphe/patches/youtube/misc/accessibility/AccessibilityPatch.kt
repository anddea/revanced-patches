package app.morphe.patches.youtube.misc.accessibility

import app.morphe.patches.shared.exactFlags
import app.morphe.patches.youtube.utils.compatibility.Constants.COMPATIBILITY_YOUTUBE
import app.morphe.patches.youtube.utils.patch.PatchList.HIDE_ACCESSIBILITY_CONTROLS_DIALOG
import app.morphe.patches.youtube.utils.playservice.is_20_46_or_greater
import app.morphe.patches.youtube.utils.settings.settingsPatch
import app.reseam.patch.alwaysReturn
import app.reseam.patch.dex.AccessFlags
import app.reseam.patch.dex.Opcode
import app.reseam.patch.dex.opcode
import app.reseam.patch.dex.typeRef
import app.reseam.patch.klass
import app.reseam.patch.methodTarget
import app.reseam.patch.methods
import app.reseam.patch.patch
import app.reseam.patch.point
import app.reseam.patch.points

@Suppress("unused")
val accessibilityPatch = patch(HIDE_ACCESSIBILITY_CONTROLS_DIALOG.title) {
    description(HIDE_ACCESSIBILITY_CONTROLS_DIALOG.summary)
    compatibleWith(COMPATIBILITY_YOUTUBE)
    enabledByDefault(false)

    dependsOn(settingsPatch)

    execute {
        if (!is_20_46_or_greater) {
            val lifecycleObserverClass = methodTarget("playerAccessibilitySettingsEduController constructor") {
                playerAccessibilitySettingsEduControllerParentFingerprint.method.classDef.methods.first { it.name == "<init>" }
            }.points { opcode(Opcode.NEW_INSTANCE) }.all.last().instruction.typeRef!!

            klass(lifecycleObserverClass).methods("lifecycleObserver") {
                exactFlags(AccessFlags.PUBLIC or AccessFlags.FINAL)
                paramCount(1)
                opcode(Opcode.INVOKE_DIRECT)
            }.single().alwaysReturn()

            HIDE_ACCESSIBILITY_CONTROLS_DIALOG.markIncluded()
        } else {
            log.warn("\"Hide accessibility controls dialog\" is not supported in this version. Use YouTube 20.45 or earlier.")
        }
    }
}
