// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.gmscore.signin

import android.content.ContentProvider
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.database.Cursor
import android.database.MatrixCursor
import android.net.Uri
import android.os.ParcelFileDescriptor
import android.provider.OpenableColumns
import app.reseam.runtime.Export
import java.io.File

private const val APK_TYPE = "application/vnd.android.package-archive"
private const val FILE_NAME = "reseam-keyring.apk"

/** Hands the Reseam Keyring this app ships to the phone's own installer, which [keyringInstallerIntent] opens. */
@Export
class KeyringProvider : ContentProvider() {
    override fun onCreate() = true

    override fun getType(uri: Uri) = APK_TYPE

    override fun openFile(uri: Uri, mode: String): ParcelFileDescriptor = ParcelFileDescriptor.open(apk(), ParcelFileDescriptor.MODE_READ_ONLY)

    override fun query(uri: Uri, projection: Array<String>?, selection: String?, selectionArgs: Array<String>?, sortOrder: String?): Cursor {
        val file = mapOf(OpenableColumns.DISPLAY_NAME to FILE_NAME, OpenableColumns.SIZE to apk().length())
        val columns = projection?.filter(file::containsKey) ?: file.keys
        return MatrixCursor(columns.toTypedArray()).apply { addRow(columns.map(file::get)) }
    }

    private fun apk(): File = File(context!!.cacheDir, FILE_NAME).apply {
        context!!.assets.open(KEYRING_ASSET).use { asset -> outputStream().use(asset::copyTo) }
    }

    override fun insert(uri: Uri, values: ContentValues?) = null

    override fun delete(uri: Uri, selection: String?, selectionArgs: Array<String>?) = 0

    override fun update(uri: Uri, values: ContentValues?, selection: String?, selectionArgs: Array<String>?) = 0
}

internal fun Context.keyringInstallerIntent(): Intent =
    Intent(Intent.ACTION_VIEW)
        .setDataAndType(Uri.parse("content://$packageName.reseam.keyring/$FILE_NAME"), APK_TYPE)
        .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
