package com.jesjobom.ararai.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test
import java.io.File

class ModelConfigParserTest {
    @Test
    fun `parses the fixed model configuration`() {
        val config =
            ModelConfigParser.parse(
                """
                model.id=smollm2-135m-q4
                model.name=SmolLM2 135M Q4
                model.url=https://example.com/smollm2-135m-q4.gguf
                model.fileName=smollm2-135m-q4.gguf
                model.relativePath=models/smollm2-135m-q4.gguf
                model.sha256=aaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaa
                model.expectedBytes=1234
                model.recommendedFreeRamBytes=4294967296
                inference.contextTokens=2048
                inference.promptReserveTokens=512
                inference.temperature=0.7
                inference.topP=0.9
                """.trimIndent(),
            )

        assertEquals("smollm2-135m-q4", config.id)
        assertEquals("SmolLM2 135M Q4", config.name)
        assertEquals("smollm2-135m-q4", config.family)
        assertEquals(ModelRuntime.LiteRtLm, config.runtime)
        assertEquals(ModelArtifactFormat.LiteRtLmBundle, config.artifactFormat)
        assertEquals(ModelAccelerationPolicy.GpuPreferred, config.acceleration)
        assertEquals(emptyList<String>(), config.fallbackUrls)
        assertEquals(true, config.inputCapabilities.text)
        assertEquals(false, config.inputCapabilities.image)
        assertEquals(false, config.inputCapabilities.audio)
        assertEquals(false, config.reasoningCapabilities.request)
        assertEquals(false, config.reasoningCapabilities.output)
        assertEquals(emptySet<String>(), config.toolCapabilities.toolNames)
        assertEquals(emptySet<String>(), config.toolCapabilities.authoringToolNames)
        assertEquals(emptySet<String>(), config.toolCapabilities.authoringProtocolNames)
        assertEquals("models/smollm2-135m-q4.gguf", config.relativePath)
        assertEquals(1234L, config.expectedBytes)
        assertEquals(4294967296L, config.recommendedFreeRamBytes)
        val inference = config.requireInference()
        assertEquals(2048, inference.contextTokens)
        assertEquals(512, inference.promptReserveTokens)
        assertEquals(0.7f, inference.temperature)
        assertEquals(0.9f, inference.topP)
        assertEquals(40, inference.topK)
        assertEquals(0.05f, inference.minP)
        assertEquals(1.10f, inference.repeatPenalty)
    }

    @Test
    fun `parses explicit model family`() {
        val config = ModelConfigParser.parse(
            validRawConfig() +
                """

                model.family=gemma-4
                """.trimIndent(),
        )

        assertEquals("gemma-4", config.family)
    }

    @Test
    fun `parses optional fallback download urls`() {
        val config =
            ModelConfigParser.parse(
                validRawConfig() +
                    """

                    model.fallbackUrls=https://mirror.example.com/a.gguf, https://mirror.example.com/b.gguf
                    """.trimIndent(),
            )

        assertEquals(
            listOf(
                "https://mirror.example.com/a.gguf",
                "https://mirror.example.com/b.gguf",
            ),
            config.fallbackUrls,
        )
    }

    @Test
    fun `parses explicit multimodal input capabilities`() {
        val config =
            ModelConfigParser.parse(
                validRawConfig() +
                    """

                    model.capabilities.input.image=true
                    model.capabilities.input.audio=true
                    """.trimIndent(),
            )

        assertEquals(true, config.inputCapabilities.text)
        assertEquals(true, config.inputCapabilities.image)
        assertEquals(true, config.inputCapabilities.audio)
    }

    @Test
    fun `parses explicit reasoning capabilities`() {
        val config =
            ModelConfigParser.parse(
                validRawConfig() +
                    """

                    model.capabilities.reasoning.request=true
                    model.capabilities.reasoning.output=true
                    """.trimIndent(),
            )

        assertEquals(true, config.reasoningCapabilities.request)
        assertEquals(true, config.reasoningCapabilities.output)
    }

    @Test
    fun `parses explicit knowledge tool capabilities`() {
        val config =
            ModelConfigParser.parse(
                validRawConfig() +
                    """

                    model.capabilities.knowledgeTools=wikipedia_search, calendar_lookup
                    """.trimIndent(),
            )

        assertEquals(
            setOf("wikipedia_search", "calendar_lookup"),
            config.toolCapabilities.toolNames,
        )
    }

    @Test
    fun `parses explicit widget authorship separately from normal model tools`() {
        val config = ModelConfigParser.parse(
            validRawConfig() +
                """

                model.capabilities.tools=wikipedia_search
                model.capabilities.authoringTools=propose_widget
                """.trimIndent(),
        )

        assertEquals(setOf("wikipedia_search"), config.toolCapabilities.toolNames)
        assertEquals(setOf(PROPOSE_WIDGET_TOOL_NAME), config.toolCapabilities.authoringToolNames)
    }

