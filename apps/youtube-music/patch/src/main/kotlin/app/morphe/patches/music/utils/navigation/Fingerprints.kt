package app.morphe.patches.music.utils.navigation

import app.morphe.patches.shared.exactFlags
import app.reseam.patch.dex.AccessFlags
import app.reseam.patch.dex.Opcode
import app.reseam.patch.dex.methodRef
import app.reseam.patch.dex.opcode
import app.reseam.patch.klass
import app.reseam.patch.method
import app.reseam.patch.point
import app.reseam.patch.points

internal val tabLayoutViewSetSelectedFingerprint = method("tabLayoutViewSetSelectedFingerprint") {
    inClass(klass("Lcom/google/android/material/tabs/TabLayout;"))
    returns("V")
    exactFlags(AccessFlags.PRIVATE or AccessFlags.FINAL)
    params("I")
    custom {
        listOf("getChildAt", "setActivated").all { name ->
            instructions.any { it.opcode == Opcode.INVOKE_VIRTUAL && it.methodRef?.name == name }
        }
    }
}

internal val tabLayoutChildAt = tabLayoutViewSetSelectedFingerprint.point {
    invokeVirtual { name("getChildAt") }
}

internal val tabLayoutSetActivated = tabLayoutViewSetSelectedFingerprint.points {
    invokeVirtual { name("setActivated") }
}
