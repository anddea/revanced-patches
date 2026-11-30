package app.morphe.patches.youtube.player.descriptions

import app.reseam.patch.dex.AccessFlags
import app.reseam.patch.dex.Method
import app.reseam.patch.dex.Opcode
import app.reseam.patch.dex.fieldRef
import app.reseam.patch.dex.methodRef
import app.reseam.patch.dex.opcode
import app.reseam.patch.method
import app.reseam.patch.methods

/**
 * This fingerprint is compatible with YouTube v18.35.xx~
 * Nonetheless, the patch works in YouTube v19.05.xx~
 */
internal val textViewComponentFingerprint = method("textViewComponentFingerprint") {
    returns("V")
    opcode(Opcode.CMPL_FLOAT)
    calls { name("setTextIsSelectable") }
    custom { indexOfTextIsSelectableInstruction(this) >= 0 }
}

internal fun indexOfTextIsSelectableInstruction(method: Method) =
    method.indexOfFirstInstruction {
        val reference = methodRef
        opcode == Opcode.INVOKE_VIRTUAL &&
                reference?.name == "setTextIsSelectable" &&
                reference.definingClass != "Landroid/widget/TextView;"
    } ?: -1

private val timelineMarkerTypeFingerprint = methods("timelineMarkerTypeFingerprint") {
    name("<clinit>")
    strings("AD_MARKER", "LIVE_AD_MARKER", "HEATMAP_MARKER")
}

private fun addTimelineMarkersFingerprint(markerType: String) = methods("addTimelineMarkersFingerprint") {
    flags(AccessFlags.PUBLIC or AccessFlags.FINAL)
    returns("V")
    paramCount(3)
    param(0, "Ljava/lang/String;")
    calls {
        owner("Ljava/util/Map;")
        name("containsKey")
        params("Ljava/lang/Object;")
        returns("Z")
    }
    calls {
        owner("Lj$/util/DesugarCollections;")
        name("synchronizedMap")
        params("Ljava/util/Map;")
        returns("Ljava/util/Map;")
    }
    custom {
        parameterTypes.drop(1).all { it.startsWith("L") } && instructions.any {
            it.opcode == Opcode.SGET_OBJECT && it.fieldRef?.let { field ->
                field.definingClass == markerType && field.fieldType == markerType
            } == true
        }
    }
}

internal fun findAddTimelineMarkers() = timelineMarkerTypeFingerprint.all.singleOrNull()?.let {
    addTimelineMarkersFingerprint(it.owner).all.singleOrNull()
}
