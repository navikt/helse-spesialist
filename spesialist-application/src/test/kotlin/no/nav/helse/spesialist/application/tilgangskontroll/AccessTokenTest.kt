package no.nav.helse.spesialist.application.tilgangskontroll

import org.junit.jupiter.api.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse

class AccessTokenTest {
    @Test
    fun `tokenet skrives ikke ut`() {
        val token = AccessToken("eyJhbGciOiJSUzI1NiJ9.hemmelig")

        assertFalse("hemmelig" in token.toString())
        assertFalse("hemmelig" in "$token")
    }

    @Test
    fun `verdien er tilgjengelig for kallet videre`() {
        assertEquals("eyJ.hemmelig", AccessToken("eyJ.hemmelig").value)
    }
}
