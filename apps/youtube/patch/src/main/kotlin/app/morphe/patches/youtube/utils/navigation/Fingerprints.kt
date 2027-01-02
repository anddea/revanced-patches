package app.morphe.patches.youtube.utils.navigation

import app.morphe.patches.shared.ANYWHERE
import app.morphe.patches.shared.exactFlags
import app.morphe.patches.shared.mapping.ResourceType
import app.morphe.patches.shared.mapping.getResourceId
import app.morphe.patches.youtube.utils.YOUTUBE_PIVOT_BAR_CLASS_TYPE
import app.morphe.patches.youtube.utils.resourceid.bottomBarContainer
import app.morphe.patches.youtube.utils.resourceid.imageOnlyTab
import app.reseam.patch.classTarget
import app.reseam.patch.dex.AccessFlags
import app.reseam.patch.dex.Method
import app.reseam.patch.dex.Opcode
import app.reseam.patch.dex.descriptor
import app.reseam.patch.dex.isSet
import app.reseam.patch.dex.methodRef
import app.reseam.patch.dex.opcode
import app.reseam.patch.dex.typeRef
import app.reseam.patch.klass
import app.reseam.patch.method
import app.reseam.patch.methods
import app.reseam.patch.point
import app.reseam.patch.points

private const val ADD_ON_LAYOUT_CHANGE_LISTENER =
    "Landroid/view/View;->addOnLayoutChangeListener(Landroid/view/View${'$'}OnLayoutChangeListener;)V"

internal val ToolbarLayoutFingerprint = method("ToolbarLayoutFingerprint") {
    literals(getResourceId(ResourceType.ID, "toolbar_container"))
    opcode(Opcode.CHECK_CAST)
    // YouTube 21.51 makes the toolbar layout controller constructor PUBLIC instead of PROTECTED.
    custom {
        val flags = info.accessFlags.toInt()
        (flags == (AccessFlags.PROTECTED or AccessFlags.CONSTRUCTOR) ||
            flags == (AccessFlags.PUBLIC or AccessFlags.CONSTRUCTOR)) &&
                instructions.any {
                    it.opcode == Opcode.CHECK_CAST &&
                            it.typeRef == "Lcom/google/android/apps/youtube/app/ui/actionbar/MainCollapsingToolbarLayout;"
                }
    }
}

internal val ToolbarLayoutFingerprintMatch1 = ToolbarLayoutFingerprint.point {
    literal(getResourceId(ResourceType.ID, "toolbar_container"))
    then(within = ANYWHERE) { checkCast("Lcom/google/android/apps/youtube/app/ui/actionbar/MainCollapsingToolbarLayout;") }
}

/**
 * Matches to https://android.googlesource.com/platform/frameworks/support/+/9eee6ba/v7/appcompat/src/android/support/v7/widget/Toolbar.java#963
 */
internal val AppCompatToolbarBackButtonFingerprint = method("AppCompatToolbarBackButtonFingerprint") {
    inClass(klass("Landroid/support/v7/widget/Toolbar;"))
    flags(AccessFlags.PUBLIC or AccessFlags.FINAL)
    returns("Landroid/graphics/drawable/Drawable;")
    params()
    custom {
        info.accessFlags.toInt() == (AccessFlags.PUBLIC or AccessFlags.FINAL) &&
                // Leaves out the bridges the player type and navigation bar hooks add to the class.
                !name.startsWith("patch_")
    }
}

internal val InitializeButtonsFingerprint = method("InitializeButtonsFingerprint") {
    inClass(classTarget("PivotBarConstructorFingerprint class") { PivotBarConstructorFingerprint.method.classDef })
    flags(AccessFlags.PUBLIC or AccessFlags.FINAL)
    returns("V")
    strings("FEvideo_picker")
    custom { info.accessFlags.toInt() == (AccessFlags.PUBLIC or AccessFlags.FINAL) }
}

/**
 * Matches to the Enum class that looks up ordinal -> instance.
 */
// Only its class is used. Class queries leave out our own code.
internal val NavigationEnumFingerprint = klass("NavigationEnumFingerprint") {
    strings(
        "PIVOT_HOME",
        "TAB_SHORTS",
        "CREATION_TAB_LARGE",
        "PIVOT_SUBSCRIPTIONS",
        "TAB_ACTIVITY",
        "VIDEO_LIBRARY_WHITE",
        "INCOGNITO_CIRCLE",
    )
}

internal val PivotBarButtonsCreateDrawableViewFingerprint = method("PivotBarButtonsCreateDrawableViewFingerprint") {
    inClass(klass(YOUTUBE_PIVOT_BAR_CLASS_TYPE))
    flags(AccessFlags.PUBLIC or AccessFlags.FINAL)
    returns("Landroid/view/View;")
    // Only one view creation method has a Drawable parameter.
    param(0, "Landroid/graphics/drawable/Drawable;")
    custom { info.accessFlags.toInt() == (AccessFlags.PUBLIC or AccessFlags.FINAL) }
}

