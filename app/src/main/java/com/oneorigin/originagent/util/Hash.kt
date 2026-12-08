package com.oneorigin.originagent.util

import java.security.MessageDigest

/**
 * Provenance hashing.
 *
 * Version 2 uses SHA-256 over a canonical, length-prefixed payload reconstructed from the
 * stored fields. Editing any field therefore invalidates the record even when a cached
 * payload string is left untouched.
 *
 * Version 1 (FNV-1a 64-bit) remains readable so existing ledgers keep verifying. New records
 * are always written as version 2.
 */
object Hash {
    private const val OFFSET: ULong = 14695981039346656037u
    private const val PRIME: ULong = 1099511628211u
    private const val SEPARATOR = "\u0001"
    const val ZERO_HASH_16 = "0000000000000000"
    const val ZERO_HASH_64 = "0000000000000000000000000000000000000000000000000000000000000000"
    const val CANONICALIZATION_V2 = "origin.canonical/v2"

    fun fnv1a64(input: String): String {
        var hash = OFFSET
        for (byte in input.toByteArray(Charsets.UTF_8)) {
            hash = (hash xor byte.toUInt().toULong()) * PRIME
        }
        return hash.toString(16).padStart(16, '0')
    }

    fun sha256(input: String): String {
        val digest = MessageDigest.getInstance("SHA-256").digest(input.toByteArray(Charsets.UTF_8))
        return buildString(digest.size * 2) {
            for (byte in digest) {
                val value = byte.toInt() and 0xFF
                append(HEX[value ushr 4]).append(HEX[value and 0x0F])
            }
        }
    }

    /**
     * Canonical v2 payload. Every field is prefixed with its UTF-8 byte length, so field
     * boundaries cannot be forged by embedding separators in user text.
     */
    fun canonicalV2(
        id: String,
        action: String,
        actor: String,
        subjectId: String,
        details: String,
        timestamp: Long,
        previousHash: String
    ): String {
        val fields = listOf(
            "origin.provenance/v2",
            id,
            action,
            actor,
            subjectId,
            details,
            timestamp.toString(),
            previousHash
        )
        return buildString {
            for (field in fields) {
                append(field.toByteArray(Charsets.UTF_8).size)
                append(':')
                append(field)
            }
        }
    }

    /** Version 1 canonical payload, kept only for verifying legacy records. */
    fun chainPayload(
        action: String,
        actor: String,
        subjectId: String,
        details: String,
        timestamp: Long,
        previousHash: String
    ): String = listOf(
        "action=$action", "actor=$actor", "subject=$subjectId",
        "details=$details", "time=$timestamp", "prev=$previousHash"
    ).joinToString("|")

    fun serialize(payload: String, hash: String): String = payload + SEPARATOR + hash

    /** Verifies a serialized version-1 chain of canonical payload-to-hash pairs (one per line). */
    fun verifySerializedChain(lines: List<String>): Boolean {
        var previous = ZERO_HASH_16
        for (line in lines) {
            val parts = line.split(SEPARATOR, limit = 2)
            if (parts.size != 2) return false
            if (fnv1a64(parts[0]) != parts[1]) return false
            if (!parts[0].contains("prev=$previous")) return false
            previous = parts[1]
        }
        return true
    }

    fun isSha256(value: String): Boolean =
        value.length == 64 && value.all { it in '0'..'9' || it in 'a'..'f' }

    private val HEX = "0123456789abcdef".toCharArray()
}