    @Test
    fun `parses versioned widget authoring protocol separately from the historical capture tool`() {
        val config = ModelConfigParser.parse(
            validRawConfig() +
                """

                model.capabilities.authoringProtocols=widget_authoring_pipeline_v1
                """.trimIndent(),
        )

        assertEquals(setOf(WIDGET_AUTHORING_PIPELINE_V1), config.toolCapabilities.authoringProtocolNames)
        assertEquals(emptySet<String>(), config.toolCapabilities.authoringToolNames)
        assertFalse(config.toolCapabilities.supportsAuthoring(PROPOSE_WIDGET_TOOL_NAME))
        assertEquals(true, config.toolCapabilities.supportsAuthoringProtocol(WIDGET_AUTHORING_PIPELINE_V1))
    }

    @Test
    fun `rejects unknown or malformed widget authoring declarations`() {
        listOf("calendar_agent", "propose-widget", "PROPOSE_WIDGET").forEach { capability ->
            assertInvalid(
                raw = validRawConfig() +
                    """

                    model.capabilities.authoringTools=$capability
                    """.trimIndent(),
                expectedMessage = "unsupported model authoring tool capability",
            )
        }
    }

    @Test
    fun `rejects unknown widget authoring protocol declarations`() {
        listOf("widget_authoring_pipeline_v2", "widget-authoring-pipeline-v1").forEach { capability ->
            assertInvalid(
                raw = validRawConfig() +
                    """

                    model.capabilities.authoringProtocols=$capability
                    """.trimIndent(),
                expectedMessage = "unsupported model authoring protocol capability",
            )
        }
    }

    @Test
    fun `parses configured runtime metadata`() {
        val config =
            ModelConfigParser.parse(
                """
                model.id=gemma-litert
                model.name=Gemma LiteRT
                model.runtime=litert_lm
                model.artifactFormat=litert_lm_bundle
                model.acceleration=cpu_only
                model.url=https://example.com/gemma-litert.task
                model.fileName=gemma-litert.task
                model.relativePath=models/litert-lm/gemma-litert.task
                model.sha256=aaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaa
                model.expectedBytes=1234
                inference.contextTokens=2048
                inference.promptReserveTokens=512
                inference.temperature=0.7
                inference.topP=0.9
                """.trimIndent(),
            )

        assertEquals(ModelRuntime.LiteRtLm, config.runtime)
        assertEquals(ModelArtifactFormat.LiteRtLmBundle, config.artifactFormat)
        assertEquals(ModelAccelerationPolicy.CpuOnly, config.acceleration)
        assertEquals("models/litert-lm/gemma-litert.task", config.relativePath)
    }

    @Test
    fun `parses utility transcription model without LLM inference settings`() {
        val config =
            ModelConfigParser.parse(
                """
                model.id=whisper-base
                model.name=Whisper Base
                model.runtime=whisper_cpp
                model.artifactFormat=whisper_ggml
                model.acceleration=cpu_only
                model.purposes=utility
                model.tasks=transcription
                model.url=https://example.com/ggml-base.bin
                model.fileName=ggml-base.bin
                model.relativePath=models/utility/whisper/ggml-base.bin
                model.sha256=aaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaa
                model.expectedBytes=1234
                """.trimIndent(),
            )

        assertEquals(ModelRuntime.WhisperCpp, config.runtime)
        assertEquals(ModelArtifactFormat.WhisperGgml, config.artifactFormat)
        assertEquals(setOf(ModelPurpose.Utility), config.purposes)
        assertEquals(setOf(ModelTask.Transcription), config.tasks)
        assertEquals(null, config.inference)
    }

    @Test
    fun `accepts normalized nested model path`() {
        val config =
            ModelConfigParser.parse(
                validRawConfig().replace(
                    "model.relativePath=models/smollm2-135m-q4.gguf",
                    "model.relativePath=models/family/variant/model.task",
                ),
            )

        assertEquals("models/family/variant/model.task", config.relativePath)
    }

    @Test
    fun `rejects paths outside or not normalized under models`() {
        val invalidPaths =
            listOf(
                "/models/model.task",
                "model.task",
                "models",
                "models/",
                "models//model.task",
                "models/./model.task",
                "models/family/../model.task",
                "models\\\\model.task",
            )

        invalidPaths.forEach { relativePath ->
            try {
                ModelConfigParser.parse(
                    validRawConfig().replace(
                        "models/smollm2-135m-q4.gguf",
                        relativePath,
                    ),
                )
                fail("Expected path to be rejected: $relativePath")
            } catch (_: IllegalArgumentException) {
                // Expected: every configured path must be normalized below models/.
            }
        }
    }

