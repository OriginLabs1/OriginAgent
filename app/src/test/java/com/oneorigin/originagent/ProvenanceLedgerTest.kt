package com.oneorigin.originagent

import com.oneorigin.originagent.memory.ProvenanceLedger
import com.oneorigin.originagent.util.Hash
import com.oneorigin.originagent.util.JsonCodec
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class ProvenanceLedgerTest {

    @Test
    fun `chain verifies after appends and fails after tampering`() = runBlocking {
        val dir = File(System.getProperty("java.io.tmpdir"), "origin-test-${System.nanoTime()}")
        val ledger = ProvenanceLedger(dir)
        assertTrue(ledger.verify())

        ledger.append("intent.received", "test", "intent_1", "hello")
        ledger.append("plan.created", "test", "plan_1", "calculator")
        assertTrue(ledger.verify())

        val file = File(File(dir, "origin"), "provenance.jsonl")
        val tampered = file.readText().replace("hello", "hacked")
        file.writeText(tampered)
        assertFalse(ledger.verify())
    }

    @Test
    fun `new records are sha256 version two and chain correctly`() = runBlocking {
        val dir = File(System.getProperty("java.io.tmpdir"), "origin-test-v2-${System.nanoTime()}")
        val ledger = ProvenanceLedger(dir)
        val first = ledger.append("intent.received", "test", "intent_1", "hello")
        val second = ledger.append("result.completed", "test", "intent_1", "verified")

        assertEquals(2, first.version)
        assertEquals(2, second.version)
        assertTrue(Hash.isSha256(first.hash))
        assertTrue(Hash.isSha256(second.hash))
        assertEquals(first.hash, second.previousHash)
        assertEquals(1, second.sequence)
    }

    @Test
    fun `editing a stored field invalidates version two even when payload is untouched`() = runBlocking {
        val dir = File(System.getProperty("java.io.tmpdir"), "origin-test-field-${System.nanoTime()}")
        val ledger = ProvenanceLedger(dir)
        ledger.append("intent.received", "test", "intent_1", "hello")

        val file = File(File(dir, "origin"), "provenance.jsonl")
        val tampered = file.readText().replace("\"details\":\"hello\"", "\"details\":\"hacked\"")
        file.writeText(tampered)

        // The cached payload still hashes to the stored hash, but verification reconstructs
        // the canonical payload from the fields and must fail closed.
        assertTrue(tampered.contains("\"details\":\"hacked\""))
        assertFalse(ledger.verify())
    }

    @Test
    fun `legacy version one records remain readable and can be extended`() = runBlocking {
        val dir = File(System.getProperty("java.io.tmpdir"), "origin-test-legacy-${System.nanoTime()}")
        val origin = File(dir, "origin").apply { mkdirs() }
        val file = File(origin, "provenance.jsonl")
        val payload = Hash.chainPayload(
            "intent.received", "test", "intent_1", "hello", 123L, Hash.ZERO_HASH_16
        )
        val hash = Hash.fnv1a64(payload)
        file.writeText(
            JsonCodec.encode(
                mapOf(
                    "id" to "prov_legacy",
                    "action" to "intent.received",
                    "actor" to "test",
                    "subjectId" to "intent_1",
                    "details" to "hello",
                    "timestamp" to 123L,
                    "previousHash" to Hash.ZERO_HASH_16,
                    "hash" to hash,
                    "payload" to payload
                )
            ) + "\n"
        )

        val ledger = ProvenanceLedger(dir)
        assertTrue(ledger.verify())
        assertEquals(1, ledger.all().single().version)

        val appended = ledger.append("result.completed", "test", "intent_1", "verified")
        assertEquals(2, appended.version)
        assertTrue(ledger.verify())
    }

    @Test
    fun `malformed ledger line fails closed`() = runBlocking {
        val dir = File(System.getProperty("java.io.tmpdir"), "origin-test-malformed-${System.nanoTime()}")
        val ledger = ProvenanceLedger(dir)
        ledger.append("intent.received", "test", "intent_1", "hello")
        val file = File(File(dir, "origin"), "provenance.jsonl")
        file.appendText("{not valid json}\n")
        assertFalse(ledger.verify())
    }

    @Test
    fun `hash chain payload verification detects reorder`() {
        val first = Hash.chainPayload("a", "b", "c", "d", 1L, "0000000000000000")
        val second = Hash.chainPayload("a", "b", "c", "d", 2L, Hash.fnv1a64(first))
        val good = listOf(
            Hash.serialize(first, Hash.fnv1a64(first)),
            Hash.serialize(second, Hash.fnv1a64(second))
        )
        assertTrue(Hash.verifySerializedChain(good))
        assertFalse(Hash.verifySerializedChain(good.asReversed()))
    }
}
