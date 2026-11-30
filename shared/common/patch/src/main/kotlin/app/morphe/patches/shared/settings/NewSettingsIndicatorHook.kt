package app.morphe.patches.shared.settings

import app.morphe.extension.shared.settings.bindings.NewSettingsIndicator
import app.reseam.patch.ExtClass
import app.reseam.patch.PatchRuntime
import app.reseam.patch.after
import app.reseam.patch.before
import app.reseam.patch.point
import app.reseam.patch.reserveLocal

private object SettingRows : ExtClass("app.reseam.runtime.SettingRows") {
    val create by method(
        "Lapp/reseam/runtime/SchemaSetting;",
        returns = "Lapp/reseam/runtime/ui/ListItem;",
    )
}

private const val PAGE = $$"Lapp/reseam/runtime/SettingsSchema$Page;"
private const val PAGE_LINK = $$"Lapp/reseam/runtime/PageRow$Link;"

/** Hooks preference rows in pages and search, plus the links that open settings pages. */
fun PatchRuntime.installNewSettingsIndicator() {
    val create = SettingRows.create.target
    val title = create.reserveLocal("title", "Ljava/lang/CharSequence;")
    val listItem = create.point {
        invokeVirtual { owner("app.reseam.runtime.ui.Ui"); name("listItem") }
    }
    listItem.captureArgumentAs("title", 1).before { local(title).assign(capture("title")) }
    listItem.next { resultOf() }
        .captureAs("row")
        .after {
            val key = param(0).callVirtual("app.reseam.runtime.SchemaSetting", "getKey", "()Ljava/lang/String;")
            val bundle = thisObject.callVirtual(
                "app.reseam.runtime.SettingRows", "getBundle", "()Lapp/reseam/runtime/ReseamBundle;",
            )
            NewSettingsIndicator.markRow(bundle, capture("row"), key, local(title))
        }

    val settingsPage = SettingsScreen.settingsPage.target
    val pageId = settingsPage.reserveLocal("rvxIndicatorPage", "Ljava/lang/String;")
    val pageTitle = settingsPage.reserveLocal("rvxIndicatorTitle", "Ljava/lang/CharSequence;")
    val pageLink = settingsPage.point {
        invokeVirtual { owner(PAGE_LINK); name("getPage") }
    }.next {
        invokeVirtual { owner(PAGE); name("getTitle") }
    }
    pageLink.captureArgumentAs("page", 0, PAGE).before {
        local(pageId).assign(capture("page").callVirtual(PAGE, "getId", "()Ljava/lang/String;"))
    }
    val pageItem = pageLink.next {
        invokeVirtual { owner("app.reseam.runtime.ui.Ui"); name("listItem") }
    }
    pageItem.captureArgumentAs("title", 1).before { local(pageTitle).assign(capture("title")) }
    pageItem.next { resultOf() }.captureAs("row").after {
        NewSettingsIndicator.markPage(param(0), capture("row"), local(pageId), local(pageTitle))
    }
}
