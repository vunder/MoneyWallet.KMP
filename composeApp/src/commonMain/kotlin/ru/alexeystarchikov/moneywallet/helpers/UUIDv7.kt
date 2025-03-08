package ru.alexeystarchikov.moneywallet.helpers

/**
 *     DO WHAT THE FUCK YOU WANT TO PUBLIC LICENSE
 *            Version 2, December 2004
 *
 *  Copyright (C) 2024 0xShamil
 *
 *  Everyone is permitted to copy and distribute verbatim or modified
 *  copies of this license document, and changing it is allowed as long
 *  as the name is changed.
 *
 *             DO WHAT THE FUCK YOU WANT TO PUBLIC LICENSE
 *    TERMS AND CONDITIONS FOR COPYING, DISTRIBUTION AND MODIFICATION
 *
 *   0. You just DO WHAT THE FUCK YOU WANT TO.
 */

import java.security.SecureRandom
import java.util.UUID

object UUIDv7 {
    private val numberGenerator = SecureRandom()

    /**
     * @return A UUID object representing a ru.alexeystarchikov.moneywallet.helpers.UUIDv7 value.
     */
    fun randomUUID(): UUID {
        val value = randomBytes()

        val src = value
        val dst = ByteArray(value.size)
        // reorder for SQL SERVER Sort order
        dst[0] = src[12]
        dst[1] = src[13]
        dst[2] = src[14]
        dst[3] = src[15]
        dst[4] = src[10]
        dst[5] = src[11]
        dst[6] = src[8]
        dst[7] = src[9]
        dst[8] = src[6]
        dst[9] = src[7]
        dst[10] = src[0]
        dst[11] = src[1]
        dst[12] = src[2]
        dst[13] = src[3]
        dst[14] = src[4]
        dst[15] = src[5]
        // reorder for guid internal layout
        val tmp0 = dst[0]
        val tmp1 = dst[1]
        val tmp2 = dst[2]
        val tmp3 = dst[3]
        dst[0] = tmp3
        dst[1] = tmp2
        dst[2] = tmp1
        dst[3] = tmp0
        val tmp4 = dst[4]
        val tmp5 = dst[5]
        dst[4] = tmp5
        dst[5] = tmp4
        val tmp6 = dst[6]
        val tmp7 = dst[7]
        dst[6] = tmp7
        dst[7] = tmp6

//        val high = value.toLong(0)
//        val low = value.toLong(8)
        val high = dst.toLong(0)
        val low = dst.toLong(8)
        return UUID(high, low)
    }

    /**
     * Generates a 16-byte array.
     * The first 6 bytes contain the current timestamp in milliseconds.
     * The next bytes are random, with specific bits set for version and variant.
     *
     * @return A ByteArray of 16 bytes representing the ru.alexeystarchikov.moneywallet.helpers.UUIDv7.
     */
    private fun randomBytes(): ByteArray {
        val value = ByteArray(16).also { numberGenerator.nextBytes(it) }

        val timestamp = System.currentTimeMillis()
        value[0] = ((timestamp shr 40) and 0xFF).toByte()
        value[1] = ((timestamp shr 32) and 0xFF).toByte()
        value[2] = ((timestamp shr 24) and 0xFF).toByte()
        value[3] = ((timestamp shr 16) and 0xFF).toByte()
        value[4] = ((timestamp shr 8) and 0xFF).toByte()
        value[5] = (timestamp and 0xFF).toByte()

        // Set the version to 7
        value[6] = ((value[6].toInt() and 0x0F) or 0x70).toByte()

        // Set the variant to IETF variant
        value[8] = ((value[8].toInt() and 0x3F) or 0x80).toByte()

        return value
    }

    /**
     * @param offset The starting index in the ByteArray.
     * @return A Long value constructed from 8 bytes starting at the given offset.
     */
    private fun ByteArray.toLong(offset: Int = 0): Long {
        return ((this[offset].toLong() and 0xFF) shl 56) or
                ((this[offset + 1].toLong() and 0xFF) shl 48) or
                ((this[offset + 2].toLong() and 0xFF) shl 40) or
                ((this[offset + 3].toLong() and 0xFF) shl 32) or
                ((this[offset + 4].toLong() and 0xFF) shl 24) or
                ((this[offset + 5].toLong() and 0xFF) shl 16) or
                ((this[offset + 6].toLong() and 0xFF) shl 8) or
                (this[offset + 7].toLong() and 0xFF)
    }
}
