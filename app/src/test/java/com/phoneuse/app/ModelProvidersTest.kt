package com.phoneuse.app

import androidx.datastore.preferences.core.mutablePreferencesOf
import com.phoneuse.model.CheckErrors
import com.phoneuse.model.ModelException
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.runBlocking
import okhttp3.OkHttpClient
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test

class ModelProvidersTest {
    @Test fun onlyHostedSearchBackendsReceiveTheWebSearchHint() {
        val supported = setOf(AuthMode.CHATGPT, AuthMode.API_KEY, AuthMode.CLAUDE)
        for (mode in AuthMode.entries) {
            for (enabled in listOf(false, true)) {
                val prompt = com.phoneuse.agent.AgentPrompt.build(
                    com.phoneuse.agent.Personalization(), memoryOn = false, autoRemember = false,
                    webSearch = ModelProviders.supportsWebSearch(mode) && enabled,
                )
                assertEquals(enabled && mode in supported, com.phoneuse.agent.AgentPrompt.WEB_SEARCH_HINT in prompt)
            }
        }
    }

    @Test fun fastModeIsForTheChatGptPlanAndAnOpenAiApiKey() {
        assertEquals(listOf(AuthMode.CHATGPT, AuthMode.API_KEY), AuthMode.entries.filter { ModelProviders.supportsFast(it) })
    }

    @Test fun astraIsOfferedWithTheChatGptPlanAndWithAnApiKey() {
        for (mode in listOf(AuthMode.CHATGPT, AuthMode.API_KEY)) {
            assertTrue(ModelProviders.presets(mode).contains("gpt-6-astra"))
            assertTrue(ModelProviders.presets(mode).contains("gpt-6.1-terra"))
            assertEquals("gpt-6.3-astra", ModelProviders.presets(mode).first())
        }
    }

    @Test fun aNewerListedModelBecomesTheDefaultUnlessOneWasPicked() {
        val prefs = mutablePreferencesOf()
        assertEquals("gpt-6.3-astra", ModelProviders.chosenModel(prefs, AuthMode.CHATGPT))
        val (default, light) = ModelProviders.upgrades(AuthMode.CHATGPT, listOf("gpt-6.3-astra", "gpt-6.4-sol", "gpt-6.2-terra", "gpt-6-luna", "gpt-7-luna"))
        assertEquals("gpt-6.4-sol", default)
        assertEquals("gpt-7-luna", light)
        prefs[ModelProviders.autoPref(AuthMode.CHATGPT)] = default!!
        prefs[ModelProviders.autoLightPref(AuthMode.CHATGPT)] = light!!
        assertEquals("gpt-6.4-sol", ModelProviders.chosenModel(prefs, AuthMode.CHATGPT))
        assertEquals("gpt-7-luna", ModelProviders.lightModel(prefs, AuthMode.CHATGPT))
        prefs[ModelProviders.modelPref(AuthMode.CHATGPT)] = "gpt-6-astra"
        assertEquals("gpt-6-astra", ModelProviders.chosenModel(prefs, AuthMode.CHATGPT))
    }

    @Test fun autoUsesAvailableModelsAndKeepsTheHelperSeparate() {
        val prefs = mutablePreferencesOf()
        val mode = AuthMode.API_KEY
        val ids = listOf("gpt-6.3-astra", "gpt-6.3-sol", "gpt-7-preview", "gpt-8-mini", "gpt-9-luna", "gpt-7-astra-20261001")
        assertEquals("gpt-6.3-astra", ModelProviders.upgrades(mode, ids).first)
        assertEquals("gpt-6.10-terra", ModelProviders.upgrades(mode, ids + "gpt-6.10-terra").first)
        assertEquals("gpt-7", ModelProviders.upgrades(mode, ids + "gpt-7").first)
        assertEquals("gpt-6.2-sol", ModelProviders.upgrades(mode, listOf("gpt-6.2-sol")).first)
        prefs[ModelProviders.autoPref(mode)] = "gpt-6.2-sol"
        assertEquals("gpt-6.2-sol", ModelProviders.chosenModel(prefs, mode))
        prefs[ModelProviders.autoLightPref(AuthMode.CHATGPT)] = "gpt-7-terra"
        assertEquals(SettingsStore.ROUTINE_LIGHT_MODEL, ModelProviders.lightModel(prefs, AuthMode.CHATGPT))
    }

