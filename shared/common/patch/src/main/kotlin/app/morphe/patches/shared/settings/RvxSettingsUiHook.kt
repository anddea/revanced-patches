package app.morphe.patches.shared.settings

import app.morphe.extension.shared.settings.bindings.LegacySettingsImport
import app.morphe.extension.shared.settings.bindings.PreciseSlider
import app.morphe.extension.shared.settings.bindings.RvxSettingsUi
import app.morphe.extension.shared.settings.bindings.RvxWinterStyle
import app.reseam.patch.PatchRuntime
import app.reseam.patch.ExtClass
import app.reseam.patch.addMethod
import app.reseam.patch.after
import app.reseam.patch.before
import app.reseam.patch.field
import app.reseam.patch.klass
import app.reseam.patch.method
import app.reseam.patch.methods
import app.reseam.patch.point
import app.reseam.patch.points

private const val BUNDLE = "Lapp/reseam/runtime/ReseamBundle;"
private const val UI = "Lapp/reseam/runtime/ui/Ui;"
private const val JSON = "Lorg/json/JSONObject;"
private const val SLIDER_VIEW = "Lapp/reseam/runtime/ui/SliderView;"
private const val OPEN_PAGE = "Lapp/reseam/runtime/OpenPage;"

private object SliderPicker : ExtClass("app.reseam.runtime.SliderPicker") {
    val slider by field(SLIDER_VIEW)
}

private object AboutCard : ExtClass("app.reseam.runtime.AboutCardKt") {
    val aboutCard by static(UI, BUNDLE, returns = "Landroid/view/View;")
}

private object SettingsTransfer : ExtClass("app.reseam.runtime.SettingsTransferKt") {
    val applySettings by static("Landroid/app/Activity;", BUNDLE, JSON)
    val exportSettings by static("Landroid/app/Activity;", BUNDLE)
}


/** The settings host links these controls before installing the RVX hooks. */
fun PatchRuntime.installRvxSettingsUi(music: Boolean) {
    installSettingsSearch()
    installRvxSettingsAccent(music)
    val (winterLight, winterDark) = addWinterCardLogos(music)
    val winterHat = addWinterHat()

    SettingsScreen.settingsPage.target.point {
        invokeVirtual { owner(UI); name("topBar") }
    }.captureArgumentAs("title", 1).before {
        capture("title").assign(RvxSettingsUi.settingsTitle(param(0), param(2).callVirtual(OPEN_PAGE, "getId", "()Ljava/lang/String;"), capture("title")))
    }

    AboutCard.aboutCard.target.after {
        RvxSettingsUi.centerAbout(result, param(1), param(0), int(winterLight), int(winterDark), int(winterHat))
    }

    SettingsScreen.settingsPage.target.after {
        val page = result.callVirtual("Lapp/reseam/runtime/BuiltPage;", "getView", "()Landroid/view/View;")
        RvxWinterStyle.addSnow(page, param(0), param(1))
    }

    // Both the document picker and the paste dialog construct JSONObject before applying it.
    listOf("app.reseam.runtime.ImportSettings", SettingsTransfer.descriptor).forEach { owner ->
        klass(owner).methods("settings import JSON readers") {
            calls { owner(JSON); name("<init>"); params("Ljava/lang/String;") }
        }.points {
            invokeDirect { owner(JSON); name("<init>"); params("Ljava/lang/String;") }
        }.all.forEach { point ->
            point.captureArgumentAs("text", 1).before {
                capture("text").assign(LegacySettingsImport.restoreBraces(capture("text")))
            }
        }
    }
    SettingsTransfer.applySettings.target.before {
        param(2).assign(LegacySettingsImport.normalize(param(0), param(1), param(2)))
    }

    SettingsTransfer.exportSettings.target.point {
        invokeVirtual {
            owner("Landroid/content/Intent;")
            name("putExtra")
            params("Ljava/lang/String;", "Ljava/lang/String;")
        }
    }.captureArgumentAs("fileName", 2).before {
        capture("fileName").assign(RvxSettingsUi.exportFileName(param(0), param(1), capture("fileName")))
    }

    val slider = klass(SLIDER_VIEW)
    slider.classDef.addInterface(PreciseSlider.Controls.descriptor)
    val steps = slider.field("steps")
    val active = slider.field("active")
    val xOf = slider.method("xOf")
    val move = slider.method("move")
    slider.addMethod("patch_sliderActive", "()I") { returnValue(thisObject.field(active)) }
    slider.addMethod("patch_sliderSteps", "()I") { returnValue(thisObject.field(steps)) }
    slider.addMethod("patch_sliderX", "(I)F") { returnValue(thisObject.call(xOf, param(0))) }
    slider.addMethod("patch_sliderMove", "(IZ)V") {
        thisObject.call(move, param(0), param(1))
        returnVoid()
    }
    xOf.after { result.assign(PreciseSlider.mapX(thisObject, param(0), result)) }
    slider.method("onDraw").before { PreciseSlider.drawTicks(thisObject, param(0)) }

    SliderPicker.target.method("<init>").after {
        RvxSettingsUi.installPreciseSlider(param(0), param(1), thisObject.field(SliderPicker.slider))
    }
}
