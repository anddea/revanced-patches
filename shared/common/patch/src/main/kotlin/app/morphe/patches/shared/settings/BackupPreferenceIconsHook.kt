package app.morphe.patches.shared.settings

import app.morphe.extension.shared.settings.bindings.BackupPreferenceIcons
import app.reseam.patch.ExtClass
import app.reseam.patch.PatchRuntime
import app.reseam.patch.after
import app.reseam.patch.dex.Opcode
import app.reseam.patch.point

private const val VECTOR_IMAGE = "Lapp/reseam/runtime/ui/VectorImage;"

internal object SettingsScreen : ExtClass("app.reseam.runtime.SettingsScreenKt") {
    val settingsPage by static(
        "Lapp/reseam/runtime/ReseamBundle;",
        "Lapp/reseam/runtime/ui/Ui;",
        "Lapp/reseam/runtime/OpenPage;",
        "Lapp/reseam/runtime/kotlin/jvm/functions/Function0;",
        "Lapp/reseam/runtime/kotlin/jvm/functions/Function1;",
        "Lapp/reseam/runtime/kotlin/jvm/functions/Function0;",
        "Lapp/reseam/runtime/kotlin/jvm/functions/Function1;",
        "Lapp/reseam/runtime/kotlin/jvm/functions/Function0;",
        returns = "Lapp/reseam/runtime/BuiltPage;",
    )
}

/** The backup rows are built by Reseam and do not read icons from the bundle's settings schema. */
fun PatchRuntime.installBackupPreferenceIcons() {
    for (action in listOf("UPLOAD", "DOWNLOAD", "CLIPBOARD")) {
        SettingsScreen.settingsPage.target.point {
            opcode(Opcode.SGET_OBJECT)
            field { owner("app.reseam.runtime.ui.Icons"); name(action); type(VECTOR_IMAGE) }
        }.captureAs("icon", VECTOR_IMAGE).after {
            capture("icon").assign(BackupPreferenceIcons.select(capture("icon"), param(0), string(action)))
        }
    }
}
