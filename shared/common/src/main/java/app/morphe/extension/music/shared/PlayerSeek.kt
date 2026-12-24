@file:JvmName("PlayerSeek")

package app.morphe.extension.music.shared

import app.reseam.runtime.Export

@Export
external fun seekPlayer(player: Any, seekTime: Long): Boolean

@Export
external fun seekMdxPlayer(director: Any, seekTime: Long): Boolean
