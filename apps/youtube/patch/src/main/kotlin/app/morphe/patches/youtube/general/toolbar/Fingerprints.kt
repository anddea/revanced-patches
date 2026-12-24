package app.morphe.patches.youtube.general.toolbar

import app.morphe.patches.shared.ANYWHERE
import app.morphe.patches.shared.exactFlags
import app.morphe.patches.shared.mapping.ResourceType
import app.morphe.patches.shared.mapping.getResourceId
import app.morphe.patches.shared.paramsLike
import app.morphe.patches.shared.returnsLike
import app.morphe.patches.youtube.utils.resourceid.actionBarRingo
import app.morphe.patches.youtube.utils.resourceid.actionBarRingoBackground
import app.morphe.patches.youtube.utils.resourceid.drawerContentView
import app.morphe.patches.youtube.utils.resourceid.p13nHeader
import app.morphe.patches.youtube.utils.resourceid.seeMoreProceedingHeader
import app.morphe.patches.youtube.utils.resourceid.voiceSearch
import app.morphe.patches.youtube.utils.resourceid.youTubeLogo
import app.reseam.patch.classTarget
import app.reseam.patch.dex.AccessFlags
import app.reseam.patch.dex.Opcode
import app.reseam.patch.dex.fieldRef
import app.reseam.patch.dex.methodRef
import app.reseam.patch.dex.opcode
import app.reseam.patch.dex.parameterTypes
import app.reseam.patch.dex.returnType
import app.reseam.patch.klass
import app.reseam.patch.method
import app.reseam.patch.methods
import app.reseam.patch.point
import app.reseam.patch.types.MethodRef

private val textUtilsIsEmpty = MethodRef("Landroid/text/TextUtils;", "isEmpty", "(Ljava/lang/CharSequence;)Z")

internal val actionBarRingoBackgroundFingerprint = method("actionBarRingoBackgroundFingerprint") {
    returns("Landroid/view/View;")
    literals(actionBarRingoBackground)
    custom {
        instructions.any {
            it.opcode == Opcode.INVOKE_STATIC &&
                    it.methodRef?.let { ref ->
                        ref.parameterTypes == listOf("Landroid/content/Context;") && ref.returnType == "Z"
                    } == true
        }
    }
}

/** The tablet layout check of [actionBarRingoBackgroundFingerprint]. */
internal val actionBarRingoBackgroundTabletCall = actionBarRingoBackgroundFingerprint.point {
    invokeStatic { params("Landroid/content/Context;"); returns("Z") }
}

internal val actionBarRingoConstructorFingerprint = method("actionBarRingoConstructorFingerprint") {
    returns("V")
    // Exact: two other constructors on 20.05 log messages containing "default".
    strings("default")
    custom {
        name == "<init>" && parameterTypes.size >= 5 && parameterTypes[0] == "Landroid/content/Context;"
    }
}

internal val actionBarRingoTextFingerprint = method("actionBarRingoTextFingerprint") {
    inClass(classTarget("actionBarRingoBackgroundFingerprint class") { actionBarRingoBackgroundFingerprint.method.classDef })
    exactFlags(AccessFlags.PUBLIC or AccessFlags.FINAL)
    calls { name("setStartDelay") }
    custom {
        val startDelayIndex = indexOfFirstInstruction {
            opcode == Opcode.INVOKE_VIRTUAL && methodRef?.name == "setStartDelay"
        } ?: return@custom false
        indexOfFirstInstructionReversed(startDelayIndex) {
            opcode == Opcode.INVOKE_STATIC &&
                    methodRef?.let { it.parameterTypes == listOf("Landroid/content/Context;") && it.returnType == "Z" } == true
        } != null
    }
}

/** The tablet layout check before the start delay of [actionBarRingoTextFingerprint]. */
internal val actionBarRingoTextTabletCall = actionBarRingoTextFingerprint.point { invokeVirtual { name("setStartDelay") } }
    .previous { invokeStatic { params("Landroid/content/Context;"); returns("Z") } }

internal val attributeResolverFingerprint = method("attributeResolverFingerprint") {
    returns("Landroid/graphics/drawable/Drawable;")
    exactFlags(AccessFlags.PUBLIC or AccessFlags.STATIC)
    params("Landroid/content/Context;", "I")
    stringsContaining("Type of attribute is not a reference to a drawable (attr = %d, value = %s)")
}

/**
 * Matches using the class found in [searchSuggestionCollectionFingerprint].
 */
