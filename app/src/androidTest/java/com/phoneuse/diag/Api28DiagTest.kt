package com.phoneuse.diag

import android.util.Log
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.phoneuse.app.AuthMode
import com.phoneuse.app.ModelProviders
import com.phoneuse.security.KeystoreSecretBox
import kotlinx.coroutines.runBlocking
import okhttp3.OkHttpClient
import okhttp3.Request
import org.junit.Test
import org.junit.runner.RunWith
import java.util.concurrent.TimeUnit

@RunWith(AndroidJUnit4::class)
class Api28DiagTest {
    private val http = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(120, TimeUnit.SECONDS)
        .writeTimeout(30, TimeUnit.SECONDS)
        .callTimeout(180, TimeUnit.SECONDS)
        .build()

    private fun log(msg: String) {
        Log.e("DIAG", msg)
    }

    @Test fun diagnose() = runBlocking {
        log("SDK=${android.os.Build.VERSION.SDK_INT} device=${android.os.Build.MODEL} date=${java.util.Date()}")
        try {
            val box = KeystoreSecretBox()
            val sealed = box.seal("test-key-123")
            log("KEYSTORE open=${box.open(sealed)}")
        } catch (t: Throwable) {
            log("KEYSTORE FAIL ${t.javaClass.name}: ${t.message}\n${t.stackTraceToString().take(2000)}")
        }

        for ((label, url) in listOf("openai" to "https://api.openai.com/v1/models", "google" to "https://www.google.com/")) {
            log("RAW $label START")
            try {
                http.newCall(Request.Builder().url(url).header("Authorization", "Bearer sk-invalid-test").build()).execute().use { r ->
                    log("RAW $label HTTP ${r.code} body=${r.body?.string()?.take(200)}")
                }
            } catch (t: Throwable) {
                val root = generateSequence(t) { it.cause }.last()
                log("RAW $label FAIL ${t.javaClass.name}: ${t.message} ROOT=${root.javaClass.name}:${root.message}\n${t.stackTraceToString().take(3000)}")
            }
        }

        val fake = "sk-invalid-test-key-000000000000"
        val cases = listOf(
            Triple("CLAUDE", AuthMode.CLAUDE, ""),
            Triple("GROK", AuthMode.GROK, ""),
            Triple("GEMINI", AuthMode.GEMINI, ""),
            Triple("API_KEY", AuthMode.API_KEY, ""),
            Triple("COMPAT_OPENROUTER", AuthMode.COMPATIBLE, "https://openrouter.ai/api/v1/"),
            Triple("COMPAT_GROQ", AuthMode.COMPATIBLE, "https://api.groq.com/openai/v1/"),
            Triple("COMPAT_DEEPSEEK", AuthMode.COMPATIBLE, "https://api.deepseek.com/v1/"),
        )
        for ((label, mode, base) in cases) {
            val t0 = System.nanoTime()
            try {
                val listed = ModelProviders.listModels(mode, fake, http, base)
                log("MODELS $label OK (${listed.size}) in ${(System.nanoTime() - t0) / 1_000_000}ms")
            } catch (t: Throwable) {
                val root = generateSequence(t) { it.cause }.last()
                log("MODELS $label FAIL ${t.javaClass.name}: ${t.message} ROOT=${root.javaClass.name}:${root.message}\n${t.stackTraceToString().take(3000)}")
            }
        }
        log("DIAG DONE")
    }
}