    @Test
    fun `parses catalog with multiple configured models`() {
        val catalog =
            ModelConfigParser.parseCatalog(
                """
                models.count=2
                models.defaultId=tiny
                chat.systemPrompt=Be brief.
                models.0.id=tiny
                models.0.name=Tiny Model
                models.0.url=https://example.com/tiny.gguf
                models.0.fileName=tiny.gguf
                models.0.relativePath=models/tiny.gguf
                models.0.sha256=aaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaa
                models.0.expectedBytes=1234
                models.0.inference.contextTokens=1024
                models.0.inference.promptReserveTokens=128
                models.0.inference.temperature=0.7
                models.0.inference.topP=0.9
                models.1.id=small
                models.1.name=Small Model
                models.1.url=https://example.com/small.gguf
                models.1.fileName=small.gguf
                models.1.relativePath=models/small.gguf
                models.1.sha256=bbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbb
                models.1.expectedBytes=5678
                models.1.inference.contextTokens=2048
                models.1.inference.promptReserveTokens=256
                models.1.inference.temperature=0.6
                models.1.inference.topP=0.8
                """.trimIndent(),
            )

        assertEquals("tiny", catalog.defaultModelId)
        assertEquals("Be brief.", catalog.chat.systemPrompt)
        assertEquals(2, catalog.models.size)
        assertEquals("Tiny Model", catalog.models[0].name)
        assertEquals("Small Model", catalog.models[1].name)
        assertEquals(256, catalog.models[1].requireInference().promptReserveTokens)
    }

    private fun receiptToolsFor(modelId: String): Set<String> {
        if (modelId != "gemma-4-e4b-it-litert-lm") return emptySet()
        return setOf("read_image_text", "split_receipt")
    }

    @Test
    fun `Gemma downloads are pinned to immutable revisions`() {
        val catalog = ModelConfigParser.parseCatalog(fixedModelCatalogFile().readText())
        val pinnedRevision = Regex("/resolve/[0-9a-f]{40}/[^/]+$")
        catalog.models.filter { it.family == "gemma-4" }.forEach { model ->
            assertTrue(
                "${model.name} download URL must pin an immutable Hugging Face revision",
                pinnedRevision.containsMatchIn(model.url),
            )
        }
    }

    @Test
    fun `parses checked in fixed model catalog`() {
        val raw = fixedModelCatalogFile().readText()

        val catalog = ModelConfigParser.parseCatalog(raw)

        assertEquals("gemma-4-e2b-it-litert-lm", catalog.defaultModelId)
        assertEquals(4, catalog.models.size)
        assertEquals("Gemma 4 E2B IT LiteRT-LM", catalog.models[0].name)
        assertEquals(4294967296L, catalog.models[0].recommendedFreeRamBytes)
        assertFalse(catalog.models.any { it.runtime.displayName == "llama.cpp" })
        assertFalse(catalog.models.any { it.artifactFormat.displayName == "GGUF" })
        catalog.models.filter { it.supportsPurpose(ModelPurpose.Reasoning) }.forEach { model ->
            assertEquals("${model.name} reasoning request", true, model.reasoningCapabilities.request)
            assertEquals("${model.name} reasoning output", true, model.reasoningCapabilities.output)
        }
        val chatModels = catalog.models.filter { it.supportsTask(ModelTask.Chat) }
        assertEquals(2, chatModels.size)
        chatModels.forEach { model ->
            assertEquals(ModelRuntime.LiteRtLm, model.runtime)
            assertEquals(ModelArtifactFormat.LiteRtLmBundle, model.artifactFormat)
            assertEquals("gemma-4", model.family)
            assertEquals(
                setOf(
                    "wikipedia_pages",
                    "wikipedia_on_this_day",
                    "web_search",
                    "calculator",
                    "weather_forecast",
                    "memory_write",
                ) + receiptToolsFor(model.id),
                model.toolCapabilities.toolNames,
            )
        }
        chatModels.forEach { model ->
            assertEquals(emptySet<String>(), model.toolCapabilities.authoringToolNames)
        }
        assertEquals(
            emptySet<String>(),
            catalog.models.single { it.id == "gemma-4-e2b-it-litert-lm" }.toolCapabilities.authoringProtocolNames,
        )
        assertEquals(
            setOf(WIDGET_AUTHORING_PIPELINE_V1),
            catalog.models.single { it.id == "gemma-4-e4b-it-litert-lm" }.toolCapabilities.authoringProtocolNames,
        )
        val candidates = catalog.models.filter { it.supportsTask(ModelTask.Transcription) }
        assertEquals(2, candidates.size)
        assertEquals(
            268435456L,
            candidates.single { it.id == "whisper-base-q5-1" }.recommendedFreeRamBytes,
        )
        assertEquals(
            536870912L,
            candidates.single { it.id == "whisper-small-q5-1" }.recommendedFreeRamBytes,
        )
        candidates.forEach { candidate ->
            assertEquals(ModelMaturity.Experimental, candidate.maturity)
            assertEquals(setOf(ModelPurpose.Utility), candidate.purposes)
            assertEquals(null, candidate.inference)
        }
    }

