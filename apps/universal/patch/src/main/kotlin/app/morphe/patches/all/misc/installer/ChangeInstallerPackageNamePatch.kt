package app.morphe.patches.all.misc.installer

import app.morphe.patches.all.UniversalPatchStrings
import app.reseam.patch.Type
import app.reseam.patch.types.MethodRef
import app.reseam.patch.dex.Opcode
import app.reseam.patch.dex.buildInstructions
import app.reseam.patch.dex.methodRef
import app.reseam.patch.dex.opcode
import app.reseam.patch.dex.regA
import app.reseam.patch.dex.returnType
import app.reseam.patch.methods
import app.reseam.patch.patch
import app.reseam.patch.points

private const val GOOGLE_PLAY_STORE_PACKAGE = "com.android.vending"
private const val PACKAGE_INSTALLER_PACKAGE_SOURCE_STORE = 2

/**
 * Replaces both legacy and modern package-manager installer-source results with Google Play.
 *
 * Android exposes the installer through [PackageManager.getInstallerPackageName] on older
 * releases and through [InstallSourceInfo] on newer releases, so all corresponding queries must
 * be patched for app-side store-install checks to see a consistent source.
 */
private val installerQueries = listOf(
    MethodRef("Landroid/content/pm/PackageManager;", "getInstallerPackageName", "(Ljava/lang/String;)Ljava/lang/String;"),
    MethodRef("Landroid/content/pm/InstallSourceInfo;", "getInstallingPackageName", "()Ljava/lang/String;"),
    MethodRef("Landroid/content/pm/InstallSourceInfo;", "getInitiatingPackageName", "()Ljava/lang/String;"),
    MethodRef("Landroid/content/pm/InstallSourceInfo;", "getPackageSource", "()I"),
)

@Suppress("unused")
val changeInstallerPackageNamePatch = patch(UniversalPatchStrings.changeInstallerPackageName) {
    description(UniversalPatchStrings.changeInstallerPackageNameDescription)

    execute {
        installerQueries.forEach { query ->
            val returnsInt = query.returnType == Type.Int
            methods("installerQuery") { calls(query) }
                .points("installerQuery") { where { opcode == Opcode.INVOKE_VIRTUAL && methodRef == query } }
                .forEach {
                    val instructions = method.method.instructions
                    val result = instructions.getOrNull(index + 1) ?: return@forEach
                    val expected = if (returnsInt) Opcode.MOVE_RESULT else Opcode.MOVE_RESULT_OBJECT
                    if (result.opcode != expected) return@forEach
                    val register = result.regA ?: return@forEach
                    val replacement = buildInstructions {
                        if (returnsInt) constInt(register, PACKAGE_INSTALLER_PACKAGE_SOURCE_STORE)
                        else constString(register, GOOGLE_PLAY_STORE_PACKAGE)
                    }.single()
                    method.method.replaceInstruction(index + 1, replacement)
                    method.method.replaceInstruction(index, replacement)
                }
        }
    }
}
