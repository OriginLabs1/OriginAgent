package com.oneorigin.originagent

import com.oneorigin.originagent.models.ModelCatalog
import com.oneorigin.originagent.models.ModelKind
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ModelCatalogTest {

    @Test
    fun everyModelHasAUniqueId() {
        val ids = ModelCatalog.ALL.map { it.id }
        assertEquals(ids.size, ids.toSet().size)
    }

    @Test
    fun noDeterministicToolEngineIsAdvertised() {
        assertTrue(ModelCatalog.ALL.none { it.kind == ModelKind.LOCAL_DETERMINISTIC })
    }

    @Test
    fun remoteDescriptorsDeclareAnEndpointContract() {
        val remote = ModelCatalog.ALL.filter { it.isRemote }
        assertTrue(remote.size >= 4)
        remote.forEach { model ->
            assertNotNull(model.modelName)
            assertTrue(model.description.isNotBlank())
            assertTrue(model.limitations.isNotBlank())
            assertTrue(model.providerId.isNotBlank())
        }
        assertTrue(ModelCatalog.OPENAI.requiresApiKey)
        assertTrue(ModelCatalog.OPENROUTER.requiresApiKey)
        assertFalse(ModelCatalog.OLLAMA.requiresApiKey)
    }

    @Test
    fun everyLocalChatModelIsRealDownloadableGguf() {
        assertEquals(5, ModelCatalog.LOCAL_MODELS.size)
        ModelCatalog.LOCAL_MODELS.forEach { model ->
            assertEquals(ModelKind.LOCAL_NATIVE, model.kind)
            assertTrue(model.isDownloadable)
            assertNotNull(model.downloadSpec)
            assertTrue(model.downloadSpec!!.fileName.endsWith(".gguf"))
            assertTrue(model.capabilities.contains("chat"))
            assertFalse(model.description.contains("user-supplied", ignoreCase = true))
        }
        assertTrue(ModelCatalog.CHAT_MODELS.containsAll(ModelCatalog.LOCAL_MODELS))
    }

    @Test
    fun lookupByKnownAndUnknownId() {
        assertNotNull(ModelCatalog.byId("remote.custom"))
        assertNotNull(ModelCatalog.byId("local.bitnet.b1.58.2b4t"))
        assertEquals(null, ModelCatalog.byId("does.not.exist"))
    }
}
