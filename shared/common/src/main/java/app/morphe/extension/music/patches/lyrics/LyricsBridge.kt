@file:JvmName("LyricsBridge")

package app.morphe.extension.music.patches.lyrics

import app.reseam.runtime.Export

@Export
external fun defaultTab(): Any

@Export
external fun parseTab(defaultTab: Any, tab: ByteArray): Any

@Export
external fun appendTab(tabsBuilder: Any, tab: Any)

@Export
external fun serializeTabRenderer(tab: Any): ByteArray?

@Export
external fun removeTab(tabController: Any, tab: Any)

@Export
external fun panelIdentifier(panel: Any): String?
