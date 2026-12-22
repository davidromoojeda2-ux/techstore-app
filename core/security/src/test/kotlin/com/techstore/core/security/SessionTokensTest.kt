package com.techstore.core.security

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test
import java.util.Base64

class SessionTokensTest {
    private fun subjectOf(accessToken: String) = SessionTokens(accessToken, "renovacion", 0, "https://ejemplo").subject

    private fun token(claims: String) =
        "e30.${Base64.getUrlEncoder().withoutPadding().encodeToString(claims.toByteArray())}.firma"

    @Test
    fun `dice de quién es la sesión`() = assertEquals("ana-201", subjectOf(token("""{"sub":"ana-201","exp":1}""")))

    @Test
    fun `si no se entiende el token, no es de nadie`() {
        listOf("acceso", "a.b.c", "a.%%.c", token("[]"), token("""{"exp":1}"""), token("""{"sub":null}""")).forEach {
            assertNull(subjectOf(it), it)
        }
    }
}
