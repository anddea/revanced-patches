package app.morphe.patches.shared.settings

import app.morphe.extension.shared.settings.bindings.AppearancePreviews
import app.reseam.patch.ExtClass
import app.reseam.patch.addMethod
import app.reseam.patch.before
import app.reseam.patch.klass
import app.reseam.patch.method
import app.reseam.patch.point

private const val CHOICE = $$"Lapp/reseam/runtime/SchemaSetting$Choice;"
private const val OPTION = $$"Lapp/reseam/runtime/SchemaSetting$Choice$Option;"
private const val STRING = "Ljava/lang/String;"

private object ChoiceRows : ExtClass("app.reseam.runtime.SettingRows") {
    val ui by field("Lapp/reseam/runtime/ui/Ui;")
}

internal fun installAppearancePreviews(music: Boolean) {
    // Bridge the runtime's internal option type without relying on translated labels or reflection.
    klass(OPTION).apply {
        classDef.addInterface(AppearancePreviews.Option.descriptor)
        addMethod("patch_previewValue", "()$STRING") {
            returnValue(thisObject.callVirtual(OPTION, "getValue", "()$STRING"))
        }
    }

    ChoiceRows.target.method($$"choice$lambda$1").point {
        invokeVirtual { owner($$"app.reseam.runtime.ui.BrandDialog$Builder"); name("choices") }
    }.captureArgumentAs("titles", 1).before {
        val setting = param(1)
        val options = setting.callVirtual(CHOICE, "getOptions", "()Ljava/util/List;")
        val key = setting.callVirtual(CHOICE, "getKey", "()$STRING")
        val titles = capture("titles")
        titles.assign(AppearancePreviews.labels(titles, options, key, param(0).field(ChoiceRows.ui), bool(music)))
    }
}
