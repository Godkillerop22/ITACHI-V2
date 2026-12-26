package com.phoneuse.model

/**
 * Text handling shared by provider key checks and model-list loads.
 *
 * Keys pasted from a web page or clipboard can carry spaces, line breaks or zero-width characters. Those are never
 * part of an API key, and a key saved with them is sent with an invalid Authorization header, so every provider
 * rejects it. The same cleaned text must be used for the request, for storage, and for the read-back check.
 */
object CheckErrors {
    const val KEY_EMPTY = "Key empty"
    private const val MAX_DETAIL = 320
    private const val MAX_PART = 160
    private const val MAX_DEPTH = 4
    private val ZERO_WIDTH = setOf('\u200B', '\u200C', '\u200D', '\uFEFF')
    private val WHITESPACE = Regex("\\s+")

    /** [raw] without any whitespace or zero-width characters. */
    fun cleanKey(raw: String): String = raw.filterNot { it.isWhitespace() || it in ZERO_WIDTH }

    /**
     * What went wrong, readable in one line: the exception class and message, then its causes, e.g.
     * `SSLHandshakeException: ... <- CertPathValidatorException: ...` or `SocketTimeoutException: timeout`.
     */
    fun describe(t: Throwable): String {
        val parts = ArrayList<String>()
        var current: Throwable? = t
        while (current != null && parts.size < MAX_DEPTH) {
            val name = current.javaClass.simpleName.ifEmpty { current.javaClass.name }
            val message = current.message?.trim()?.replace(WHITESPACE, " ")?.take(MAX_PART)
            parts += if (message.isNullOrEmpty()) name else "$name: $message"
            val next = current.cause
            if (next === current) break
            current = next
        }
        return parts.joinToString(" <- ").take(MAX_DETAIL)
    }

    /** [text] with [key] replaced by "***" when it is long enough to be a real key (servers sometimes echo it). */
    fun mask(text: String, key: String): String = if (key.length >= 4) text.replace(key, "***") else text

    /** "HTTP 401: {...}" or "HTTP 500" when the server sent no body. */
    fun http(status: Int, detail: String?): String {
        val text = detail?.trim()?.replace(WHITESPACE, " ")?.take(MAX_DETAIL)
        return if (text.isNullOrEmpty()) "HTTP $status" else "HTTP $status: $text"
    }
}
