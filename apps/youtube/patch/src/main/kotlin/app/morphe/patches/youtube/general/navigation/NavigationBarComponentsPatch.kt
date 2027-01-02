/*
 * Portions of this file are ported from Morphe:
 * Copyright 2026 Morphe.
 * https://github.com/MorpheApp/morphe-patches
 * https://github.com/MorpheApp/morphe-patches/pull/2451
 *
 * Portions of this file are modified by anddea:
 * Copyright (C) 2026 anddea
 * https://github.com/anddea/revanced-patches
 *
 * Original hard forked code:
 * https://github.com/ReVanced/revanced-patches/commit/724e6d61b2ecd868c1a9a37d465a688e83a74799
 *
 * See the included NOTICE file for GPLv3 §7(b) and §7(c) terms that apply to Morphe contributions.
 *
 * Modified by lavinhoque33, 2026-10-21.
 */

package app.morphe.patches.youtube.general.navigation

import app.morphe.extension.youtube.patches.bindings.ClassicSubscriptionsLayoutPatch
import app.morphe.extension.youtube.patches.general.bindings.NavigationBridge
import app.morphe.extension.youtube.patches.general.bindings.NavigationButtonsPatch
import app.morphe.extension.youtube.patches.general.bindings.SnackBarPatch
import app.morphe.extension.youtube.patches.theme.bindings.StatusBarPatch
import app.morphe.extension.youtube.patches.theme.bindings.ThemePatch
import app.morphe.extension.youtube.settings.GeneralNavigationBarSettings
import app.morphe.extension.youtube.settings.preference.bindings.NavigationBarOrderDialog
import app.morphe.patches.shared.bundledResource
import app.morphe.patches.shared.copyResources
import app.morphe.patches.shared.exactFlags
import app.morphe.patches.shared.declareIds
import app.morphe.patches.shared.insertLiteralOverride
import app.morphe.patches.shared.mainactivity.injectOnCreateMethodCall
import app.morphe.patches.shared.mapping.ResourceType.COLOR
import app.morphe.patches.shared.mapping.ResourceType.ID
import app.morphe.patches.shared.mapping.hasResourceId
import app.morphe.patches.shared.mapping.getResourceId
import app.morphe.patches.shared.misc.fix.proto.ProtobufClassParseByteArrayFingerprint
import app.morphe.patches.shared.misc.fix.proto.ProtobufClassParseByteArrayWithRegistryFingerprint
import app.morphe.patches.shared.misc.fix.proto.fixProtoLibraryPatch
import app.morphe.patches.shared.overrideFeatureFlag
import app.morphe.patches.shared.overrideResult
import app.morphe.patches.shared.spoof.guide.addClientOSVersionHook
import app.morphe.patches.youtube.utils.compatibility.Constants.COMPATIBILITY_YOUTUBE
import app.morphe.patches.youtube.utils.fix.padding.BrowseListBottomPaddingFingerprint
import app.morphe.patches.youtube.utils.fix.padding.BrowseListBottomPaddingFingerprintMatch2
import app.morphe.patches.youtube.utils.fix.padding.BrowseListBottomPaddingHelperFingerprintMatch3
import app.morphe.patches.youtube.utils.navigation.addBottomBarContainerHook
import app.morphe.patches.youtube.utils.navigation.hookNavigationButtonCreated
import app.morphe.patches.youtube.utils.navigation.hookNavigationIconMap
import app.morphe.patches.youtube.utils.navigation.navigationBarHookPatch
import app.morphe.patches.youtube.utils.patch.PatchList.NAVIGATION_BAR_COMPONENTS
import app.morphe.patches.youtube.utils.playservice.is_19_25_or_greater
import app.morphe.patches.youtube.utils.playservice.is_19_28_or_greater
import app.morphe.patches.youtube.utils.playservice.is_20_05_or_greater
import app.morphe.patches.youtube.utils.playservice.is_20_21_or_greater
import app.morphe.patches.youtube.utils.playservice.is_20_26_or_greater
import app.morphe.patches.youtube.utils.playservice.is_20_28_or_greater
import app.morphe.patches.youtube.utils.playservice.is_20_31_or_greater
import app.morphe.patches.youtube.utils.playservice.is_20_46_or_greater
import app.morphe.patches.youtube.utils.playservice.is_21_35_or_greater
import app.morphe.patches.youtube.utils.playservice.versionCheckPatch
import app.morphe.patches.youtube.utils.resourceid.newContentCount
import app.morphe.patches.youtube.utils.resourceid.newContentDot
import app.morphe.patches.youtube.utils.resourceid.searchQuery
import app.morphe.patches.youtube.utils.resourceid.sharedResourceIdPatch
import app.morphe.patches.youtube.utils.resourceid.ytOutlineLibrary
import app.morphe.patches.youtube.utils.settings.SettingsRows
import app.morphe.patches.youtube.utils.settings.settingsPatch
import app.morphe.patches.youtube.utils.settings.youtubeSettings
import app.reseam.patch.CodeScope
import app.reseam.patch.ValueRef
import app.reseam.patch.XmlDocument
import app.reseam.patch.addMethod
import app.reseam.patch.after
import app.reseam.patch.before
import app.reseam.patch.classTarget
import app.reseam.patch.dex.AccessFlags
import app.reseam.patch.dex.Opcode
import app.reseam.patch.dex.methodRef
import app.reseam.patch.dex.parameterTypes
import app.reseam.patch.dex.typeRef
import app.reseam.patch.field
import app.reseam.patch.fieldOfType
import app.reseam.patch.klass
import app.reseam.patch.method
import app.reseam.patch.patch
import app.reseam.patch.reserveLocal
import app.reseam.patch.point
import app.reseam.patch.points
import app.reseam.patch.redirectTo
import app.reseam.patch.settings.onAction

