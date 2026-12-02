package app.morphe.patches.shared.settings

import app.morphe.extension.shared.settings.bindings.RvxSettingsAccent
import app.reseam.patch.addMethod
import app.reseam.patch.after
import app.reseam.patch.before
import app.reseam.patch.dex.AccessFlags
import app.reseam.patch.field
import app.reseam.patch.klass
import app.reseam.patch.method
import app.reseam.patch.point
import app.reseam.patch.types.NewField

private const val COLORS = "Lapp/reseam/runtime/ui/Colors;"
private const val BUNDLE = "Lapp/reseam/runtime/ReseamBundle;"
private const val UI = "Lapp/reseam/runtime/ui/Ui;"

internal fun installRvxSettingsAccent() {
    val ui = klass("app.reseam.runtime.ui.Ui")
    val fieldName = "patch_rvxColors"
    ui.classDef.addField(NewField(fieldName, COLORS, AccessFlags.PUBLIC.toUInt()))
    val colors = ui.field(fieldName)
    ui.method("getColors").before {
        val custom = thisObject.field(colors)
        whenNotNull(custom) { returnValue(custom) }
    }
    val session = klass("app.reseam.runtime.SettingsSession")
    val bundle = session.field("bundle")
    val refresher = RvxSettingsAccent.Refresher.descriptor
    val theme = session.method("theme")
    theme.point {
        invokeVirtual { owner(BUNDLE); name("ui") }
    }.next { resultOf() }.captureAs("ui", UI).after {
        val settingsUi = capture("ui")
        val custom = RvxSettingsAccent.palette(thisObject.field(bundle), settingsUi)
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
