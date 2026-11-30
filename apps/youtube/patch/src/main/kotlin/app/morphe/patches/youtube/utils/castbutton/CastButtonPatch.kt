package app.morphe.patches.youtube.utils.castbutton

import app.morphe.extension.youtube.patches.general.bindings.GeneralPatch
import app.morphe.extension.youtube.patches.utils.bindings.CastButtonPatch
import app.morphe.extension.youtube.patches.utils.bindings.PatchStatus
import app.morphe.patches.youtube.utils.playservice.is_21_04_or_greater
import app.morphe.patches.youtube.utils.playservice.versionCheckPatch
import app.morphe.patches.youtube.utils.resourceid.sharedResourceIdPatch
import app.reseam.patch.after
import app.reseam.patch.alwaysReturn
import app.reseam.patch.before
import app.reseam.patch.klass
import app.reseam.patch.method
import app.reseam.patch.patch
import app.reseam.patch.point

val castButtonPatch = patch {
    dependsOn(sharedResourceIdPatch, versionCheckPatch)

    execute {
        klass("Landroidx/mediarouter/app/MediaRouteButton;").method("setVisibility").before {
            param(0).assign(CastButtonPatch.hideCastButton(param(0)))
        }
    }
}

internal fun hookToolBarCastButton() {
    val setShowAsAction = MenuItemInitializeFingerprint.point { invoke { name("setShowAsAction") } }
    if (is_21_04_or_greater) {
        // YouTube 21.04+ keeps the MenuItem register in the setShowAsAction invoke.
        setShowAsAction.captureArgumentAs("menuItem", 0).before {
            GeneralPatch.hideCastButtonMenuItem(capture("menuItem"))
        }

        ModernMenuItemVisibilityFingerprint.point { invoke { name("setVisible") } }
            .captureArgumentAs("visible", 1)
            .before { capture("visible").assign(GeneralPatch.hideCastButtonVisibility(capture("visible"))) }
    } else {
        setShowAsAction.after { GeneralPatch.hideCastButtonMenuItem(param(0).cast("Landroid/view/MenuItem;")) }
        MenuItemVisibilityFingerprint.before { param(0).assign(GeneralPatch.hideCastButtonVisibility(param(0))) }
    }
    PatchStatus.ToolBarComponents.target.alwaysReturn(true)
}