    @Test fun aModelPickedByHandStaysEvenIfItIsTerra() {
        val prefs = mutablePreferencesOf()
        prefs[ModelProviders.modelPref(AuthMode.CHATGPT)] = "gpt-6.1-terra"
        assertEquals("gpt-6.1-terra", ModelProviders.chosenModel(prefs, AuthMode.CHATGPT))
    }

    @Test fun grokAndGeminiHaveNoLightModel() {
        assertEquals(null, ModelProviders.lightModel(mutablePreferencesOf(), AuthMode.GROK))
        assertEquals(null, ModelProviders.lightModel(mutablePreferencesOf(), AuthMode.GEMINI))
    }

    @Test fun anOpenAiKeyListsTheGptChatgptAndOFamiliesOnly() {
        for (id in listOf("gpt-6.1-terra", "chatgpt-6-latest", "o5", "o4-mini")) assertTrue(id, ModelProviders.openAiChatModel(id))
        for (id in listOf("text-embedding-3-large", "whisper-1", "dall-e-3", "gpt-6-transcribe", "gpt-6-realtime", "omni-moderation-latest", "gpt-image-2", "gpt-6-tts"))
            assertFalse(id, ModelProviders.openAiChatModel(id))
    }

    @Test fun validationHttpCapsEveryTimeoutAtFifteenSeconds() {
        val base = OkHttpClient.Builder()
            .connectTimeout(60, TimeUnit.SECONDS)
            .readTimeout(120, TimeUnit.SECONDS)
            .writeTimeout(30, TimeUnit.SECONDS)
            .callTimeout(180, TimeUnit.SECONDS)
            .build()
        val check = ModelProviders.validationHttp(base)
        assertEquals(15_000, check.connectTimeoutMillis)
        assertEquals(15_000, check.readTimeoutMillis)
        assertEquals(15_000, check.writeTimeoutMillis)
        assertEquals(15_000, check.callTimeoutMillis)
        // The shared app client keeps its own longer limits for normal chat turns.
        assertEquals(120_000, base.readTimeoutMillis)
    }

    @Test fun hostedProvidersRejectABlankKeyWithKeyEmpty() = runBlocking {
        val http = OkHttpClient()
        for (mode in AuthMode.entries.filter { it != AuthMode.COMPATIBLE }) {
            try {
                ModelProviders.listModels(mode, " \n\u200B ", http)
                fail("expected Key empty for $mode")
            } catch (e: ModelException) {
                assertEquals(CheckErrors.KEY_EMPTY, e.message)
                assertFalse(e.retryable)
            }
        }
    }

    @Test fun compatibleServerCheckUsesModelsGetAndCleansTheKey() = runBlocking {
        MockWebServer().use { server ->
            server.enqueue(MockResponse().setBody("""{"data":[{"id":"m-chat"},{"id":"m-embedding"}]}"""))
            val http = OkHttpClient.Builder().callTimeout(180, TimeUnit.SECONDS).build()
            val listed = ModelProviders.listModels(
                AuthMode.COMPATIBLE,
                "  sk-\nserver\u200B-key ",
                http,
                server.url("/v1/").toString(),
            )
            assertEquals(listOf("m-chat"), listed)
            val request = server.takeRequest()
            assertEquals("GET", request.method)
            assertEquals("/v1/models", request.requestUrl?.encodedPath)
            assertEquals("Bearer sk-server-key", request.getHeader("Authorization"))
            assertEquals(0, request.bodySize)
        }
    }

    @Test fun compatibleServerAllowsNoKeyAndReportsTheNetworkDetail() = runBlocking {
        MockWebServer().use { server ->
            server.enqueue(MockResponse().setResponseCode(404).setBody("""{"error":"no models here"}"""))
            try {
                ModelProviders.listModels(AuthMode.COMPATIBLE, "", OkHttpClient(), server.url("/v1/").toString())
                fail("expected a failure")
            } catch (e: ModelException) {
                assertEquals(404, e.status)
                assertEquals("HTTP 404: {\"error\":\"no models here\"}", e.message)
                assertNotEquals(CheckErrors.KEY_EMPTY, e.message)
            }
            val request = server.takeRequest()
            assertEquals(null, request.getHeader("Authorization"))
        }
    }
}
