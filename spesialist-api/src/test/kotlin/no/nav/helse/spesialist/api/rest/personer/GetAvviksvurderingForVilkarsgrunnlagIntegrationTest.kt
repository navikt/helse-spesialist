package no.nav.helse.spesialist.api.rest.personer

import com.github.navikt.tbd_libs.populasjonstilgang.api.TilgangSomMangler
import com.github.navikt.tbd_libs.populasjonstilgang.api.TilgangskontrollResultat
import no.nav.helse.modell.vilkårsprøving.*
import no.nav.helse.spesialist.api.IntegrationTestFixture
import no.nav.helse.spesialist.application.PersonPseudoId
import no.nav.helse.spesialist.application.testing.assertJsonEquals
import no.nav.helse.spesialist.domain.Identitetsnummer
import no.nav.helse.spesialist.domain.testfixtures.testdata.lagPerson
import no.nav.helse.spesialist.domain.testfixtures.testdata.lagSaksbehandler
import no.nav.helse.spesialist.domain.tilgangskontroll.Tilgang
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.EnumSource
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.YearMonth
import java.util.*
import kotlin.test.Test
import kotlin.test.assertEquals

class GetAvviksvurderingForVilkarsgrunnlagIntegrationTest {
    private val integrationTestFixture = IntegrationTestFixture()
    private val sessionContext = integrationTestFixture.sessionContext
    private val personPseudoIdProvider = integrationTestFixture.personPseudoIdProvider

    @Test
    fun `gir avviksvurderingen for vilkårsgrunnlaget`() {
        // Given:
        val saksbehandler = lagSaksbehandler()
        val person = lagPerson().also(sessionContext.personRepository::lagre)
        val personPseudoId = personPseudoIdProvider.nyPersonPseudoId(person.id)
        val vilkårsgrunnlagId = UUID.randomUUID()
        lagAvviksvurdering(identitetsnummer = person.id, vilkårsgrunnlagId = vilkårsgrunnlagId)
            .also(sessionContext.avviksvurderingRepository::lagre)

        // When:
        val response =
            integrationTestFixture.get(
                url = "/api/personer/${personPseudoId.value}/vilkarsgrunnlag/$vilkårsgrunnlagId/avviksvurdering",
                saksbehandler = saksbehandler,
            )

        // Then:
        assertEquals(200, response.status)
        assertJsonEquals(
            """
            {
              "avviksvurdering": {
                "avviksprosent": "26.67",
                "beregningsgrunnlag": "80000.0",
                "sammenligningsgrunnlag": "90000.0",
                "sammenligningsgrunnlagPerArbeidsgiver": [
                  {
                    "arbeidsgiver": "987654321",
                    "belop": 90000.0,
                    "inntektFraAOrdningen": [
                      { "maned": "2025-01", "sum": 45000.0 },
                      { "maned": "2025-02", "sum": 45000.0 }
                    ]
                  }
                ]
              }
            }
            """.trimIndent(),
            response.bodyAsText,
        )
    }

    @Test
    fun `gir null når vilkårsgrunnlaget ikke har en avviksvurdering`() {
        // Given:
        val person = lagPerson().also(sessionContext.personRepository::lagre)
        val personPseudoId = personPseudoIdProvider.nyPersonPseudoId(person.id)

        // When:
        val response =
            integrationTestFixture.get("/api/personer/${personPseudoId.value}/vilkarsgrunnlag/${UUID.randomUUID()}/avviksvurdering")

        // Then:
        assertEquals(200, response.status)
        assertJsonEquals("""{ "avviksvurdering": null }""", response.bodyAsText)
    }

    @Test
    fun `gir null når avviksvurderingen tilhører en annen person`() {
        // Given:
        val person = lagPerson().also(sessionContext.personRepository::lagre)
        val annenPerson = lagPerson().also(sessionContext.personRepository::lagre)
        val personPseudoId = personPseudoIdProvider.nyPersonPseudoId(person.id)
        val vilkårsgrunnlagId = UUID.randomUUID()
        lagAvviksvurdering(identitetsnummer = annenPerson.id, vilkårsgrunnlagId = vilkårsgrunnlagId)
            .also(sessionContext.avviksvurderingRepository::lagre)

        // When:
        val response =
            integrationTestFixture.get("/api/personer/${personPseudoId.value}/vilkarsgrunnlag/$vilkårsgrunnlagId/avviksvurdering")

        // Then:
        assertEquals(200, response.status)
        assertJsonEquals("""{ "avviksvurdering": null }""", response.bodyAsText)
    }

