package app.morphe.patches.youtube.utils.navigation

import app.morphe.patches.shared.ANYWHERE
import app.morphe.patches.youtube.utils.resourceid.ytFillBell
import app.reseam.patch.ExtMethod
import app.reseam.patch.FieldTarget
import app.reseam.patch.before
import app.reseam.patch.dex.fieldRef
import app.reseam.patch.dex.opcode
import app.reseam.patch.method
import app.reseam.patch.point
import app.reseam.patch.dex.Opcode

/** 21.39 stores icon maps assembled from pairs instead of adding entries with EnumMap.put(). */
private val NavigationIconMapStoreFingerprint = method("NavigationIconMapStoreFingerprint") {
    name("<clinit>")
    literals(ytFillBell)
    custom {
        instructions.any {
            it.opcode == Opcode.SPUT_OBJECT && it.fieldRef?.let { field ->
                field.definingClass == owner && field.fieldType == "Ljava/util/Map;"
            } == true
        }
    }
}

private val NavigationIconMapStoreFingerprintMatch1 = NavigationIconMapStoreFingerprint.point {
    literal(ytFillBell)
    then(within = ANYWHERE) {
        opcode(Opcode.SPUT_OBJECT)
        field { owner(NavigationIconMapStoreFingerprint.owner); type("Ljava/util/Map;") }
    }
}

/** Replace the completed map with a copy, so immutable app maps are supported too. */
internal fun hookNavigationIconMap(enumField: FieldTarget, callback: ExtMethod) =
    NavigationIconMapStoreFingerprintMatch1.captureAs("map", "Ljava/util/Map;").before {
        capture("map").assign(call(callback, capture("map"), staticField(enumField)))
    }
