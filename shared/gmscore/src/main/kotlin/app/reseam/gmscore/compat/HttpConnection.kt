// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-FileCopyrightText: 2026 anddea
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.gmscore.compat

import java.net.HttpURLConnection
import java.net.URL

inline fun <T> openHttp(url: String, block: HttpURLConnection.() -> T): T {
    val connection = (URL(url).openConnection() as HttpURLConnection).apply {
        connectTimeout = 30_000
        readTimeout = 30_000
        instanceFollowRedirects = false
    }
    return try {
        connection.block()
    } finally {
        connection.disconnect()
    }
}

fun HttpURLConnection.send(body: ByteArray) {
    doOutput = true
    setFixedLengthStreamingMode(body.size)
    outputStream.use { it.write(body) }
}
