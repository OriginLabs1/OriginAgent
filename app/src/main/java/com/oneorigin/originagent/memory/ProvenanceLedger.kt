package com.oneorigin.originagent.memory

import com.oneorigin.originagent.domain.ProvenanceRecord
import com.oneorigin.originagent.util.Hash
import com.oneorigin.originagent.util.Ids
import com.oneorigin.originagent.util.JsonCodec
import com.oneorigin.originagent.util.NativeBridge
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.io.File

/**
 * Append-only hash chain. Verification works offline and detects any edited record.
 *
 * New records are version 2: SHA-256 over a canonical payload reconstructed from the stored
 * fields. Legacy version-1 (FNV-1a) records remain readable so existing installations keep
 * their history.
 */
class ProvenanceLedger(baseDir: File) {
    private val directory = File(baseDir, "origin").apply { mkdirs() }
    private val file = File(directory, "provenance.jsonl")
    private val mutex = Mutex()

    suspend fun append(
        action: String,
        actor: String,
        subjectId: String,
        details: String
    ): ProvenanceRecord = mutex.withLock {
        val existing = readLocked()
        val lines = if (file.exists()) file.readLines() else emptyList()
        // Never write on top of a damaged chain: a skipped line would silently fork history.
        check(existing.size == lines.size) { "Provenance ledger is damaged; refusing to append" }

        val previous = existing.lastOrNull()?.hash ?: Hash.ZERO_HASH_64
        val timestamp = System.currentTimeMillis()
        val id = Ids.next("prov")
        val canonical = Hash.canonicalV2(id, action, actor, subjectId, details, timestamp, previous)
        val hash = Hash.sha256(canonical)
        val record = ProvenanceRecord(
            id = id,
            action = action,
            actor = actor,
            subjectId = subjectId,
            details = details,
            timestamp = timestamp,
            previousHash = previous,
            hash = hash,
            version = 2,
            sequence = existing.size
        )
        file.appendText(
            JsonCodec.encode(
                mapOf(
                    "schema" to "origin.provenance/v2",
                    "id" to record.id,
                    "sequence" to record.sequence,
                    "version" to record.version,
                    "action" to action,
                    "actor" to actor,
                    "subjectId" to subjectId,
                    "details" to details,
                    "timestamp" to timestamp,
                    "previousHash" to previous,
                    "hash" to hash,
                    "hashAlg" to "sha256",
                    "canonicalization" to Hash.CANONICALIZATION_V2,
                    // Cached for readers; verification always recomputes it from the fields.
                    "payload" to canonical
                )
            ) + "\n"
        )
        record
    }

    suspend fun all(): List<ProvenanceRecord> = mutex.withLock { readLocked() }

    suspend fun verify(): Boolean = mutex.withLock {
        if (!file.exists()) return@withLock true
        val lines = file.readLines()
        if (lines.isEmpty()) return@withLock true

        var previous: String? = null
        var allVersion1 = true
        for ((index, line) in lines.withIndex()) {
            if (line.isBlank()) return@withLock false
            val map = JsonCodec.decode(line)
            if (map.isEmpty()) return@withLock false

            val id = map["id"] ?: return@withLock false
            val action = map["action"] ?: return@withLock false
            val actor = map["actor"] ?: return@withLock false
            val subjectId = map["subjectId"] ?: return@withLock false
            val details = map["details"] ?: return@withLock false
            val timestamp = map["timestamp"]?.toLongOrNull() ?: return@withLock false
            val previousHash = map["previousHash"] ?: return@withLock false
            val hash = map["hash"] ?: return@withLock false
            val version = map["version"]?.toIntOrNull() ?: 1

            val expectedPrevious = previous
                ?: if (version >= 2) Hash.ZERO_HASH_64 else Hash.ZERO_HASH_16
            if (previousHash != expectedPrevious) return@withLock false

            when (version) {
                1 -> {
                    val payload = map["payload"] ?: return@withLock false
                    if (Hash.fnv1a64(payload) != hash) return@withLock false
                    if (!payload.contains("prev=$previousHash")) return@withLock false
                }
                2 -> {
                    allVersion1 = false
                    if (!Hash.isSha256(hash)) return@withLock false
                    // Reconstruct from the stored fields. The cached payload is ignored on
                    // purpose: editing a field must invalidate the record.
                    val canonical = Hash.canonicalV2(
                        id, action, actor, subjectId, details, timestamp, previousHash
                    )
                    if (Hash.sha256(canonical) != hash) return@withLock false
                }
                else -> return@withLock false
            }
            previous = hash
        }

        if (!allVersion1) return@withLock true
        // The optional native checker understands the legacy serialized form only. Kotlin
        // remains authoritative for version-2 records.
        val serialized = lines.mapNotNull { line ->
            val map = JsonCodec.decode(line)
            val payload = map["payload"] ?: return@mapNotNull null
            val hash = map["hash"] ?: return@mapNotNull null
            Hash.serialize(payload, hash)
        }
        serialized.size == lines.size && NativeBridge.structuralChainCheck(serialized)
    }

    suspend fun exportRecords(): List<Map<String, Any?>> = all().map { record ->
        mapOf(
            "type" to "provenance",
            "schema" to if (record.version >= 2) "origin.provenance/v2" else "origin.provenance/v1",
            "id" to record.id,
            "sequence" to record.sequence,
            "version" to record.version,
            "action" to record.action,
            "actor" to record.actor,
            "subjectId" to record.subjectId,
            "details" to record.details,
            "timestamp" to record.timestamp,
            "previousHash" to record.previousHash,
            "hash" to record.hash,
            "hashAlg" to if (record.version >= 2) "sha256" else "fnv1a64",
            "canonicalization" to if (record.version >= 2) Hash.CANONICALIZATION_V2 else "origin.canonical/v1",
            "payload" to if (record.version >= 2) {
                Hash.canonicalV2(
                    record.id, record.action, record.actor, record.subjectId,
                    record.details, record.timestamp, record.previousHash
                )
            } else {
                Hash.chainPayload(
                    record.action, record.actor, record.subjectId,
                    record.details, record.timestamp, record.previousHash
                )
            }
        )
    }

    private fun readLocked(): List<ProvenanceRecord> {
        if (!file.exists()) return emptyList()
        return file.readLines().mapIndexedNotNull { index, line ->
            val map = JsonCodec.decode(line)
            val id = map["id"] ?: return@mapIndexedNotNull null
            val hash = map["hash"] ?: return@mapIndexedNotNull null
            ProvenanceRecord(
                id = id,
                action = map["action"] ?: "unknown",
                actor = map["actor"] ?: "unknown",
                subjectId = map["subjectId"] ?: "",
                details = map["details"] ?: "",
                timestamp = map["timestamp"]?.toLongOrNull() ?: 0L,
                previousHash = map["previousHash"] ?: Hash.ZERO_HASH_16,
                hash = hash,
                version = map["version"]?.toIntOrNull() ?: 1,
                sequence = map["sequence"]?.toIntOrNull() ?: index
            )
        }
    }
}