internal val createSearchSuggestionsFingerprint = method("createSearchSuggestionsFingerprint") {
    returns("Landroid/view/View;")
    exactFlags(AccessFlags.PUBLIC or AccessFlags.FINAL)
    params("I", "Landroid/view/View;", "Landroid/view/ViewGroup;")
    stringsContaining("ss_rds")
    calls(MethodRef("Ljava/util/Iterator;", "next", "()Ljava/lang/Object;"))
}

// Flag is present in YouTube 19.16, but was not used until YouTube 19.43.
// Related issue: https://github.com/inotia00/ReVanced_Extended/issues/2784
internal const val SEARCH_FRAGMENT_FEATURE_FLAG = 45353159L

internal val searchFragmentFeatureFlagFingerprint = methods("searchFragmentFeatureFlagFingerprint") {
    literals(SEARCH_FRAGMENT_FEATURE_FLAG)
}

internal val drawerContentViewConstructorFingerprint = method("drawerContentViewConstructorFingerprint") {
    exactFlags(AccessFlags.PUBLIC or AccessFlags.CONSTRUCTOR)
    literals(drawerContentView)
}

internal val drawerContentViewFingerprint = method("drawerContentViewFingerprint") {
    inClass(classTarget("drawerContentViewConstructorFingerprint class") {
        drawerContentViewConstructorFingerprint.method.classDef
    })
    returns("V")
    paramsLike("L")
    opcodeSequence(
        Opcode.INVOKE_VIRTUAL,
        Opcode.MOVE_RESULT_OBJECT,
        Opcode.NEW_INSTANCE,
        Opcode.INVOKE_DIRECT,
    )
    calls { name("addView") }
}

internal val searchSuggestionEndpointFingerprint = method("searchSuggestionEndpointFingerprint") {
    inClass(classTarget("searchSuggestionEndpointParentFingerprint class") {
        searchSuggestionEndpointParentFingerprint.all.map { it.method.classDef }.distinct().single()
    })
    returns("Z")
    exactFlags(AccessFlags.PUBLIC or AccessFlags.FINAL)
    params()
    calls(textUtilsIsEmpty)
}

/**
 * Matches using the class found in [searchSuggestionEndpointFingerprint].
 */
// 21.13+ adds a longer constructor to the same class.
internal val searchSuggestionEndpointParentFingerprint = methods("searchSuggestionEndpointParentFingerprint") {
    returns("V")
    exactFlags(AccessFlags.PUBLIC or AccessFlags.CONSTRUCTOR)
    stringsContaining("\u2026 ")
}

/**
 * This fingerprint is compatible with versions prior to 19.46,
 * but the 'You may like' section will only appear in 19.46 and later.
 * This fingerprint is not compatible with 20.15+.
 */
internal val searchSuggestionCollectionFingerprint = method("searchSuggestionCollectionFingerprint") {
    inClass(classTarget("createSearchSuggestionsFingerprint class") {
        createSearchSuggestionsFingerprint.method.classDef
    })
    returns("V")
    exactFlags(AccessFlags.PUBLIC or AccessFlags.FINAL)
    params("Ljava/util/Collection;", "Ljava/lang/String;")
    literals(p13nHeader, seeMoreProceedingHeader)
}

internal val SearchBoxTypingStringFingerprint = method("SearchBoxTypingStringFingerprint") {
    exactFlags(AccessFlags.PUBLIC or AccessFlags.FINAL)
    returns("V")
    paramsLike("L")
    accesses { type("Ljava/util/Collection;") }
    calls(MethodRef("Ljava/util/ArrayList;", "<init>", "(Ljava/util/Collection;)V"))
    accesses { type("Ljava/lang/String;") }
    calls(MethodRef("Ljava/lang/String;", "isEmpty", "()Z"))
    literals(getResourceId(ResourceType.DIMEN, "suggestion_category_divider_height"))
}

internal val SearchBoxTypingStringFingerprintMatch0 = SearchBoxTypingStringFingerprint.point {
    opcode(Opcode.IGET_OBJECT)
    field { type("Ljava/util/Collection;") }
    then(within = 6) {
        invoke { owner("Ljava/util/ArrayList;"); name("<init>"); params("Ljava/util/Collection;"); returns("V") }
    }
}.previous {
    opcode(Opcode.IGET_OBJECT)
    field { type("Ljava/util/Collection;") }
}

