package no.nav.helse.spesialist.client.spavslagsdager

import com.github.navikt.tbd_libs.access_token.AccessTokenProvider
import com.github.tomakehurst.wiremock.client.WireMock.aResponse
import com.github.tomakehurst.wiremock.client.WireMock.equalTo
import com.github.tomakehurst.wiremock.client.WireMock.get
import com.github.tomakehurst.wiremock.client.WireMock.okJson
import com.github.tomakehurst.wiremock.client.WireMock.urlEqualTo
import com.github.tomakehurst.wiremock.core.WireMockConfiguration.wireMockConfig
import com.github.tomakehurst.wiremock.junit5.WireMockExtension
import no.nav.helse.modell.vedtaksperiode.Yrkesaktivitetstype
import no.nav.helse.spesialist.application.PersonPseudoId
import no.nav.helse.spesialist.application.tilgangskontroll.AccessToken
import no.nav.helse.spesialist.domain.GrunnlagForLøpendeVilkår
import no.nav.helse.spesialist.domain.Periode
import org.junit.jupiter.api.extension.RegisterExtension
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.ValueSource
import java.time.LocalDate
import java.util.UUID
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFails
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class SpAvslagsdagerClientTest {
    private val januar = Periode(LocalDate.of(2026, 1, 1), LocalDate.of(2026, 1, 31))

    @RegisterExtension
    val wireMock: WireMockExtension = WireMockExtension.newInstance().options(wireMockConfig().dynamicPort()).build()

    private val personId = PersonPseudoId.fraUUID(UUID.randomUUID())
    private val grunnlagId = GrunnlagForLøpendeVilkår.Id(UUID.randomUUID())
    private val scope = "api://dev-gcp.tbd.sp-avslagsdager/.default"
    private val tokenProvider =
        object : AccessTokenProvider {
            override fun machineToken(scope: String): String = error("Oppslaget skal bruke saksbehandlerens token")

            override fun oboToken(
                accessToken: String,
                scope: String,
            ): String {
                assertEquals("saksbehandler-token", accessToken)
                assertEquals(this@SpAvslagsdagerClientTest.scope, scope)
                return "obo-token"
            }
        }

    @Test
    fun `henter personens grunnlag med saksbehandlerens OBO-token`() {
        wireMock.stubFor(
            get(urlEqualTo("/api/personer/${personId.value}/avslagsdager/${grunnlagId.value}"))
                .withHeader("Authorization", equalTo("Bearer obo-token"))
                .willReturn(
                    okJson(
                        """{
                            "grunnlagForLøpendeVilkårId": "${grunnlagId.value}",
                            "periode": {"fom": "2026-01-01", "tom": "2026-01-31"},
                            "dagerMedOppgittUtlandsopphold": [],
                            "dagerTilVurdering": [{"dato": "2026-01-22", "kilder": [], "yrkesaktiviteterTilVurdering": [{"yrkesaktivitetstype": "ARBEIDSTAKER", "organisasjonsnummer": "a1"}]}],
                            "vurderteDager": []
                        }""",
                    ),
                ),
        )
        val klient =
            SpAvslagsdagerClient(
                ClientSpAvslagsdagerModule.Configuration(wireMock.baseUrl(), scope),
                tokenProvider,
            )

        val grunnlag = klient.hent(personId, grunnlagId, AccessToken("saksbehandler-token"))

        assertEquals(grunnlagId, grunnlag.id)
        assertTrue(grunnlag.harDagerTilVurderingFor(GrunnlagForLøpendeVilkår.Yrkesaktivitetsperiode(Yrkesaktivitetstype.ARBEIDSTAKER, "a1", januar)))
        assertFalse(grunnlag.harDagerTilVurderingFor(GrunnlagForLøpendeVilkår.Yrkesaktivitetsperiode(Yrkesaktivitetstype.ARBEIDSTAKER, "a2", januar)))
    }

    @Test
    fun `grunnlag uten dager til vurdering kan brukes`() {
        stub("""{"grunnlagForLøpendeVilkårId": "${grunnlagId.value}", "dagerTilVurdering": []}""")

        assertFalse(klient().hent(personId, grunnlagId, AccessToken("saksbehandler-token")).harDagerTilVurderingTilOgMed(januar.tom))
    }

    @ParameterizedTest
    @ValueSource(ints = [401, 403, 404, 500, 503])
    fun `feilstatus gir aldri et tomt grunnlag`(status: Int) {
        wireMock.stubFor(
            get(urlEqualTo("/api/personer/${personId.value}/avslagsdager/${grunnlagId.value}"))
                .willReturn(aResponse().withStatus(status)),
        )

        assertFailsWith<IllegalStateException> { klient().hent(personId, grunnlagId, AccessToken("saksbehandler-token")) }
    }

    @ParameterizedTest
    @ValueSource(
        strings = [
            "{}",
            """{"dagerTilVurdering":null}""",
            """{"dagerTilVurdering":[{}]}""",
            """{"dagerTilVurdering":[{"dato":"ugyldig", "yrkesaktiviteterTilVurdering": []}]}""",
            """{"dagerTilVurdering":[{"dato":"2026-01-22"}]}""",
            """{"dagerTilVurdering":[{"dato":"2026-01-22", "yrkesaktiviteterTilVurdering": [{"organisasjonsnummer": "a1"}]}]}""",
            """{"dagerTilVurdering":[{"dato":"2026-01-22", "yrkesaktiviteterTilVurdering": [{"yrkesaktivitetstype": "UKJENT", "organisasjonsnummer": "a1"}]}]}""",
        ],
    )
    fun `ufullstendig grunnlag kan ikke brukes`(json: String) {
        val innhold = json.removePrefix("{").removeSuffix("}")
        stub("""{"grunnlagForLøpendeVilkårId": "${grunnlagId.value}"${if (innhold.isEmpty()) "" else ", $innhold"}}""")

        assertFails { klient().hent(personId, grunnlagId, AccessToken("saksbehandler-token")) }
    }

    @Test
    fun `svar med en annen grunnlags-ID kan ikke brukes`() {
        stub("""{"grunnlagForLøpendeVilkårId": "${UUID.randomUUID()}", "dagerTilVurdering": []}""")

        assertFailsWith<IllegalStateException> { klient().hent(personId, grunnlagId, AccessToken("saksbehandler-token")) }
    }

    @ParameterizedTest
    @ValueSource(
        strings = [
            """{"dagerTilVurdering": []}""",
            """{"grunnlagForLøpendeVilkårId": null, "dagerTilVurdering": []}""",
            """{"grunnlagForLøpendeVilkårId": "ugyldig", "dagerTilVurdering": []}""",
            "ikke-json",
        ],
    )
    fun `ugyldig grunnlagsidentitet kan ikke brukes`(json: String) {
        stub(json)

        assertFails { klient().hent(personId, grunnlagId, AccessToken("saksbehandler-token")) }
    }

    private fun klient() = SpAvslagsdagerClient(ClientSpAvslagsdagerModule.Configuration(wireMock.baseUrl(), scope), tokenProvider)

    private fun stub(json: String) {
        wireMock.stubFor(
            get(urlEqualTo("/api/personer/${personId.value}/avslagsdager/${grunnlagId.value}")).willReturn(okJson(json)),
        )
    }
}
