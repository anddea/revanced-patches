package app.morphe.patches.youtube.utils.engagement

import app.morphe.extension.youtube.patches.ads.bindings.AdsPatch
import app.morphe.extension.youtube.patches.player.bindings.PlayerPatch
import app.morphe.extension.youtube.shared.bindings.EngagementPanel
import app.morphe.patches.shared.inMorpheOrder
import app.morphe.patches.youtube.utils.extension.sharedExtensionPatch
import app.morphe.patches.youtube.utils.resourceid.sharedResourceIdPatch
import app.reseam.patch.CodeScope
import app.reseam.patch.ExtMethod
import app.reseam.patch.RunList
import app.reseam.patch.ValueRef
import app.reseam.patch.before
import app.reseam.patch.dex.Opcode
import app.reseam.patch.field
import app.reseam.patch.patch

private val panelIdField = EngagementPanelControllerFingerprintMatch8.field("panelIdField")

// The panel is checked for null right after it is cast, then read.
private val panelRead = EngagementPanelControllerFingerprintMatch5
    .previous { opcode(Opcode.CHECK_CAST) }
    .next { opcode(Opcode.IGET_OBJECT) }
    .captureArgumentAs("panel", 0)

private fun CodeScope.panelId() = capture("panel").field(panelIdField)

private class PanelIdHook(val hook: ExtMethod, val hide: CodeScope.(panelId: ValueRef) -> ValueRef)

private val panelIdHooks = RunList<PanelIdHook>()

private val morpheOrder = listOf(PlayerPatch.disableAutoPlayerPopupPanel, AdsPatch.hidePlayerPopupAds)

val engagementPanelHookPatch = patch {
    dependsOn(
        sharedExtensionPatch,
        sharedResourceIdPatch,
    )

    execute {
        EngagementPanelUpdateFingerprint.before { EngagementPanel.hide() }
    }

    // A hidden panel never sets the id.
    afterDependents {
        panelIdHooks.values.inMorpheOrder(morpheOrder) { it.hook }.forEach {
            panelRead.before { whenTrue(it.hide(this, panelId())) { returnNull() } }
        }
        panelRead.before { EngagementPanel.setId(panelId()) }
    }
}

/**
 * Hides the engagement panel being built when [hide], a call to [hook], returns true for its panel id.
 */
internal fun addEngagementPanelIdHook(hook: ExtMethod, hide: CodeScope.(panelId: ValueRef) -> ValueRef) =
    panelIdHooks.add(PanelIdHook(hook, hide))
