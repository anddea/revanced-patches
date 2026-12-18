/*
 * Copyright (C) 2026 lavinhoque33
 * Licensed under the GNU General Public License v3.0.
 */

package app.morphe.patches.music.flyoutmenu.components

import app.morphe.extension.music.patches.flyout.bindings.FlyoutPatch
import app.morphe.patches.shared.misc.fix.proto.ProtobufClassParseByteArrayWithRegistryFingerprint
import app.morphe.patches.shared.misc.fix.proto.protoDefaultInstanceFingerprintMatch0
import app.reseam.patch.addMethod
import app.reseam.patch.before
import app.reseam.patch.dex.AccessFlags
import app.reseam.patch.dex.Method
import app.reseam.patch.dex.opcode
import app.reseam.patch.dex.Opcode
import app.reseam.patch.dex.methodRef
import app.reseam.patch.dex.typeRef
import app.reseam.patch.klass
import app.reseam.patch.method
import app.reseam.patch.methodTarget
import app.reseam.patch.point

private const val ITEM_FACTORY =
    $$"Lapp/morphe/extension/music/patches/flyout/FlyoutPatch$ItemFactory;"
private const val REGISTRY = "Lcom/google/protobuf/ExtensionRegistryLite;"

private val menuSheetFactory = method("Music menu sheet factory") {
    strings("MUSIC_MENU_BOTTOM_SHEET_FRAGMENT_TAG")
    params()
}

/** The sheet's loop converts menu item protobufs into adapter rows. */
private fun Method.isRowProvider(): Boolean {
    if (isStatic || parameterTypes.isNotEmpty() || returnType.length == 1) return false
    val code = instructions
    val iterator = code.indexOfFirst {
        it.opcode == Opcode.INVOKE_INTERFACE && it.methodRef?.name == "iterator"
                && it.methodRef?.definingClass == "Ljava/util/List;"
    }
    if (iterator < 0) return false
    val next = code.indices.firstOrNull {
        it > iterator && code[it].opcode == Opcode.INVOKE_INTERFACE && code[it].methodRef?.name == "next"
    } ?: return false
    val cast = code.indices.firstOrNull { it > next && code[it].opcode == Opcode.CHECK_CAST } ?: return false
    return code.drop(cast + 1).any { it.opcode == Opcode.INVOKE_VIRTUAL && it.methodRef?.name == "add" }
}

private val menuRows = methodTarget("Music menu sheet rows") {
    val fragments = menuSheetFactory.method.classDef.methods.flatMap { it.instructions }
        .filter { it.opcode == Opcode.NEW_INSTANCE }.mapNotNull { it.typeRef }.distinct()
    fragments.firstNotNullOf { type -> bytecode.findClass(type)?.methods?.firstOrNull { it.isRowProvider() } }
}

/** Port of Lavin's menu-list hook. Resolve the factory before mutating the app. */
internal fun installDownloadItem() {
    val iterator = menuRows.point {
        invokeInterface { owner("Ljava/util/List;"); name("iterator") }
    }
    val itemType = iterator.next { invokeInterface { name("next") } }
        .next { opcode(Opcode.CHECK_CAST) }.instruction.typeRef!!
    val item = klass(itemType)
    val defaultItem = protoDefaultInstanceFingerprintMatch0(itemType).field()
    val parser = ProtobufClassParseByteArrayWithRegistryFingerprint
    // Resolve the parser before adding the bridge and list hook.
    parser.method
    item.classDef.addInterface(ITEM_FACTORY)
    item.addMethod("rvxWithBytes", "([B)Ljava/lang/Object;", AccessFlags.PUBLIC) {
        returnValue(call(parser, staticField(defaultItem), param(0),
            callStatic(REGISTRY, "getGeneratedRegistry", "()$REGISTRY")))
    }
    iterator.captureArgumentAs("items", 0).before {
        val items = capture("items")
        items.assign(FlyoutPatch.withDownloadItem(items))
    }
}
