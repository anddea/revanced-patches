package app.morphe.patches.shared.settings

import app.reseam.patch.PatchRuntime
import app.reseam.patch.Type
import app.reseam.patch.klass
import app.reseam.patch.method
import app.reseam.patch.point
import app.reseam.patch.redirectTo
import app.reseam.patch.settings.Reseam

// androidx keeps the class name, R8 renames performClick.
private val preferencePerformClick = method("preferencePerformClick") {
    inClass(klass("androidx.preference.Preference"))
    params()
    returns(Type.Void)
    calls { owner("android.content.Context"); name("startActivity") }
}

/** A tapped preference row whose `<intent>` is marked with `opensSettings()` opens the settings screen. */
fun PatchRuntime.openSettingsFromPreferenceIntents() {
    preferencePerformClick.point { invokeVirtual { name("startActivity") } }
        .redirectTo(Reseam.startActivity)
}
