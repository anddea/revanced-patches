// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-FileCopyrightText: 2026 anddea
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.gmscore

import app.reseam.patch.ExtClass
import app.reseam.patch.PatchRuntime
import app.reseam.patch.XmlDocument
import app.reseam.patch.XmlElement
import app.reseam.patch.className

/** Adds an invisible activity that answers a request. It handles these changes itself, as restarting it would lose the request. */
internal fun PatchRuntime.addRequestActivity(activity: ExtClass) = manifest.addActivity(className(activity.descriptor)) {
    this["android:theme"] = "@android:style/Theme.Translucent.NoTitleBar"
    this["android:configChanges"] = "orientation|screenSize|smallestScreenSize|screenLayout|keyboard|keyboardHidden|uiMode"
}

internal fun XmlDocument.application(): XmlElement =
    findByTag("application").firstOrNull() ?: error("manifest has no <application> element")

internal fun XmlDocument.queryPackage(name: String) {
    queries().appendChild(createElement("package").apply { this["android:name"] = name })
}

internal fun XmlDocument.queryIntent(action: String) {
    queries().appendChild(createElement("intent").apply { appendChild(action(action)) })
}

internal fun XmlDocument.action(name: String): XmlElement = createElement("action").apply { this["android:name"] = name }

private fun XmlDocument.queries(): XmlElement =
    findByTag("queries").firstOrNull() ?: createElement("queries").also { root.appendChild(it) }

internal fun XmlDocument.component(tag: String, extension: ExtClass, exported: Boolean = false, block: XmlElement.() -> Unit = {}) =
    application().appendChild(
        createElement(tag).apply {
            this["android:name"] = className(extension.descriptor)
            this["android:exported"] = exported.toString()
            block()
        },
    )
