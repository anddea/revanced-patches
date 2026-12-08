// SPDX-FileCopyrightText: 2013-2026 microG Project Team
// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: Apache-2.0

package app.reseam.gmscore.signin

import android.os.Parcel
import android.os.Parcelable

private const val OBJECT_HEADER = 20293
private const val VARIABLE_SIZE = 0xFFFF

/** The fields of a Play services SafeParcelable, read from its parcel by number, as the app's own getters are renamed. */
internal class SafeParcelFields private constructor(private val parcel: Parcel, private val starts: Map<Int, Int>) {
    fun string(id: Int): String? = at(id) { parcel.readString() }

    fun bool(id: Int): Boolean = at(id) { parcel.readInt() != 0 } ?: false

    fun nested(id: Int): SafeParcelFields? = at(id) { read(parcel) }

    private fun <T> at(id: Int, read: () -> T): T? = starts[id]?.let {
        parcel.setDataPosition(it)
        read()
    }

    companion object {
        fun <T> read(value: Parcelable, use: SafeParcelFields.() -> T): T {
            val parcel = Parcel.obtain()
            return try {
                value.writeToParcel(parcel, 0)
                parcel.setDataPosition(0)
                read(parcel).use()
            } finally {
                parcel.recycle()
            }
        }

        private fun read(parcel: Parcel): SafeParcelFields {
            val (id, size) = header(parcel)
            check(id == OBJECT_HEADER) { "Not a SafeParcelable" }
            val end = parcel.dataPosition() + size
            val starts = HashMap<Int, Int>()
            while (parcel.dataPosition() < end) {
                val (field, fieldSize) = header(parcel)
                starts[field] = parcel.dataPosition()
                parcel.setDataPosition(parcel.dataPosition() + fieldSize)
            }
            return SafeParcelFields(parcel, starts)
        }

        private fun header(parcel: Parcel): Pair<Int, Int> {
            val header = parcel.readInt()
            val size = header ushr 16
            return (header and 0xFFFF) to if (size == VARIABLE_SIZE) parcel.readInt() else size
        }
    }
}

/** Writes a SafeParcelable as Play services' own serializer stores it in an intent extra. */
internal fun safeParcel(write: SafeParcelWriter.() -> Unit): ByteArray {
    val parcel = Parcel.obtain()
    return try {
        SafeParcelWriter(parcel).run { sized(OBJECT_HEADER) { write() } }
        parcel.marshall()
    } finally {
        parcel.recycle()
    }
}

internal class SafeParcelWriter(private val parcel: Parcel) {
    fun int(id: Int, value: Int) {
        parcel.writeInt((Int.SIZE_BYTES shl 16) or id)
        parcel.writeInt(value)
    }

    fun string(id: Int, value: String?) {
        value?.let { sized(id) { parcel.writeString(it) } }
    }

    fun sized(id: Int, write: () -> Unit) {
        parcel.writeInt((VARIABLE_SIZE shl 16) or id)
        val sizeAt = parcel.dataPosition()
        parcel.writeInt(0)
        val start = parcel.dataPosition()
        write()
        val end = parcel.dataPosition()
        parcel.setDataPosition(sizeAt)
        parcel.writeInt(end - start)
        parcel.setDataPosition(end)
    }
}
