package app.morphe.patches.shared.settings

import app.morphe.extension.shared.settings.bindings.SettingsSearchUi
import app.reseam.patch.addMethod
import app.reseam.patch.after
import app.reseam.patch.field
import app.reseam.patch.klass
import app.reseam.patch.method
import app.reseam.patch.point

private const val SESSION = "Lapp/reseam/runtime/SettingsSession;"
private const val SHOWN = "Lapp/reseam/runtime/SettingsSession\$Shown;"
private const val PAGE = "Lapp/reseam/runtime/BuiltPage;"
private const val SCROLL = "Landroid/widget/ScrollView;"

internal fun installSettingsSearch() {
    // Runtime lambdas use Reseam's own relocated Kotlin Function1.
    val callback = "Lapp/reseam/runtime/kotlin/jvm/functions/Function1;"
    SettingsSearchUi.openPage.implement {
        param(0).cast(callback).callInterface(callback, "invoke", "(Ljava/lang/Object;)Ljava/lang/Object;", param(1))
        returnVoid()
    }
    // Install after the page is complete; the runtime owns result navigation and highlighting.
    SettingsScreen.settingsPage.target.after {
        SettingsSearchUi.install(result.callVirtual(PAGE, "getScroll", "()$SCROLL"), param(0), param(1), param(4))
    }

    val session = klass(SESSION)
    val shown = session.field("shown")
    session.addMethod("patch_leaveSearch", "()Z") {
        val current = thisObject.field(shown)
        whenNotNull(current) {
            val page = current.callVirtual(SHOWN, "getPage", "()$PAGE")
            returnValue(SettingsSearchUi.leaveSearch(page.callVirtual(PAGE, "getScroll", "()$SCROLL")))
        }
        returnValue(bool(false))
    }
    klass("app.reseam.runtime.SettingsPanel").method("back").point {
        invokeVirtual { owner("app.reseam.runtime.PanelState\$Visible"); name("getSession") }
    }.next { resultOf() }.captureAs("session", SESSION).after {
        whenTrue(capture("session").callVirtual(SESSION, "patch_leaveSearch", "()Z")) { returnVoid() }
    }
}