private const val EXTENSION_REGISTRY_LITE = "Lcom/google/protobuf/ExtensionRegistryLite;"
private const val MESSAGE_LITE = "Lcom/google/protobuf/MessageLite;"
private const val CONSTRAINT_LAYOUT = "android.support.constraint.ConstraintLayout"

/** The app's generated extension registry. The endpoints are extensions, which are lost if parsed without it. */
private fun CodeScope.generatedRegistry() =
    callStatic(EXTENSION_REGISTRY_LITE, "getGeneratedRegistry", "()$EXTENSION_REGISTRY_LITE")

/** Parses [bytes] as the proto message class [type] with its default instance. */
private fun CodeScope.parseProto(type: String, bytes: ValueRef) =
    call(ProtobufClassParseByteArrayFingerprint, staticField(field(type, "a", type)), bytes).cast(type)

/** Parses [bytes] as the proto message class [type] with its default instance and the extension registry. */
private fun CodeScope.parseProtoWithRegistry(type: String, bytes: ValueRef) =
    call(ProtobufClassParseByteArrayWithRegistryFingerprint, staticField(field(type, "a", type)), bytes, generatedRegistry())
        .cast(type)

internal val navigationBarComponentsResourcePatch = patch {
    dependsOn(versionCheckPatch)

    execute {
        resources.copyResources("youtube/navigationbuttons", "drawable", "revanced_watch_later_selected.xml")

        if (is_19_28_or_greater) {
            // Since I couldn't get the Cairo notification filled icon anywhere,
            // I just made it as close as possible.
            arrayOf(
                "xxxhdpi",
                "xxhdpi",
                "xhdpi",
                "hdpi",
                "mdpi"
            ).forEach { dpi ->
                resources.copyResources(
                    "youtube/navigationbuttons",
                    "drawable-$dpi",
                    "yt_fill_bell_cairo_black_24.png"
                )
            }

            resources.copyResources(
                "youtube/navigationbuttons",
                "drawable-xxxhdpi",
                "yt_outline_library_cairo_black_24.png"
            )
        }

        resources.copyResources(
            "youtube/navigationbuttons",
            "layout",
            "empty_content_count.xml",
            "empty_content_dot.xml"
        )

        if (resources.exists("layout", "image_with_text_tab")) {
            val host = resources.declareIds(
                bundledResource("youtube/navigationbuttons/host", "layout/image_with_text_tab.xml").decodeToString()
            )
            XmlDocument.compile(host).use { source ->
                resources.editXml("layout", "image_with_text_tab") {
                    val target = findByTag(CONSTRAINT_LAYOUT).first()
                    source.findByTag(CONSTRAINT_LAYOUT).first().children.forEach { target.appendChild(adopt(it)) }
                }
            }
        }
    }
}

private const val EXTENSION_PIVOT_BAR_ITEM_INTERFACE =
    $$"Lapp/morphe/extension/youtube/patches/ClassicSubscriptionsLayoutPatch$PivotBarItemInterface;"

private const val GLASS_PIVOT_BAR_CLASS =
    "Lcom/google/android/libraries/youtube/rendering/ui/pivotbar/PivotBar;"
