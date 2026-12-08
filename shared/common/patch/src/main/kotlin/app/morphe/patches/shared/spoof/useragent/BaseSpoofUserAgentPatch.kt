package app.morphe.patches.shared.spoof.useragent

import app.reseam.patch.PatchRuntime
import app.reseam.patch.after
import app.reseam.patch.before
import app.reseam.patch.dex.Opcode
import app.reseam.patch.dex.stringValue
import app.reseam.patch.methods
import app.reseam.patch.patch
import app.reseam.patch.point
import app.reseam.patch.points
import app.reseam.patch.types.MethodRef

fun baseSpoofUserAgentPatch(packageName: String) = patch {
    execute {
        replaceUserAgentPackageName(packageName)

        apiStatsFingerprint.point { string(CLIENT_PACKAGE_NAME) }
            .next { invokeInterface { name("put") } }
            .captureArgumentAs("packageName", 2)
            .before { capture("packageName").assign(string(packageName)) }
    }
}

/**
 * Replaces the result of context.getPackageName() with [packageName], where it is used in a user agent string.
 */
internal fun PatchRuntime.replaceUserAgentPackageName(packageName: String) =
    methods("getPackageName in user agents") {
        calls(MethodRef("Landroid/content/Context;", "getPackageName", "()Ljava/lang/String;"))
        // Do not change the package name in methods that use resources, or for methods that use GmsCore.
        // Changing these package names will result in playback limitations,
        // particularly Android VR background audio only playback.
        custom { instructions.none { it.stringValue == "android.resource://" || it.stringValue == "gcore_" } }
    }.points {
        invoke(Opcode.INVOKE_VIRTUAL) {
            owner("Landroid/content/Context;")
            name("getPackageName")
            params()
            returns("Ljava/lang/String;")
        }
        then { opcode(Opcode.MOVE_RESULT_OBJECT) }
        // Only replace string builder usage.
        then { invokeVirtual { owner("Ljava/lang/StringBuilder;"); name("append"); params("Ljava/lang/String;") } }
    }.forEach {
        previous { opcode(Opcode.MOVE_RESULT_OBJECT) }.captureAs("packageName").after {
            capture("packageName").assign(string(packageName))
        }
    }
