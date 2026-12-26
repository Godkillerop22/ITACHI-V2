package com.phoneuse.model

import java.net.SocketTimeoutException
import java.net.UnknownHostException
import java.security.cert.CertPathValidatorException
import javax.net.ssl.SSLHandshakeException
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CheckErrorsTest {
    @Test fun cleanKeyStripsWhitespaceAndZeroWidthCharacters() {
        assertEquals("sk-abc123", CheckErrors.cleanKey("  sk-abc\u200B12\n3\t\uFEFF "))
        assertEquals("", CheckErrors.cleanKey(" \n\t\u200B "))
    }

    @Test fun describeNamesTheExceptionAndItsCauses() {
        val ssl = SSLHandshakeException("Trust anchor not found").apply {
            initCause(CertPathValidatorException("bad chain"))
        }
        val text = CheckErrors.describe(ssl)
        assertTrue(text, text.startsWith("SSLHandshakeException: Trust anchor not found"))
        assertTrue(text, text.contains(" <- CertPathValidatorException: bad chain"))
        assertEquals("UnknownHostException: api.example", CheckErrors.describe(UnknownHostException("api.example")))
        assertEquals("SocketTimeoutException", CheckErrors.describe(SocketTimeoutException()))
    }

    @Test fun describeFallsBackToClassNameWhenMessageIsBlank() {
        assertEquals("SSLHandshakeException", CheckErrors.describe(SSLHandshakeException("   ")))
    }

    @Test fun httpShowsTheStatusAndProviderDetail() {
        assertEquals("HTTP 401: {\"error\":\"bad key\"}", CheckErrors.http(401, " {\"error\":\"bad key\"}\n"))
        assertEquals("HTTP 500", CheckErrors.http(500, "   "))
        assertEquals("HTTP 404", CheckErrors.http(404, null))
    }

    @Test fun maskHidesTheKeyOnlyWhenLongEnoughToBeReal() {
        assertEquals("Key *** is disabled", CheckErrors.mask("Key sk-secret is disabled", "sk-secret"))
        assertEquals("Key ab is disabled", CheckErrors.mask("Key ab is disabled", "ab"))
    }
}