private const val GLASS_PIVOT_BAR_ACCESS_INTERFACE =
    $$"Lapp/morphe/extension/youtube/patches/general/NavigationButtonsPatch$PivotBarAccess;"

private val rows = SettingsRows()

@Suppress("unused")
val navigationBarComponentsPatch = patch(NAVIGATION_BAR_COMPONENTS.title) {
    description(NAVIGATION_BAR_COMPONENTS.summary)
    compatibleWith(COMPATIBILITY_YOUTUBE)

    dependsOn(
        navigationBarComponentsResourcePatch,
        settingsPatch,
        sharedResourceIdPatch,
        navigationBarHookPatch,
        fixProtoLibraryPatch,
        versionCheckPatch,
    )

    settings(youtubeSettings) { rows.sections() }

    execute {

        var settingArray = arrayOf(
            "PREFERENCE_SCREEN: GENERAL",
            "SETTINGS: HIDE_NAVIGATION_COMPONENTS",
            "SETTINGS: REORDER_NAVIGATION_BAR"
        )
        onAction(GeneralNavigationBarSettings.navigationBarOrderDialog) { NavigationBarOrderDialog.show(activity) }

        // Show the snackbars right above the navigation bar and the miniplayer.
        BottomUiContainerOnLayoutFingerprintMatch0.after { SnackBarPatch.removeExtraBottomRoom(thisObject) }

        // region patch for translucent navigation and status bars

        if (is_19_25_or_greater) {
            // Ported from Morphe's Hide status bar patch (PR #3337). Keep all reads of the
            // edge-to-edge flag consistent when hiding the bar or fixing its layout.
            injectOnCreateMethodCall(StatusBarPatch.initialize)
            // Newer targets can read the flag more than once in the same method.
            EdgeToEdgeTopBarFeatureFlagFingerprint.points { literal(45400535L) }
                .forEach { insertLiteralOverride(StatusBarPatch.useEdgeToEdgeTopBar) }

            // The status bar color that follows the scrolling top bar needs the edge to edge top bar.
            StatusBarScrollColorFeatureFlagFingerprint.points { literal(45830993L) }
                .forEach { insertLiteralOverride(StatusBarPatch.useStatusBarScrollColor) }

            // Without the edge to edge top bar, the player can keep the top inset of the window
            // and is laid out below the status bar twice.
            if (is_20_05_or_greater) {
                PlayerStableInsetsFingerprintMatch1.overrideResult { StatusBarPatch.getPlayerStableInsets(it) }
            }

            // Without the edge to edge top bar, the top bars are laid out with the stable insets,
            // which keep the height of the hidden status bar.
            SystemWindowInsetsChangedFingerprintMatch1.forEach {
                previous { invoke { owner("Landroid/graphics/Rect;"); name("<init>") } }
                    .captureArgumentAs("insets", 0)
                    .next { opcode(Opcode.IGET_OBJECT) }
                    .captureAs("view")
                    .after { StatusBarPatch.setSystemWindowInsetTop(capture("insets"), capture("view")) }
            }

            mapOf(
                45630927L to NavigationButtonsPatch.useTranslucentNavigationBarBackground,
                NAVIGATION_BAR_COVERS_SYSTEM_BUTTONS_FLAG to NavigationButtonsPatch.useTranslucentNavigationBar,
                FEED_BEHIND_NAVIGATION_BAR_FLAG to NavigationButtonsPatch.useFeedBehindNavigationBar,
                TRANSLUCENT_NAVIGATION_BAR_STYLE_FLAG to NavigationButtonsPatch.useTranslucentNavigationBarStyle,
            ).forEach { (flag, override) ->
                translucentNavigationBarFeatureFlagReads(flag).forEach { insertLiteralOverride(override) }
            }

            // The blurred background of the translucent navigation bar is drawn only if the canvas is
            // hardware accelerated. It's always left out on Android 12 and 13, where it can crash the app
            // while the player moves, and the transparent and opaque styles always leave it out.
            NavigationBarBlurDrawFingerprintMatch1.overrideResult { NavigationButtonsPatch.useNavigationBarBlur(it) }

            // The room for the system navigation buttons is stored in a field of the bar, which the
            // method called right after adds to its height. The extension moves that room below
            // the slim status bar while it is shown, so the bar is given a method that sets it.
            val roomField = NavigationBarBottomPaddingFingerprintMatch0.first().field("roomField")
            val updateHeightMethod = NavigationBarBottomPaddingFingerprintMatch1.first().callee("updateHeightMethod")

            val pivotBar = klass(GLASS_PIVOT_BAR_CLASS)
            val superclass = pivotBar.classDef.superclass!!
            pivotBar.classDef.addInterface(GLASS_PIVOT_BAR_ACCESS_INTERFACE)
            pivotBar.addMethod("patch_setSystemButtonsRoom", "(I)V") {
                thisObject.set(roomField, param(0))
                thisObject.call(updateHeightMethod)
                returnVoid()
            }
            pivotBar.addMethod("patch_getSystemButtonsRoom", "()I") {
                returnValue(thisObject.field(roomField))
            }

            // The glass style keeps some room below the buttons, so the capsule floats above
            // the bottom of the screen. The padding of the bar is reset from several places,
            // so the room is kept wherever the padding is set.
            // The room is added to the height when the bar is measured, also while the app
            // animates the height of the bar to hide it.
            pivotBar.addMethod("onMeasure", "(II)V", AccessFlags.PROTECTED) {
                val heightMeasureSpec = NavigationButtonsPatch.getNavigationBarHeightMeasureSpec(thisObject, param(1))
                thisObject.callSuper(superclass, "onMeasure", "(II)V", param(0), heightMeasureSpec)
                returnVoid()
            }

            // The app moves the bar out of the screen by the height it gives the bar, while the
            // player is dragged and when the bar is hidden on scroll, so the room added to the
            // height would stay on screen. The bar is moved down by that room as well.
            pivotBar.addMethod("setTranslationY", "(F)V", AccessFlags.PUBLIC) {
                val translationY = NavigationButtonsPatch.getNavigationBarTranslationY(thisObject, param(0))
                thisObject.callSuper(superclass, "setTranslationY", "(F)V", translationY)
                returnVoid()
            }

            listOf("setPadding", "setPaddingRelative").forEach { name ->
                pivotBar.addMethod(name, "(IIII)V", AccessFlags.PUBLIC) {
                    val bottom = NavigationButtonsPatch.getNavigationBarPadding(thisObject, param(3))
                    thisObject.callSuper(superclass, name, "(IIII)V", param(0), param(1), param(2), bottom)
                    returnVoid()
                }
            }

            // The glass style draws the blurred background of the app inside the capsule. The tint
            // the app draws over the blur makes the capsule dark, so its alpha is lowered.
            NavigationBarBlurTintFingerprintMatch1.captureArgumentAs("paint", 0).after {
                NavigationButtonsPatch.setNavigationBarBlurTint(capture("paint"))
            }

            // With the keyboard open, the bottom inset also holds the keyboard, so the bar covering
            // the system navigation buttons grows as tall as the keyboard and covers the page.
            // The padding is first stored in a field of the bar, and the same register is then passed
            // to setPadding. Some targets set it in two places.
            NavigationBarBottomPaddingFingerprintMatch0.forEach { match ->
                match.previous { checkCast(GLASS_PIVOT_BAR_CLASS) }
                    .captureAs("navigationBar")
                    .next { opcode(Opcode.IPUT); field { owner(GLASS_PIVOT_BAR_CLASS); type("I") } }
                    .captureAs("padding", "I")
                    .before {
                        capture("padding").assign(
                            NavigationButtonsPatch.getNavigationBarBottomPadding(capture("navigationBar"), capture("padding"))
                        )
                    }
            }

            addBottomBarContainerHook(NavigationButtonsPatch.watchSlimStatusBar)

            if (hasResourceId(ID, "more_comments_icon") && hasResourceId(ID, "more_comments_icon_container")) {
                LiveChatScrollButtonFingerprint.points { opcode(Opcode.RETURN_OBJECT) }.forEach {
                    captureAs("button", "Landroid/view/View;").before {
                        NavigationButtonsPatch.clipLiveChatScrollButton(capture("button"))
                    }
                }
            }

            if (is_20_21_or_greater) {
                // With the translucent navigation bar, the navigation bar makes room for the system
                // navigation buttons. If the navigation bar is hidden in the Shorts player, nothing makes
                // that room, so the Shorts player makes it itself. The first parameter is the layout
                // of the Shorts player fragment.
                ShortsBottomBarContainerFingerprint.before { NavigationButtonsPatch.setShortsPlayerBottomInset(param(0)) }

                // The height of the navigation bar is passed to the object that reserves that room below
                // the Shorts player, right after the view. Other patches can change the height after
                // it's read, so the room is replaced where it's passed.
                if (ShortsBottomBarGetHeightPoints.all.isNotEmpty()) {
                    val reserveRoom = ShortsBottomBarContainerFingerprint.point { invoke { name("getHeight") } }
                        .next { opcode(Opcode.INVOKE_DIRECT_RANGE) }
                    val parameterTypes = reserveRoom.instruction.methodRef!!.parameterTypes
                    val heightParameterIndex = parameterTypes.indices.first { index ->
                        parameterTypes[index] == "Landroid/view/View;" && parameterTypes.getOrNull(index + 1) == "I"
                    } + 1
                    // The first argument is the instance.
                    reserveRoom.captureArgumentAs("height", heightParameterIndex + 1).before {
                        capture("height").assign(NavigationButtonsPatch.getShortsPlayerBottomRoom(capture("height")))
                    }
                } else {
                    // YouTube 21.51 passes the room height into a private static `(View, I)V` padding helper.
                    ShortsBottomBarPaddingHelper2151Fingerprint.before {
                        param(1).assign(NavigationButtonsPatch.getShortsPlayerBottomRoom(param(1)))
                    }
                }
            }

            if (is_20_26_or_greater) {
                // When a browse page is laid out behind the navigation bar, its list is set to draw into
                // its padding, and the padding is set later, once the window insets are known. If the list
                // is refreshed in between, as when coming back from the Shorts player, it's set to clip to
                // its padding again, so the bottom padding is left as an empty band between the feed and
                // the navigation bar. The list is set to draw into its padding again with the padding.
                val browseListPaddingPoint = if (BrowseListBottomPaddingFingerprint.all.isNotEmpty()) {
                    BrowseListBottomPaddingFingerprintMatch2
                } else {
                    BrowseListBottomPaddingHelperFingerprintMatch3
                }
                browseListPaddingPoint.captureArgumentAs("list", 0).after {
                    capture("list").callVirtual(
                        "Landroid/support/v7/widget/RecyclerView;",
                        "setClipToPadding",
                        "(Z)V",
                        bool(false),
                    )
                }
            }

            // Apply translucency to the overlay itself without changing edge-to-edge feature flags.
            addBottomBarContainerHook(StatusBarPatch.apply)

            // The status bar background view keeps the height of the hidden status bar
            // and is drawn over the top bars, making them invisible or clipped.
            StatusBarBackgroundShowFingerprintMatch1.forEach {
                captureArgumentAs("view", 0).after { StatusBarPatch.hideStatusBarBackground(capture("view")) }
            }

            addBottomBarContainerHook(NavigationButtonsPatch.setNavigationBarOpaque)
            addBottomBarContainerHook(NavigationButtonsPatch.setNavigationBarGlass)

            // Keep the original translucent resources for player controls and apply the selected
            // status-bar translucency mode only to the status-bar color result.
            listOf(
                getResourceId(COLOR, "yt_black_pure_opacity60"),
                getResourceId(COLOR, "yt_white1_opacity70"),
            ).forEach { color ->
                StatusBarColorFingerprint.point { literal(color) }.insertLiteralOverride(ThemePatch.getStatusBarColor)
            }

            // The translucent theme hands the window a transparent color for the system navigation
            // buttons, so an opaque one is swapped in there instead of turning off the feature flag.
            SystemNavigationBarColorFingerprintMatch1.overrideResult {
                NavigationButtonsPatch.getSystemNavigationBarColor(it)
            }

            if (is_20_46_or_greater && !is_20_31_or_greater) {
                // Feature interferes with translucent status bar and must be forced off.
                CollapsingToolbarLayoutFeatureFlagFingerprintMatch0.insertLiteralOverride(
                    NavigationButtonsPatch.allowCollapsingToolbarLayout
                )
            }

            settingArray += "PREFERENCE_CATEGORY: GENERAL_EXPERIMENTAL_FLAGS"
            settingArray += "SETTINGS: HIDE_STATUS_BAR"
            settingArray += "SETTINGS: STATUS_BAR_TRANSLUCENCY"
            settingArray += "SETTINGS: NAVIGATION_BAR_STYLE"
            settingArray += "SETTINGS: NAVIGATION_BAR_GLASS"
        }

        // endregion

        // region patch for enable animations for navigation bar

        if (is_20_21_or_greater) {
            // YouTube 21.39 inlines the flag getter into its callers; override each inlined check.
            val animatedTabsHooked = overrideFeatureFlag(
                AnimatedNavigationTabsFeatureFlagFingerprint,
                45680008L,
                warnIfMissing = false,
            ) { NavigationButtonsPatch.useAnimatedNavigationButtons(it) }

            if (animatedTabsHooked) {
                settingArray += "SETTINGS: ANIMATED_NAVIGATION_BAR"
            } else {
                // The setting is not shown when it has no effect.
                log.warn("\"Enable navigation bar animations\" is not supported in this version. Use YouTube versions up to 21.39.")
            }
        }

        // endregion

        // region patch for enable narrow navigation buttons

        arrayOf(
            PivotBarChangedFingerprintMatch0,
            PivotBarStyleFingerprintMatch0
        ).forEach { match ->
            match.next { opcode(Opcode.MOVE_RESULT) }
                .overrideResult { NavigationButtonsPatch.enableNarrowNavigationButton(it) }
        }

        // endregion

        // region patch for hide navigation bar

        addBottomBarContainerHook(NavigationButtonsPatch.hideNavigationBar)

        if (is_20_31_or_greater) {
            AutoHideNavigationBarFingerprint.before {
                whenTrue(NavigationButtonsPatch.disableAutoHidingNavigationBar()) { returnVoid() }
            }

            settingArray += "SETTINGS: DISABLE_AUTO_HIDE_NAVIGATION_BAR"
        }

        // endregion

        // region add optional navigation buttons

        val pivotBarItemType = PivotBarRendererFingerprint.parameterTypes.single()

        if (is_20_05_or_greater) {
            // The field can also be PivotBarIconOnlyItemRenderer or other renderers.
            val pivotBarItemRendererType = PivotBarRendererFingerprintMatch2.instruction.typeRef!!
            val itemConstructor = PivotBarRendererFingerprintMatch3.instruction.methodRef!!
            val itemParameterTypes = itemConstructor.parameterTypes
            val messageLiteIndex = itemParameterTypes.indexOf(MESSAGE_LITE)

            // The item is created again with the same arguments, the renderer of the new button replaced.
            var itemArguments = PivotBarRendererFingerprintMatch3
            itemParameterTypes.indices.forEach { index ->
                itemArguments = itemArguments.captureArgumentAs("argument$index", index + 1)
            }
            itemArguments.next { opcode(Opcode.RETURN_OBJECT) }.before {
                // Preserve the original renderer while cloning Home into additional tabs.
                val renderer = capture("argument$messageLiteIndex")

                fun createItem(rendererBytes: ValueRef, setItem: (ValueRef) -> Unit) =
                    whenNotNull(rendererBytes) {
                        val arguments = itemParameterTypes.indices.map { index ->
                            if (index == messageLiteIndex) parseProto(pivotBarItemRendererType, rendererBytes).cast(MESSAGE_LITE)
                            else capture("argument$index")
                        }
                        setItem(newInstance(itemConstructor.definingClass, itemConstructor.proto, *arguments.toTypedArray()))
                    }

                createItem(NavigationButtonsPatch.parseSettingsPivotBarItemRenderer(renderer)) {
                    NavigationButtonsPatch.setPivotBarSettingsRenderer(it)
                }
                createItem(NavigationButtonsPatch.parseSearchPivotBarItemRenderer(renderer)) {
                    NavigationButtonsPatch.setPivotBarSearchRenderer(it)
                }
                NavigationButtonsPatch.setPivotBarWatchLaterRenderer(renderer)
            }

            // Create the optional buttons from the icon-only Home renderer too.
            val iconOnlyItemConstructor = PivotBarIconOnlyRendererFingerprintMatch4.instruction.methodRef!!
            // The return of the button without a label is shared with other kinds of buttons.
            PivotBarIconOnlyRendererFingerprintMatch4
                .captureArgumentAs("renderer", iconOnlyItemConstructor.parameterTypes.indexOf(MESSAGE_LITE) + 1)
                .after { NavigationButtonsPatch.createIconOnlyPivotBarItems(capture("renderer")) }

            NavigationBridge.buildPivotBarItem.implement {
                val item = call(PivotBarRendererFingerprint, parseProtoWithRegistry(pivotBarItemType, param(0)))
                returnValue(
                    item.callVirtual(PivotBarRendererFingerprint.returnType, "orElse", "(Ljava/lang/Object;)Ljava/lang/Object;", nullObject)
                )
            }

            val rendererList = PivotBarRendererListFingerprintMatch2
            val itemsType = rendererList.field("pivotBarItemsField").type
            val protoListBuilder = method("protoListBuilder") {
                exactFlags(AccessFlags.PUBLIC or AccessFlags.STATIC)
                returns(itemsType)
                params("Ljava/util/Collection;")
            }

            if (is_21_35_or_greater) {
                // Add back the Subscriptions button, if the server moved it to a tab of Home.
                // The proto is created with the method used for the navigation bar shown
                // before the guide response is loaded, so the browse endpoint extension is set.
                // Added before the Search and Settings buttons.
                val iconType = PivotBarItemProtoFactoryFingerprint.parameterTypes[2]
                // Enum constant names are obfuscated, so the icon type is found by its value.
                val iconTypeLookup = method("iconTypeLookup") {
                    inClass(klass(iconType))
                    flags(AccessFlags.STATIC)
                    returns(iconType)
                    params("I")
                }

                rendererList.captureAs("pivotBarItems", itemsType).before {
                    val items = capture("pivotBarItems")
                    whenTrue(ClassicSubscriptionsLayoutPatch.needsSubscriptionsPivotBarItem(items)) {
                        val proto = call(
                            PivotBarItemProtoFactoryFingerprint,
                            string("FEsubscriptions"),
                            ClassicSubscriptionsLayoutPatch.getSubscriptionsLabel(),
                            call(iconTypeLookup, ClassicSubscriptionsLayoutPatch.getSubscriptionsIconType()),
                            bool(false),
                        )
                        val item = call(PivotBarRendererFingerprint, proto)
                            .callVirtual(PivotBarRendererFingerprint.returnType, "orElse", "(Ljava/lang/Object;)Ljava/lang/Object;", nullObject)
                        items.assign(call(protoListBuilder, ClassicSubscriptionsLayoutPatch.addSubscriptionsPivotBarItem(items, item)))
                    }
                }
            }

            rendererList.captureAs("pivotBarItems", itemsType).before {
                val items = capture("pivotBarItems")
                items.assign(call(protoListBuilder, NavigationButtonsPatch.getPivotBarRendererList(items)))
            }

            settingArray += "SETTINGS: ANIMATED_NAVIGATION_BAR"
        }

        // endregion

        //
        // Disable the A/B layout with Subscriptions as a tab of Home.
        //

        if (is_21_35_or_greater) {
            // Earlier targets do not use the toolbar tabs controlled by this setting.
            settingArray += "SETTINGS: DISABLE_TOOLBAR_NAVIGATION_TABS"

            // Allow the extension to read the proto of navigation bar items.
            val pivotBarItem = classTarget("PivotBarRendererFingerprint class") { PivotBarRendererFingerprint.method.classDef }
            val messageLiteField = pivotBarItem.fieldOfType(MESSAGE_LITE)
            // The field can also be PivotBarIconOnlyItemRenderer or other renderers.
            val pivotBarItemRendererType = PivotBarRendererFingerprintMatch2.instruction.typeRef!!

            pivotBarItem.classDef.addInterface(EXTENSION_PIVOT_BAR_ITEM_INTERFACE)
            pivotBarItem.addMethod("patch_getPivotBarItemRenderer", "()$MESSAGE_LITE") {
                val renderer = thisObject.field(messageLiteField)
                whenInstanceOf(renderer, pivotBarItemRendererType) { returnValue(renderer) }
                returnNull()
            }

            // Show only the selected tab of the Home and Subscriptions feeds.
            // The tab protos are filtered instead of the browse response,
            // because the response would lose the proto extensions if it's parsed again.
            BrowseResponseTabsFingerprintMatch1.captureArgumentAs("tabs", 0).before {
                capture("tabs").assign(ClassicSubscriptionsLayoutPatch.filterBrowseTabs(capture("tabs")))
            }

            OfflineNavigationBarSubscriptionsFeatureFlagFingerprintMatch0.insertLiteralOverride(
                ClassicSubscriptionsLayoutPatch.hideOfflineSubscriptionsButton
            )
        }

        //
        // Disable the A/B layout with navigation buttons without labels.
        //

        PivotBarRendererFingerprint.before {
            val bytes = ClassicSubscriptionsLayoutPatch.convertIconOnlyPivotBarItem(param(0))
            whenNotNull(bytes) { param(0).assign(parseProtoWithRegistry(pivotBarItemType, bytes)) }
        }

        // region patch for hide navigation buttons

        // Swap Create and Notifications buttons
        addClientOSVersionHook(NavigationButtonsPatch.getOSName)

        val searchListener = TopBarRendererPrimaryFilterFingerprintMatch3.method.reserveLocal(
            "search click listener", "Landroid/view/View\$OnClickListener;",
        )
        // The call returns the click listener, its receiver is only the factory.
        // Preserve the result before subsequent renderer parsing reuses registers.
        TopBarRendererPrimaryFilterFingerprintMatch3
            .next { opcode(Opcode.MOVE_RESULT_OBJECT) }
            .captureAs("onClickListener")
            .after { local(searchListener).assign(capture("onClickListener")) }
        TopBarRendererPrimaryFilterFingerprintMatch3
            .next { opcode(Opcode.CHECK_CAST) }
            .captureAs("copiedButtonRenderer")
            .after {
                NavigationButtonsPatch.setSearchBarOnClickListener(capture("copiedButtonRenderer"), local(searchListener))
            }

        mapOf(
            newContentCount to NavigationButtonsPatch.getContentCountId,
            newContentDot to NavigationButtonsPatch.getContentDotId
        ).forEach { (literal, hook) ->
            PivotBarBuilderFingerprint.point { literal(literal) }
                .next { invokeVirtual { name("findViewById") } }
                .redirectTo(hook)
        }

        ActionBarSearchResultsFingerprint.point { literal(searchQuery) }
            .next { checkCast("Landroid/widget/TextView;") }
            .captureAs("searchQuery")
            .after { NavigationButtonsPatch.searchQueryViewLoaded(capture("searchQuery")) }

        // endregion

        // region patch for hide navigation label

        PivotBarSetTextFingerprint.point { invokeVirtual { name("setText") } }
            .captureArgumentAs("label", 0)
            .before { NavigationButtonsPatch.hideNavigationLabel(capture("label")) }

        // endregion

        // region fix for cairo notification icon

        /**
         * The Cairo navigation bar was widely rolled out in YouTube 19.28.42.
         *
         * Unlike Home, Shorts, and Subscriptions, which have Cairo icons,
         * Notifications does not have a Cairo icon.
         *
         * This led to an issue <a href="https://github.com/ReVanced/revanced-patches/issues/4046">revanced-patches#4046</a>,
         * Which was closed as not planned because it was a YouTube issue and not a ReVanced issue.
         *
         * It was not too hard to fix, so it was implemented as a patch.
         */
        if (is_19_28_or_greater && !is_20_28_or_greater) {
            val cairoNotificationEnum = ImageEnumConstructorFingerprint.point { string(TAB_ACTIVITY_CAIRO_STRING) }
                .next { opcode(Opcode.SPUT_OBJECT) }
                .field("cairoNotificationEnum")

            SetEnumMapFingerprintMatch2.forEach {
                captureArgumentAs("enumMap", 0).after {
                    NavigationButtonsPatch.setCairoNotificationFilledIcon(capture("enumMap"), staticField(cairoNotificationEnum))
                }
            }

            val libraryIconSources = SetEnumMapSecondaryFingerprint.all
            val libraryIconMap = libraryIconSources.singleOrNull()
                ?: libraryIconSources.singleOrNull { it.returnType == "Ljava/util/EnumMap;" }
            libraryIconMap?.point { literal(ytOutlineLibrary) }
                ?.captureAs("drawable", "I")
                ?.after { capture("drawable").assign(NavigationButtonsPatch.getLibraryDrawableId(capture("drawable"))) }
        }

        if (is_20_05_or_greater) {
            val watchLaterIcon = WatchLaterIconEnumFingerprintMatch1.field("watchLaterIcon")
            val setEnumMap = SetEnumMapFingerprintMatch2.all
            if (setEnumMap.isEmpty()) {
                hookNavigationIconMap(watchLaterIcon, NavigationButtonsPatch.withWatchLaterSelectedIcon)
            } else setEnumMap.forEach {
                it.captureArgumentAs("enumMap", 0).after {
                    NavigationButtonsPatch.setWatchLaterSelectedIcon(capture("enumMap"), staticField(watchLaterIcon))
                }
            }
        }

        // endregion

        // Hook navigation button created, in order to hide them.
        hookNavigationButtonCreated(NavigationButtonsPatch.navigationTabCreated)

        // region add settings

        rows.addPreference(settingArray)
        NAVIGATION_BAR_COMPONENTS.markIncluded()

        // endregion
    }
}
