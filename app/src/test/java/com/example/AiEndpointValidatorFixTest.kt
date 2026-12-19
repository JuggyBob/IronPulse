package com.example

import com.example.data.ai.AiEndpointValidator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * F6a additions for 40-011: query strings are rejected outright so a key can
 * never ride inside the endpoint, and identity is stable across case, default
 * ports and trailing slashes. Pure JVM: OkHttp URL parsing only.
 */
class AiEndpointValidatorFixTest {

    @Test
    fun queryStringsAreRejected() {
        val withKey = AiEndpointValidator.validateCustomBaseUrl(
            "https://api.example.com/v1?api_key=secret"
        )
        assertTrue(withKey.isFailure)
        assertTrue(
            withKey.exceptionOrNull()?.message?.contains("query") == true
        )
        assertTrue(
            AiEndpointValidator.validateCustomBaseUrl(
                "https://api.example.com/v1?model=x"
            ).isFailure
        )
    }

    @Test
    fun schemeAndHostCaseNormalize() {
        val validated = AiEndpointValidator.validateCustomBaseUrl(
            "HTTPS://API.EXAMPLE.COM/v1"
        )
        assertTrue(validated.isSuccess)
        assertEquals("https://api.example.com/v1", validated.getOrThrow().baseUrl)
        assertEquals(
            "https://api.example.com/v1/chat/completions",
            validated.getOrThrow().chatCompletionsUrl
        )
    }

    @Test
    fun endpointIdentityIgnoresCaseDefaultPortAndTrailingSlash() {
        val plain = AiEndpointValidator.endpointIdentity("https://api.example.com/v1")
        assertEquals(plain, AiEndpointValidator.endpointIdentity("HTTPS://API.EXAMPLE.COM/v1/"))
        assertEquals(plain, AiEndpointValidator.endpointIdentity("https://api.example.com:443/v1"))
        assertEquals(
            plain,
            AiEndpointValidator.endpointIdentity("https://api.example.com/v1/chat/completions")
        )
    }

    @Test
    fun nonDefaultPortIsKeptInIdentity() {
        val identity = AiEndpointValidator.endpointIdentity("https://api.example.com:8443/v1")
        assertEquals("https://api.example.com:8443/v1", identity)
    }

    @Test
    fun localHostClassificationCoversLoopbackPrivateAndWildcard() {
        assertTrue(AiEndpointValidator.isLocalHost("localhost"))
        assertTrue(AiEndpointValidator.isLocalHost("127.0.0.1"))
        assertTrue(AiEndpointValidator.isLocalHost("0.0.0.0"))
        assertTrue(AiEndpointValidator.isLocalHost("192.168.1.5"))
        assertTrue(AiEndpointValidator.isLocalHost("10.0.0.9"))
        assertTrue(AiEndpointValidator.isLocalHost("[::1]"))
        assertFalse(AiEndpointValidator.isLocalHost("8.8.8.8"))
        assertFalse(AiEndpointValidator.isLocalHost("api.example.com"))
        assertFalse(AiEndpointValidator.isLocalHost("256.1.1.1"))
    }

    @Test
    fun plainHttpRemoteEndpointIsStillRefused() {
        assertTrue(
            AiEndpointValidator.validateCustomBaseUrl("http://api.example.com/v1").isFailure
        )
        assertTrue(
            AiEndpointValidator.validateCustomBaseUrl("http://192.168.1.5:11434/v1").isSuccess
        )
    }
}