internal val PivotBarButtonsCreateResourceStyledViewFingerprint = method("PivotBarButtonsCreateResourceStyledViewFingerprint") {
    inClass(klass(YOUTUBE_PIVOT_BAR_CLASS_TYPE))
    flags(AccessFlags.PUBLIC or AccessFlags.FINAL)
    returns("Landroid/view/View;")
    paramCount(4)
    param(1, "Z")
    param(2, "I")
    custom {
        info.accessFlags.toInt() == (AccessFlags.PUBLIC or AccessFlags.FINAL) &&
                parameterTypes[0].startsWith("L") &&
                parameterTypes[3].startsWith("L")
    }
}

/**
 * 20.21+
 */
internal val PivotBarButtonsCreateResourceIntViewFingerprint = method("PivotBarButtonsCreateResourceIntViewFingerprint") {
    inClass(klass(YOUTUBE_PIVOT_BAR_CLASS_TYPE))
    flags(AccessFlags.PUBLIC or AccessFlags.FINAL)
    returns("Landroid/view/View;")
    // Only one view creation method has an int first parameter.
    param(0, "I")
    custom { info.accessFlags.toInt() == (AccessFlags.PUBLIC or AccessFlags.FINAL) }
}

internal val PivotBarButtonsViewSetSelectedFingerprint = method("PivotBarButtonsViewSetSelectedFingerprint") {
    inClass(klass(YOUTUBE_PIVOT_BAR_CLASS_TYPE))
    flags(AccessFlags.PUBLIC or AccessFlags.FINAL)
    returns("V")
    params("I", "Z")
    calls { name("setSelected") }
    custom { info.accessFlags.toInt() == (AccessFlags.PUBLIC or AccessFlags.FINAL) }
}

internal val PivotBarButtonsViewSetSelectedFingerprintMatch0 = PivotBarButtonsViewSetSelectedFingerprint.point {
    where { methodRef?.name == "setSelected" }
}

internal val PivotBarConstructorFingerprint = method("PivotBarConstructorFingerprint") {
    flags(AccessFlags.PUBLIC or AccessFlags.CONSTRUCTOR)
    strings("com.google.android.apps.youtube.app.endpoint.flags")
    custom { info.accessFlags.toInt() == (AccessFlags.PUBLIC or AccessFlags.CONSTRUCTOR) }
}

internal val ImageEnumConstructorFingerprint = method("ImageEnumConstructorFingerprint") {
    flags(AccessFlags.STATIC or AccessFlags.CONSTRUCTOR)
    strings("TAB_ACTIVITY_CAIRO")
    opcode(Opcode.SPUT_OBJECT)
    custom {
        info.accessFlags.toInt() == (AccessFlags.STATIC or AccessFlags.CONSTRUCTOR) &&
                // Don't match our extension code.
                !owner.startsWith("Lapp/morphe/") &&
                (indexOfFirstString("TAB_ACTIVITY_CAIRO")!! until instructions.size).any {
                    instructions[it].opcode == Opcode.SPUT_OBJECT
                }
    }
}

internal val ImageEnumConstructorFingerprintMatch1 = ImageEnumConstructorFingerprint.point {
    string("TAB_ACTIVITY_CAIRO")
    then(within = ANYWHERE) { opcode(Opcode.SPUT_OBJECT) }
}

internal val SetEnumMapFingerprint = methods("SetEnumMapFingerprint") {
    literals(getResourceId(ResourceType.DRAWABLE, "yt_fill_bell_black_24"))
    calls { owner("Ljava/lang/Integer;"); name("valueOf"); params("I"); returns("Ljava/lang/Integer;") }
    calls { owner("Ljava/util/EnumMap;"); name("put"); params("Ljava/lang/Enum;", "Ljava/lang/Object;"); returns("Ljava/lang/Object;") }
}

internal val SetEnumMapFingerprintMatch2 = SetEnumMapFingerprint.points {
    literal(getResourceId(ResourceType.DRAWABLE, "yt_fill_bell_black_24"))
    then(within = 10) { where { methodRef?.descriptor == "Ljava/lang/Integer;->valueOf(I)Ljava/lang/Integer;" } }
    then(within = 10) {
        where { methodRef?.descriptor == "Ljava/util/EnumMap;->put(Ljava/lang/Enum;Ljava/lang/Object;)Ljava/lang/Object;" }
    }
}

internal val InitializeBottomBarContainerFingerprint = method("InitializeBottomBarContainerFingerprint") {
    name("run")
    flags(AccessFlags.PUBLIC or AccessFlags.FINAL)
    returns("V")
    literals(getResourceId(ResourceType.ID, "bottom_bar_container"))
    calls { owner("Landroid/view/View;"); name("addOnLayoutChangeListener") }
    custom { info.accessFlags.toInt() == (AccessFlags.PUBLIC or AccessFlags.FINAL) }
}