    @Test
    fun `gir 400 om vilkarsgrunnlagId ikke er en UUID`() {
        // Given:
        val person = lagPerson().also(sessionContext.personRepository::lagre)
        val personPseudoId = personPseudoIdProvider.nyPersonPseudoId(person.id)

        // When:
        val response =
            integrationTestFixture.get("/api/personer/${personPseudoId.value}/vilkarsgrunnlag/ikke-en-uuid/avviksvurdering")

        // Then:
        assertEquals(400, response.status)
        assertJsonEquals(
            """{ "type": "about:blank", "status": 400, "title": "Bad Request" }""",
            response.bodyAsText,
        )
    }

    @Test
    fun `gir 404 om personPseudoId ikke finnes`() {
        // When:
        val response =
            integrationTestFixture.get("/api/personer/${PersonPseudoId.ny().value}/vilkarsgrunnlag/${UUID.randomUUID()}/avviksvurdering")

        // Then:
        assertEquals(404, response.status)
    }

    @ParameterizedTest
    @EnumSource(TilgangSomMangler::class)
    fun `gir 403 når saksbehandler mangler tilgang til personen`(tilgangSomMangler: TilgangSomMangler) {
        // Given:
        val saksbehandler = lagSaksbehandler()
        integrationTestFixture.populasjonstilgangskontrollProvider.resultat =
            TilgangskontrollResultat.ManglerTilgang(tilgangSomMangler)
        val person = lagPerson().also(sessionContext.personRepository::lagre)
        val personPseudoId = personPseudoIdProvider.nyPersonPseudoId(person.id)
        val vilkårsgrunnlagId = UUID.randomUUID()
        lagAvviksvurdering(identitetsnummer = person.id, vilkårsgrunnlagId = vilkårsgrunnlagId)
            .also(sessionContext.avviksvurderingRepository::lagre)

        // When:
        val response =
            integrationTestFixture.get(
                url = "/api/personer/${personPseudoId.value}/vilkarsgrunnlag/$vilkårsgrunnlagId/avviksvurdering",
                saksbehandler = saksbehandler,
            )

        // Then:
        assertEquals(403, response.status)
    }

    @Test
    fun `krever lesetilgang`() {
        // Given:
        val person = lagPerson().also(sessionContext.personRepository::lagre)
        val personPseudoId = personPseudoIdProvider.nyPersonPseudoId(person.id)

        // When:
        val response =
            integrationTestFixture.get(
                url = "/api/personer/${personPseudoId.value}/vilkarsgrunnlag/${UUID.randomUUID()}/avviksvurdering",
                tilganger = emptySet<Tilgang>(),
            )

        // Then:
        assertEquals(403, response.status)
    }

    private fun lagAvviksvurdering(
        identitetsnummer: Identitetsnummer,
        vilkårsgrunnlagId: UUID,
    ) = Avviksvurdering(
        unikId = UUID.randomUUID(),
        vilkårsgrunnlagId = vilkårsgrunnlagId,
        fødselsnummer = identitetsnummer.value,
        skjæringstidspunkt = LocalDate.of(2025, 3, 1),
        opprettet = LocalDateTime.now(),
        avviksprosent = 26.67,
        sammenligningsgrunnlag =
            Sammenligningsgrunnlag(
                totalbeløp = 90000.0,
                innrapporterteInntekter =
                    listOf(
                        InnrapportertInntekt(
                            arbeidsgiverreferanse = "987654321",
                            inntekter =
                                listOf(
                                    Inntekt(årMåned = YearMonth.of(2025, 1), beløp = 45000.0),
                                    Inntekt(årMåned = YearMonth.of(2025, 2), beløp = 45000.0),
                                ),
                        ),
                    ),
            ),
        beregningsgrunnlag =
            Beregningsgrunnlag(
                totalbeløp = 80000.0,
                omregnedeÅrsinntekter = listOf(OmregnetÅrsinntekt(arbeidsgiverreferanse = "987654321", beløp = 80000.0)),
            ),
    )
}