internal val SearchBoxTypingStringFingerprintMatch2 = SearchBoxTypingStringFingerprint.point {
    opcode(Opcode.IGET_OBJECT)
    field { type("Ljava/util/Collection;") }
    then(within = 6) {
        invoke { owner("Ljava/util/ArrayList;"); name("<init>"); params("Ljava/util/Collection;"); returns("V") }
    }
    then(within = ANYWHERE) {
        opcode(Opcode.IGET_OBJECT)
        field { type("Ljava/lang/String;") }
    }
    then(within = 6) { invoke { owner("Ljava/lang/String;"); name("isEmpty"); params(); returns("Z") } }
}.previous {
    opcode(Opcode.IGET_OBJECT)
    field { type("Ljava/lang/String;") }
}

// 21.13+ adds a longer constructor to the same class.
private val SearchSuggestionEndpointConstructorFingerprint = methods("SearchSuggestionEndpointConstructorFingerprint") {
    exactFlags(AccessFlags.PUBLIC or AccessFlags.CONSTRUCTOR)
    returns("V")
    strings("\u2026 ")
}

internal val SearchSuggestionEndpoint2021Fingerprint = method("SearchSuggestionEndpoint2021Fingerprint") {
    inClass(classTarget("SearchSuggestionEndpointConstructorFingerprint class") {
        SearchSuggestionEndpointConstructorFingerprint.all.map { it.method.classDef }.distinct().single()
    })
    exactFlags(AccessFlags.PUBLIC or AccessFlags.FINAL)
    returns("Z")
    params()
    calls(textUtilsIsEmpty)
    custom {
        instructions.any {
            it.opcode == Opcode.IGET_OBJECT &&
                    it.fieldRef?.let { field -> field.definingClass == owner && field.fieldType == "Ljava/lang/String;" } == true
        }
    }
}

internal val SearchSuggestionEndpoint2021FingerprintMatch0 = SearchSuggestionEndpoint2021Fingerprint.point {
    opcode(Opcode.IGET_OBJECT)
    field { owner(SearchSuggestionEndpoint2021Fingerprint.owner); type("Ljava/lang/String;") }
}

/**
 * YouTube 19.47 ~ 20.14.
 */
internal const val ROUND_EDGE_SEARCH_BAR_FEATURE_FLAG = 45353159L

internal val roundEdgeSearchBarFeatureFlagFingerprint = methods("roundEdgeSearchBarFeatureFlagFingerprint") {
    literals(ROUND_EDGE_SEARCH_BAR_FEATURE_FLAG)
}

internal val searchBarFingerprint = method("searchBarFingerprint") {
    inClass(classTarget("searchBarParentFingerprint class") { searchBarParentFingerprint.method.classDef })
    returns("V")
    params("Ljava/lang/String;")
    opcodeSequence(
        Opcode.IGET_OBJECT,
        Opcode.IF_EQZ,
        Opcode.IGET_BOOLEAN,
        Opcode.IF_EQZ
    )
    calls { name("isEmpty") }
}

internal val searchBarFingerprintMatch0 = searchBarFingerprint.point {
    opcode(Opcode.IGET_OBJECT)
    then { opcode(Opcode.IF_EQZ) }
    then { opcode(Opcode.IGET_BOOLEAN) }
    then { opcode(Opcode.IF_EQZ) }
}.previous { opcode(Opcode.IGET_OBJECT) }

internal val searchBarParentFingerprint = method("searchBarParentFingerprint") {
    returns("Landroid/view/View;")
    stringsContaining("voz-target-id")
    literals(voiceSearch)
}

internal val SearchBarBackButtonOnExitFingerprint = method("SearchBarBackButtonOnExitFingerprint") {
    exactFlags(AccessFlags.PUBLIC or AccessFlags.FINAL)
    returns("V")
    params()
    strings("voz-target-id", "search-lens-button")
}

internal val SearchBarBackButtonOnResumeFingerprint = method("SearchBarBackButtonOnResumeFingerprint") {
    inClass(classTarget("searchBarParentFingerprint class") { searchBarParentFingerprint.method.classDef })
    exactFlags(AccessFlags.PUBLIC or AccessFlags.FINAL)
    returns("V")
    params()
    calls(MethodRef("Landroid/widget/EditText;", "setImeOptions", "(I)V"))
}

internal val SearchResultsBackButtonOnResumeFingerprint = method("SearchResultsBackButtonOnResumeFingerprint") {
    inClass(classTarget("searchResultFingerprint class") { searchResultFingerprint.method.classDef })
    exactFlags(AccessFlags.PUBLIC or AccessFlags.FINAL)
    returns("V")
    params()
    strings("suggest")
}

