package io.github.esnihil.qloq.web

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class WebJwtTest {
    private val now = 1_750_000_000_000L

    private fun sign(secret: String = "secret", expiresAt: Long = now + 60_000) = WebJwt.sign(
        secret = secret,
        issuer = "qloq-web",
        audience = "qloq-web-client",
        subject = "web-access",
        issuedAtMillis = now,
        expiresAtMillis = expiresAt,
    )

    private fun verify(
        token: String,
        secret: String = "secret",
        issuer: String = "qloq-web",
        audience: String = "qloq-web-client",
        nowMillis: Long = now,
    ) = WebJwt.verify(
        token = token,
        secret = secret,
        issuer = issuer,
        audience = audience,
        subject = "web-access",
        nowMillis = nowMillis,
    )

    @Test
    fun `verifies a token it signed`() {
        assertTrue(verify(sign()))
    }

    @Test
    fun `accepts tokens issued by java-jwt before the migration`() {
        // Same header/claims layout java-jwt produced, signed with HMAC256("secret")
        val token = "eyJ0eXAiOiJKV1QiLCJhbGciOiJIUzI1NiJ9." +
            "eyJzdWIiOiJ3ZWItYWNjZXNzIiwiYXVkIjoicWxvcS13ZWItY2xpZW50IiwiaXNzIjoicWxvcS13ZWIiLCJleHAiOjE4MDAwMDAwMDAsImlhdCI6MTcwMDAwMDAwMH0." +
            "Lg3KBHtdQ4_AF2rBDQxwC0YoNNdkYy7XCs8leZhnr_w"
        assertTrue(verify(token, issuer = "qloq-web", audience = "qloq-web-client"))
        assertFalse(verify(token, secret = "other", issuer = "qloq-web", audience = "qloq-web-client"))
    }

    @Test
    fun `rejects wrong secret, audience and expired tokens`() {
        assertFalse(verify(sign(), secret = "other"))
        assertFalse(verify(sign(), audience = "someone-else"))
        assertFalse(verify(sign(expiresAt = now - 1_000)))
        assertFalse(verify(sign(), nowMillis = now - 10_000))
    }

    @Test
    fun `rejects tampered or malformed tokens`() {
        val (header, payload, signature) = sign().split('.')
        val forged = WebJwt.sign(
            secret = "attacker",
            issuer = "qloq-web",
            audience = "qloq-web-client",
            subject = "web-access",
            issuedAtMillis = now,
            expiresAtMillis = now + 3_600_000_000,
        ).split('.')[1]
        assertFalse(verify("$header.$forged.$signature"))
        assertFalse(verify("$header.$payload"))
        assertFalse(verify("$header.$payload.!!!"))
        assertFalse(verify(""))
    }
}
