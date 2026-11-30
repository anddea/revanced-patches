@file:JvmName("CommentsPanelActions")

package app.morphe.extension.shared.patches

import android.support.v7.widget.RecyclerView
import app.reseam.runtime.Export

@Export
external fun engagementPanelId(engagementPanelMessage: Any): String?

@Export
external fun recyclerView(engagementPanel: Any): `j$`.util.Optional<*>

@Export
external fun smoothScrollToPosition(recyclerView: RecyclerView, position: Int)