internal val AppCompatToolbarNavigationIconSetterFingerprint = method("AppCompatToolbarNavigationIconSetterFingerprint") {
    inClass(klass("Landroid/support/v7/widget/Toolbar;"))
    exactFlags(AccessFlags.PUBLIC)
    returns("V")
    params("Landroid/graphics/drawable/Drawable;")
    calls(MethodRef("Landroid/widget/ImageButton;", "setImageDrawable", "(Landroid/graphics/drawable/Drawable;)V"))
}

internal val toolbarSearchButtonFingerprint = method("toolbarSearchButtonFingerprint") {
    returns("V")
    params("Landroid/view/MenuItem;")
    calls { name("setShowAsAction") }
    firstInAppOrder()
}

private val SearchRequestLoaderParentFingerprint = method("SearchRequestLoaderParentFingerprint") {
    name("<init>")
    strings("search_cache_key", "from_sound_search")
}

internal val SearchRequestLoaderFingerprint = method("SearchRequestLoaderFingerprint") {
    inClass(classTarget("SearchRequestLoaderParentFingerprint class") {
        SearchRequestLoaderParentFingerprint.method.classDef
    })
    returns("V")
    exactFlags(AccessFlags.PRIVATE or AccessFlags.FINAL)
    paramsLike("Ljava/lang/String;", "Z", "L", "L")
    calls(
        MethodRef(
            "Lcom/google/android/libraries/youtube/rendering/ui/widget/loadingframe/LoadingFrameLayout;",
            "c",
            "()V"
        )
    )
    calls(MethodRef("Ljava/util/concurrent/Executor;", "execute", "(Ljava/lang/Runnable;)V"))
}

internal val voiceInputControllerParentFingerprint = method("voiceInputControllerParentFingerprint") {
    returns("V")
    exactFlags(AccessFlags.PUBLIC or AccessFlags.FINAL)
    params("[B", "Z")
    stringsContaining("VoiceInputController")
}

internal val voiceInputControllerFingerprint = method("voiceInputControllerFingerprint") {
    inClass(classTarget("voiceInputControllerParentFingerprint class") {
        voiceInputControllerParentFingerprint.method.classDef
    })
    returns("Z")
    exactFlags(AccessFlags.PUBLIC or AccessFlags.FINAL)
    params()
    calls { name("resolveActivity") }
}

internal val searchResultFingerprint = method("searchResultFingerprint") {
    returns("Landroid/view/View;")
    stringsContaining("search_filter_chip_applied", "search_original_chip_query")
    literals(voiceSearch)
}

internal val setActionBarRingoFingerprint = method("setActionBarRingoFingerprint") {
    returnsLike("L")
    paramsLike("L", "L")
    opcodeSequence(
        Opcode.IF_NEZ,
        Opcode.SGET_OBJECT,
        Opcode.IGET_OBJECT,
        Opcode.INVOKE_STATIC
    )
    literals(actionBarRingo)
}

@Suppress("SpellCheckingInspection")
internal val yoodlesImageViewFingerprint = method("yoodlesImageViewFingerprint") {
    exactFlags(AccessFlags.PUBLIC or AccessFlags.FINAL)
    paramsLike("L", "L")
    returns("Landroid/view/View;")
    literals(youTubeLogo)
}

internal val youActionBarFingerprint = method("youActionBarFingerprint") {
    inClass(classTarget("setActionBarRingoFingerprint class") { setActionBarRingoFingerprint.method.classDef })
    returns("V")
    exactFlags(AccessFlags.PRIVATE or AccessFlags.FINAL)
    paramsLike("L")
    opcodeSequence(
        Opcode.IGET_OBJECT,
        Opcode.INVOKE_VIRTUAL,
        Opcode.MOVE_RESULT,
        Opcode.IF_EQZ,
    )
}

internal val youActionBarFingerprintMatch3 = youActionBarFingerprint.point {
    opcode(Opcode.IGET_OBJECT)
    then { opcode(Opcode.INVOKE_VIRTUAL) }
    then { opcode(Opcode.MOVE_RESULT) }
    then { opcode(Opcode.IF_EQZ) }
}

internal val TopBarRendererSecondaryFilterFingerprint = method("TopBarRendererSecondaryFilterFingerprint") {
    exactFlags(AccessFlags.PUBLIC or AccessFlags.FINAL)
    returns("V")
    calls(MethodRef("Ljava/util/List;", "iterator", "()Ljava/util/Iterator;"))
    literals(120823052L)
}

internal val TopBarRendererSecondaryFilterFingerprintMatch0 = TopBarRendererSecondaryFilterFingerprint.point {
    invoke(Opcode.INVOKE_INTERFACE) {
        owner("Ljava/util/List;")
        name("iterator")
        params()
        returns("Ljava/util/Iterator;")
    }
}
