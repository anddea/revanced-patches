package app.morphe.patches.shared.settings

import app.morphe.extension.shared.settings.bindings.SettingsSearchUi
import app.reseam.patch.ExtClass
import app.reseam.patch.addMethod
import app.reseam.patch.after
import app.reseam.patch.before
import app.reseam.patch.dex.AccessFlags
import app.reseam.patch.field
import app.reseam.patch.klass
import app.reseam.patch.method
import app.reseam.patch.point
import app.reseam.patch.reserveLocal
import app.reseam.patch.types.NewField

private const val OPEN_PAGE = "Lapp/reseam/runtime/kotlin/jvm/functions/Function1;"
private const val SETTINGS_SESSION = "Lapp/reseam/runtime/SettingsSession;"
private const val SHOWN_PAGE = $$"Lapp/reseam/runtime/SettingsSession$Shown;"
private const val BUILT_PAGE = "Lapp/reseam/runtime/BuiltPage;"
private const val SCROLL_VIEW = "Landroid/widget/ScrollView;"
private const val SEARCH_BAR = "Lapp/reseam/runtime/ui/SearchBar;"

private object SearchResults : ExtClass("app.reseam.runtime.SearchResults") {
    val view by field("Landroid/widget/LinearLayout;")
    val bundle by field("Lapp/reseam/runtime/ReseamBundle;")
    val show by method("Ljava/lang/String;")
}

internal fun installSettingsSearch() {
    val navigation = klass(SEARCH_BAR)
    val opener = "patch_openSettingsPage"
    navigation.classDef.addField(NewField(opener, OPEN_PAGE, AccessFlags.PUBLIC.toUInt()))
    val callback = navigation.field(opener)

    // Adapt the runtime's relocated Kotlin callback to the extension's interface.
    navigation.classDef.addInterface(SettingsSearchUi.Navigator.descriptor)
    navigation.addMethod("patch_openPage", "(Ljava/lang/String;)V") {
        thisObject.field(callback).callInterface(OPEN_PAGE, "invoke", "(Ljava/lang/Object;)Ljava/lang/Object;", param(0))
        returnVoid()
    }

    val page = SettingsScreen.settingsPage.target
    val open = page.reserveLocal("rvxSearchOpen", OPEN_PAGE)
    page.before { local(open).assign(param(4)) }
    page.point {
        invokeVirtual { owner(SEARCH_BAR); name("onQueryChange") }
    }.captureArgumentAs("search", 0, SEARCH_BAR).after {
        val search = capture("search")
        search.set(callback, local(open))
        SettingsSearchUi.install(search, param(0), param(1))
    }
    page.after {
        val scroll = result.callVirtual(BUILT_PAGE, "getScroll", "()$SCROLL_VIEW")
        SettingsSearchUi.reveal(scroll, param(0), param(2))
    }

    val session = klass(SETTINGS_SESSION)
    val shown = session.field("shown")
    session.addMethod("patch_leaveSearch", "()Z") {
        val current = thisObject.field(shown)
        whenNotNull(current) {
            val built = current.callVirtual(SHOWN_PAGE, "getPage", "()$BUILT_PAGE")
            returnValue(SettingsSearchUi.leaveSearch(built.callVirtual(BUILT_PAGE, "getScroll", "()$SCROLL_VIEW")))
        }
        returnValue(bool(false))
    }
    klass("app.reseam.runtime.SettingsPanel").method("back").point {
        invokeVirtual { owner($$"app.reseam.runtime.PanelState$Visible"); name("getSession") }
    }.next { resultOf() }.captureAs("session", SETTINGS_SESSION).after {
        whenTrue(capture("session").callVirtual(SETTINGS_SESSION, "patch_leaveSearch", "()Z")) { returnVoid() }
    }

    klass("app.reseam.runtime.SettingRows").method("create").after {
        val key = param(0).callVirtual("app.reseam.runtime.SchemaSetting", "getKey", "()Ljava/lang/String;")
        SettingsSearchUi.tagRow(result, key)
    }
    SearchResults.show.target.after {
        SettingsSearchUi.bindResults(thisObject.field(SearchResults.view), thisObject.field(SearchResults.bundle))
    }
}
