package app.morphe.patches.shared.settings

import app.morphe.extension.shared.settings.bindings.RvxSettingsAccent
import app.reseam.patch.addMethod
import app.reseam.patch.after
import app.reseam.patch.before
import app.reseam.patch.dex.AccessFlags
import app.reseam.patch.field
import app.reseam.patch.klass
import app.reseam.patch.method
import app.reseam.patch.types.NewField

private const val COLORS = "Lapp/reseam/runtime/ui/Colors;"

internal fun installRvxSettingsAccent(music: Boolean) {
    val ui = klass("app.reseam.runtime.ui.Ui")
    val fieldName = "patch_rvxColors"
    ui.classDef.addField(NewField(fieldName, COLORS, AccessFlags.PUBLIC.toUInt()))
    val colors = ui.field(fieldName)
    ui.method("getColors").before {
        val custom = thisObject.field(colors)
        whenNotNull(custom) { returnValue(custom) }
    }
    val session = klass("app.reseam.runtime.SettingsSession")
    val refresher = RvxSettingsAccent.Refresher.descriptor
    val theme = session.method("theme")
    // Custom screens use the same bundle UI factory as settings. Apply the palette there
    // so pickers and dialogs inherit the selected settings colors too.
    klass("app.reseam.runtime.ReseamBundle").method("ui").after {
        val settingsUi = result
        val custom = RvxSettingsAccent.palette(thisObject, settingsUi, bool(music))
        whenNotNull(custom) {
            settingsUi.set(colors, newInstance(COLORS, "(Lorg/json/JSONObject;)V", custom))
        }
    }
    session.classDef.addInterface(refresher)
    session.addMethod("patch_refreshAccent", "()V") {
        thisObject.call(theme)
        returnVoid()
    }
    session.method("<init>").after {
        RvxSettingsAccent.watch(param(3), param(0), thisObject.cast(refresher))
    }
}
