@file:JvmName("InAppDownloadsBridge")

package app.morphe.extension.youtube.patches

import app.reseam.runtime.Export

@Export
external fun isOfflineSettingCategory(settingCategory: Any?): Boolean

/** An offline setting category with the settings of the server all off. */
@Export
external fun newOfflineSettingCategory(): Any

@Export
external fun setSkipCollapsed(command: Any, skipCollapsed: Boolean)

@Export
external fun presenceBits(command: Any): Int

@Export
external fun setPresenceBits(command: Any, bits: Int)