    @Test
    fun `wraps legacy single model configuration as catalog`() {
        val catalog = ModelConfigParser.parseCatalog(validRawConfig())

        assertEquals("smollm2-135m-q4", catalog.defaultModelId)
        assertEquals(1, catalog.models.size)
    }

    @Test
    fun `rejects duplicate catalog model ids`() {
        try {
            ModelConfigParser.parseCatalog(
                """
                models.count=2
                models.0.id=dup
                models.0.name=First
                models.0.url=https://example.com/first.gguf
                models.0.fileName=first.gguf
                models.0.relativePath=models/first.gguf
                models.0.sha256=aaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaa
                models.0.expectedBytes=1
                models.0.inference.contextTokens=1024
                models.0.inference.promptReserveTokens=128
                models.0.inference.temperature=0.7
                models.0.inference.topP=0.9
                models.1.id=dup
                models.1.name=Second
                models.1.url=https://example.com/second.gguf
                models.1.fileName=second.gguf
                models.1.relativePath=models/second.gguf
                models.1.sha256=bbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbb
                models.1.expectedBytes=1
                models.1.inference.contextTokens=1024
                models.1.inference.promptReserveTokens=128
                models.1.inference.temperature=0.7
                models.1.inference.topP=0.9
                """.trimIndent(),
            )
            fail("Expected duplicate IDs to throw")
        } catch (error: IllegalArgumentException) {
            assertEquals("Model catalog model IDs must be unique", error.message)
        }
    }

    @Test
    fun `rejects missing required fields`() {
        try {
            ModelConfigParser.parse("model.id=missing-fields")
            fail("Expected missing fields to throw")
        } catch (_: IllegalArgumentException) {
            // Expected.
        }
    }

    @Test
    fun `rejects invalid integrity and inference bounds`() {
        assertInvalid(
            raw =
            validRawConfig().replace(
                "model.sha256=aaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaa",
                "model.sha256=not-a-sha",
            ),
            expectedMessage = "model.sha256 must be a lowercase SHA-256 hex digest",
        )
        assertInvalid(
            raw = validRawConfig().replace("model.expectedBytes=1234", "model.expectedBytes=0"),
            expectedMessage = "model.expectedBytes must be positive when present",
        )
        assertInvalid(
            raw = validRawConfig().replace("inference.topP=0.9", "inference.topP=1.1"),
            expectedMessage = "inference.topP must be between 0 and 1",
        )
        assertInvalid(
            raw = validRawConfig().replace("inference.promptReserveTokens=512", "inference.promptReserveTokens=0"),
            expectedMessage = "inference.promptReserveTokens must be positive",
        )
        assertInvalid(
            raw =
            validRawConfig().replace(
                "model.id=smollm2-135m-q4",
                "model.id=smollm2-135m-q4\nmodel.runtime=whisper_cpp",
            ),
            expectedMessage = "model.runtime and model.artifactFormat must be compatible",
        )
        assertInvalid(
            raw = validRawConfig() + "\nmodel.capabilities.input.text=false\n",
            expectedMessage = "model capabilities must enable at least one input modality",
        )
        assertInvalid(
            raw = validRawConfig() + "\nmodel.capabilities.input.text=false\nmodel.capabilities.input.image=true\n",
            expectedMessage = "image input requires text input support",
        )
    }

    private fun assertInvalid(
        raw: String,
        expectedMessage: String,
    ) {
        try {
            ModelConfigParser.parse(raw)
            fail("Expected invalid config to throw")
        } catch (error: IllegalArgumentException) {
            assertEquals(expectedMessage, error.message)
        }
    }

    private fun validRawConfig(): String =
        """
        model.id=smollm2-135m-q4
        model.name=SmolLM2 135M Q4
        model.url=https://example.com/smollm2-135m-q4.gguf
        model.fileName=smollm2-135m-q4.gguf
        model.relativePath=models/smollm2-135m-q4.gguf
        model.sha256=aaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaa
        model.expectedBytes=1234
        inference.contextTokens=2048
        inference.promptReserveTokens=512
        inference.temperature=0.7
        inference.topP=0.9
        """.trimIndent()

    private fun fixedModelCatalogFile(): File {
        val candidates =
            listOf(
                File("app/src/main/res/raw/fixed_model.properties"),
                File("src/main/res/raw/fixed_model.properties"),
            )
        return candidates.firstOrNull { it.isFile }
            ?: error("Unable to locate fixed_model.properties from ${File(".").absolutePath}")
    }
}