internal val InitializeBottomBarContainerFingerprintMatch1 = InitializeBottomBarContainerFingerprint.point {
    literal(getResourceId(ResourceType.ID, "bottom_bar_container"))
    then(within = ANYWHERE) {
        opcode(Opcode.INVOKE_VIRTUAL)
        where { methodRef?.descriptor == ADD_ON_LAYOUT_CHANGE_LISTENER }
    }
}

internal const val YOUTUBE_MAIN_ACTIVITY_CLASS_TYPE = "Lcom/google/android/apps/youtube/app/watchwhile/MainActivity;"

internal val YouTubeMainActivityOnBackPressedFingerprint = method("YouTubeMainActivityOnBackPressedFingerprint") {
    inClass(klass(YOUTUBE_MAIN_ACTIVITY_CLASS_TYPE))
    name("onBackPressed")
    flags(AccessFlags.PUBLIC or AccessFlags.FINAL)
    returns("V")
    params()
    opcode(Opcode.RETURN_VOID)
    custom {
        info.accessFlags.toInt() == (AccessFlags.PUBLIC or AccessFlags.FINAL) &&
                instructions.any { it.opcode == Opcode.INVOKE_SUPER && it.methodRef?.name == "onBackPressed" }
    }
}

internal val ActionBarSearchResultsFingerprint = method("ActionBarSearchResultsFingerprint") {
    flags(AccessFlags.PUBLIC or AccessFlags.FINAL)
    returns("Landroid/view/View;")
    literals(
        getResourceId(ResourceType.LAYOUT, "action_bar_search_results_view_mic"),
        getResourceId(ResourceType.ID, "search_query"),
    )
    calls { owner("Landroid/view/View;"); name("setLayoutDirection"); params("I"); returns("V") }
    custom {
        info.accessFlags.toInt() == (AccessFlags.PUBLIC or AccessFlags.FINAL) &&
                instructions.any { it.opcode == Opcode.CHECK_CAST && it.typeRef == "Landroid/widget/TextView;" }
    }
}

internal val ActionBarSearchResultsFingerprintMatch1 = ActionBarSearchResultsFingerprint.point {
    literal(getResourceId(ResourceType.LAYOUT, "action_bar_search_results_view_mic"))
    then(within = ANYWHERE) { where { methodRef?.descriptor == "Landroid/view/View;->setLayoutDirection(I)V" } }
}

internal val legacyInitializeBottomBarContainerFingerprint = method("legacyInitializeBottomBarContainerFingerprint") {
    returns("V")
    flags(AccessFlags.PUBLIC or AccessFlags.FINAL)
    literals(bottomBarContainer)
    custom {
        info.accessFlags.toInt() == (AccessFlags.PUBLIC or AccessFlags.FINAL) &&
                AccessFlags.SYNTHETIC.isSet(classDef.info.accessFlags) &&
                indexOfLayoutChangeListenerInstruction(this) >= 0
    }
}

internal fun indexOfLayoutChangeListenerInstruction(method: Method) =
    method.indexOfFirstInstruction {
        opcode == Opcode.INVOKE_VIRTUAL &&
                methodRef?.descriptor == ADD_ON_LAYOUT_CHANGE_LISTENER
    } ?: -1

// The patch resolves this against the class of legacyPivotBarConstructorFingerprint.
internal val legacyInitializeButtonsFingerprint = method("legacyInitializeButtonsFingerprint") {
    inClass(classTarget("legacyPivotBarConstructorFingerprint class") { legacyPivotBarConstructorFingerprint.method.classDef })
    returns("V")
    flags(AccessFlags.PUBLIC or AccessFlags.FINAL)
    literals(imageOnlyTab)
    custom { info.accessFlags.toInt() == (AccessFlags.PUBLIC or AccessFlags.FINAL) }
}

/**
 * Resolves to the Enum class that looks up ordinal -> instance.
 */
internal val legacyNavigationEnumFingerprint = method("legacyNavigationEnumFingerprint") {
    exactFlags(AccessFlags.STATIC or AccessFlags.CONSTRUCTOR)
    stringsContaining(
        "PIVOT_HOME",
        "TAB_SHORTS",
        "CREATION_TAB_LARGE",
        "PIVOT_SUBSCRIPTIONS",
        "TAB_ACTIVITY",
        "VIDEO_LIBRARY_WHITE",
        "INCOGNITO_CIRCLE",
    )
}

internal val legacyPivotBarConstructorFingerprint = method("legacyPivotBarConstructorFingerprint") {
    exactFlags(AccessFlags.PUBLIC or AccessFlags.CONSTRUCTOR)
    stringsContaining("com.google.android.apps.youtube.app.endpoint.flags")
}
