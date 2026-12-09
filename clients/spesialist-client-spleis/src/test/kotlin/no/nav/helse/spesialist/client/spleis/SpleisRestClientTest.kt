package no.nav.helse.spesialist.client.spleis

import com.github.tomakehurst.wiremock.client.ResponseDefinitionBuilder
import com.github.tomakehurst.wiremock.client.WireMock.*
import com.github.tomakehurst.wiremock.core.WireMockConfiguration.wireMockConfig
import com.github.tomakehurst.wiremock.junit5.WireMockExtension
import no.nav.helse.spesialist.application.snapshot.*
import no.nav.helse.spesialist.application.testfixtures.InMemoryAccessTokenProvider
import no.nav.helse.spesialist.domain.Periode
import no.nav.helse.spesialist.domain.testfixtures.testdata.lagIdentitetsnummer
import org.intellij.lang.annotations.Language
import org.junit.jupiter.api.extension.RegisterExtension
import java.math.BigDecimal
import java.net.URI
import java.time.Instant
import java.time.LocalDate
import java.util.UUID
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

class SpleisRestClientTest {
    @Suppress("JUnitMalformedDeclaration")
    @RegisterExtension
    private val wireMock: WireMockExtension =
        WireMockExtension
            .newInstance()
            .options(wireMockConfig().dynamicPort())
            .build()

    @Test
    fun `returnerer person ved vellykket svar`() {
        setupStub(
            okJson(
                """
                {
                  "fodselsnummer": "11111111111",
                  "arbeidsgivere": [],
                  "dodsdato": null,
                  "vilkarsgrunnlag": []
                }
                """.trimIndent(),
            ),
        )

        val result = lagKlient().hentPerson("11111111111")

        assertNotNull(result)
        assertEquals("11111111111", result.fodselsnummer)
    }

    @Test
    fun `deserialiserer og mapper realistisk respons med alle undertyper av periode, hendelse og vilkarsgrunnlag`() {
        setupStub(okJson(REALISTISK_PERSON_RESPONS))

        val person = lagKlient().hentPerson("11111111111")

        assertNotNull(person)
        val snapshotPerson = person.tilSnapshotPerson()

        val perioder =
            snapshotPerson.arbeidsgivere
                .single()
                .behandlinger
                .single()
                .perioder
        assertEquals(2, perioder.size)
        val uberegnetPeriode = assertIs<SnapshotUberegnetPeriode>(perioder[0])
        val beregnetPeriode = assertIs<SnapshotBeregnetPeriode>(perioder[1])

        val hendelser = uberegnetPeriode.hendelser
        assertEquals(2, hendelser.size)
        assertIs<SnapshotInntektsmelding>(hendelser[0])
        assertIs<SnapshotSoknadNav>(hendelser[1])

        assertEquals("AG123", beregnetPeriode.utbetaling.arbeidsgiverFagsystemId)
        assertEquals(BigDecimal("500000.0"), beregnetPeriode.grunnbeløpsjustertGjennomsnitt)
        assertEquals(UUID.fromString("00000000-0000-0000-0000-000000000040"), beregnetPeriode.graderteAndreYtelserVersjon)
        assertEquals(UUID.fromString("00000000-0000-0000-0000-000000000041"), beregnetPeriode.grunnlagForLøpendeVilkårId)

        val vilkarsgrunnlag = snapshotPerson.vilkarsgrunnlag
        assertEquals(2, vilkarsgrunnlag.size)
        val spleisgrunnlag = assertIs<SnapshotSpleisVilkarsgrunnlag>(vilkarsgrunnlag[0])
        val infotrygdgrunnlag = assertIs<SnapshotInfotrygdVilkarsgrunnlag>(vilkarsgrunnlag[1])
        assertEquals(UUID.fromString("00000000-0000-0000-0000-000000000006"), spleisgrunnlag.medlemskapsvurderingId)
        assertEquals(UUID.fromString("00000000-0000-0000-0000-000000000007"), infotrygdgrunnlag.medlemskapsvurderingId)
    }

    @Test
    fun `mapper arbeidsgiverperiode fra uberegnet periode`() {
        setupStub(
            okJson(
                REALISTISK_PERSON_RESPONS.replaceFirst(
                    "\"periodetype\": \"Forstegangsbehandling\",",
                    "\"periodetype\": \"Forstegangsbehandling\", \"arbeidsgiverperiode\": [{\"fom\":\"2018-01-01\",\"tom\":\"2018-01-16\"}], \"ventetid\": null,",
                ),
            ),
        )

        val person = lagKlient().hentPerson(lagIdentitetsnummer().value)

        assertNotNull(person)
        val periode =
            assertIs<SnapshotUberegnetPeriode>(
                person
                    .tilSnapshotPerson()
                    .arbeidsgivere
                    .single()
                    .behandlinger
                    .single()
                    .perioder
                    .first(),
            )
        assertEquals(listOf(Periode(LocalDate.parse("2018-01-01"), LocalDate.parse("2018-01-16"))), periode.arbeidsgiverperiode)
        assertEquals(null, periode.ventetid)
    }

    @Test
    fun `mapper ventetid fra beregnet periode`() {
        setupStub(
            okJson(
                REALISTISK_PERSON_RESPONS.replaceFirst(
                    "\"periodetype\": \"Forlengelse\",",
                    "\"periodetype\": \"Forlengelse\", \"arbeidsgiverperiode\": null, \"ventetid\": [{\"fom\":\"2023-02-01\",\"tom\":\"2023-02-16\"}],",
                ),
            ),
        )

        val person = lagKlient().hentPerson(lagIdentitetsnummer().value)

        assertNotNull(person)
        val periode =
            assertIs<SnapshotBeregnetPeriode>(
                person
                    .tilSnapshotPerson()
                    .arbeidsgivere
                    .single()
                    .behandlinger
                    .single()
                    .perioder[1],
            )
        assertEquals(listOf(Periode(LocalDate.parse("2023-02-01"), LocalDate.parse("2023-02-16"))), periode.ventetid)
        assertEquals(null, periode.arbeidsgiverperiode)
    }

    @Test
    fun `gammel Spleis uten periodefeltene gir null`() {
        setupStub(okJson(REALISTISK_PERSON_RESPONS))

        val person = lagKlient().hentPerson(lagIdentitetsnummer().value)

        assertNotNull(person)
        val perioder =
            person
                .tilSnapshotPerson()
                .arbeidsgivere
                .single()
                .behandlinger
                .single()
                .perioder
        val uberegnetPeriode = assertIs<SnapshotUberegnetPeriode>(perioder[0])
        val beregnetPeriode = assertIs<SnapshotBeregnetPeriode>(perioder[1])
        assertEquals(null, uberegnetPeriode.arbeidsgiverperiode)
        assertEquals(null, uberegnetPeriode.ventetid)
        assertEquals(null, beregnetPeriode.arbeidsgiverperiode)
        assertEquals(null, beregnetPeriode.ventetid)
        assertEquals(null, uberegnetPeriode.behandlingLukket)
        assertEquals(null, beregnetPeriode.behandlingLukket)
    }

    @Test
    fun `mapper behandlingLukket fra periodene`() {
        setupStub(
            okJson(
                REALISTISK_PERSON_RESPONS
                    .replaceFirst(
                        "\"periodetype\": \"Forstegangsbehandling\",",
                        "\"periodetype\": \"Forstegangsbehandling\", \"behandlingLukket\": null,",
                    ).replaceFirst(
                        "\"periodetype\": \"Forlengelse\",",
                        "\"periodetype\": \"Forlengelse\", \"behandlingLukket\": \"2023-03-01T10:15:30.123456Z\",",
                    ),
            ),
        )

        val person = lagKlient().hentPerson(lagIdentitetsnummer().value)

        assertNotNull(person)
        val perioder =
            person
                .tilSnapshotPerson()
                .arbeidsgivere
                .single()
                .behandlinger
                .single()
                .perioder
        assertEquals(null, perioder[0].behandlingLukket)
        assertEquals(Instant.parse("2023-03-01T10:15:30.123456Z"), perioder[1].behandlingLukket)
    }

    @Test
    fun `mapper kanAnnulleres true fra beregnet periode`() {
        assertEquals(true, kanAnnulleresFraSpleis(true))
    }

    @Test
    fun `mapper kanAnnulleres false fra beregnet periode`() {
        assertEquals(false, kanAnnulleresFraSpleis(false))
    }

    @Test
    fun `feiler når beregnet periode mangler kanAnnulleres`() {
        setupStub(okJson(REALISTISK_PERSON_RESPONS.replaceFirst("\"kanAnnulleres\": true,", "")))

        val exception =
            runCatching {
                lagKlient().hentPerson(lagIdentitetsnummer().value)
            }.exceptionOrNull()

        assertNotNull(exception)
        assertTrue("kanAnnulleres" in exception.message.orEmpty(), exception.message)
    }

    @Test
    fun `mapper begrunnelsen Oppholdskrav på en avvist dag`() {
        setupStub(okJson(REALISTISK_PERSON_RESPONS.replaceFirst("\"begrunnelser\": []", "\"begrunnelser\": [\"Oppholdskrav\"]")))

        val person = lagKlient().hentPerson("11111111111")

        assertNotNull(person)
        val dag =
            person
                .tilSnapshotPerson()
                .arbeidsgivere
                .single()
                .behandlinger
                .single()
                .perioder
                .first()
                .tidslinje
                .single()
        assertEquals(listOf(SnapshotBegrunnelse.OPPHOLDSKRAV), dag.begrunnelser)
    }

    @Test
    fun `feiler ikke ved ukjente felter i responsen (fremtidssikring mot nye felter fra spleis)`() {
        setupStub(
            okJson(
                """
                {
                  "fodselsnummer": "11111111111",
                  "arbeidsgivere": [],
                  "dodsdato": null,
                  "vilkarsgrunnlag": [],
                  "etHeltNyttFeltViIkkeKjennerTilEnna": "noe verdi",
                  "enNyStruktur": { "med": ["nestede", "verdier"] }
                }
                """.trimIndent(),
            ),
        )

        val result = lagKlient().hentPerson("11111111111")

        assertNotNull(result)
        assertEquals("11111111111", result.fodselsnummer)
    }

    @Test
    fun `feiler ved 404`() {
        setupStub(notFound())

        val exception =
            runCatching {
                lagKlient().hentPerson("11111111111")
            }.exceptionOrNull()

        assertNotNull(exception)
        assertIs<IllegalStateException>(exception)
    }

    @Test
    fun `feiler ved HTTP 500`() {
        setupStub(serverError().withBody("Intern feil"))

        val exception =
            runCatching {
                lagKlient().hentPerson("11111111111")
            }.exceptionOrNull()

        assertNotNull(exception)
        assertIs<IllegalStateException>(exception)
    }

    private fun kanAnnulleresFraSpleis(kanAnnulleres: Boolean): Boolean {
        setupStub(okJson(REALISTISK_PERSON_RESPONS.replaceFirst("\"kanAnnulleres\": true", "\"kanAnnulleres\": $kanAnnulleres")))

        val person = lagKlient().hentPerson(lagIdentitetsnummer().value)

        assertNotNull(person)
        val periode =
            assertIs<SnapshotBeregnetPeriode>(
                person
                    .tilSnapshotPerson()
                    .arbeidsgivere
                    .single()
                    .behandlinger
                    .single()
                    .perioder[1],
            )
        return periode.kanAnnulleres
    }

    private fun setupStub(response: ResponseDefinitionBuilder) {
        wireMock.stubFor(post(urlEqualTo("/api/person")).willReturn(response))
    }

    private fun lagKlient() =
        SpleisRestClient(
            accessTokenProvider = InMemoryAccessTokenProvider("test-token"),
            spleisUrl = URI.create(wireMock.runtimeInfo.httpBaseUrl),
            spleisClientId = "local-app",
        )

    private companion object {
        // Dekker undertypene av Tidslinjeperiode (UberegnetPeriode/BeregnetPeriode),
        // Hendelse (Inntektsmelding/SendtSoknadNav) og Vilkarsgrunnlag
        // (SpleisVilkarsgrunnlag/InfotrygdVilkarsgrunnlag) — se JsonSubTypes-diskriminatorene i
        // Tidslinjeperiode.kt, Hendelse.kt og Vilkarsgrunnlag.kt.
        @Language("JSON")
        private val REALISTISK_PERSON_RESPONS =
            """
            {
              "fodselsnummer": "11111111111",
              "dodsdato": null,
              "arbeidsgivere": [
                {
                  "organisasjonsnummer": "987654321",
                  "ghostPerioder": [],
                  "generasjoner": [
                    {
                      "id": "00000000-0000-0000-0000-000000000010",
                      "kildeTilGenerasjon": "00000000-0000-0000-0000-000000000010",
                      "perioder": [
                        {
                          "type": "UberegnetPeriode",
                          "behandlingId": "00000000-0000-0000-0000-000000000001",
                          "kilde": "00000000-0000-0000-0000-000000000001",
                          "fom": "2023-01-01",
                          "tom": "2023-01-31",
                          "tidslinje": [
                            {
                              "dato": "2023-01-01",
                              "sykdomsdagtype": "Sykedag",
                              "utbetalingsdagtype": "NavDag",
                              "kilde": { "id": "00000000-0000-0000-0000-000000000020", "type": "Sykmelding" },
                              "grad": 100.0,
                              "utbetalingsinfo": null,
                              "begrunnelser": []
                            }
                          ],
                          "periodetype": "Forstegangsbehandling",
                          "erForkastet": false,
                          "opprettet": "2023-01-01T00:00:00",
                          "vedtaksperiodeId": "00000000-0000-0000-0000-000000000002",
                          "periodetilstand": "TilGodkjenning",
                          "skjaeringstidspunkt": "2023-01-01",
                          "hendelser": [
                            {
                              "type": "Inntektsmelding",
                              "id": "im-1",
                              "eksternDokumentId": "im-1-ekstern",
                              "mottattDato": "2023-01-01T00:00:00",
                              "beregnetInntekt": 500000.0
                            },
                            {
                              "type": "SendtSoknadNav",
                              "id": "sn-1",
                              "eksternDokumentId": "sn-1-ekstern",
                              "fom": "2023-01-01",
                              "tom": "2023-01-31",
                              "rapportertDato": "2023-01-31T00:00:00",
                              "sendtNav": "2023-01-31T00:00:00"
                            }
                          ],
                          "pensjonsgivendeInntekter": [],
                          "inntektstype": "EnArbeidsgiver"
                        },
                        {
                          "type": "BeregnetPeriode",
                          "behandlingId": "00000000-0000-0000-0000-000000000001",
                          "kilde": "00000000-0000-0000-0000-000000000001",
                          "fom": "2023-02-01",
                          "tom": "2023-02-28",
                          "tidslinje": [
                            {
                              "dato": "2023-02-01",
                              "sykdomsdagtype": "Sykedag",
                              "utbetalingsdagtype": "NavDag",
                              "kilde": { "id": "00000000-0000-0000-0000-000000000020", "type": "Sykmelding" },
                              "grad": 100.0,
                              "utbetalingsinfo": null,
                              "begrunnelser": []
                            }
                          ],
                          "periodetype": "Forlengelse",
                          "erForkastet": false,
                          "opprettet": "2023-02-01T00:00:00",
                          "vedtaksperiodeId": "00000000-0000-0000-0000-000000000002",
                          "periodetilstand": "Utbetalt",
                          "skjaeringstidspunkt": "2023-01-01",
                          "hendelser": [],
                          "pensjonsgivendeInntekter": [],
                          "grunnbeløpsjustertGjennomsnitt": 500000.0,
                          "beregningId": "00000000-0000-0000-0000-000000000030",
                          "gjenstaendeSykedager": 200,
                          "forbrukteSykedager": 48,
                          "maksdato": "2025-01-01",
                          "utbetaling": {
                            "id": "00000000-0000-0000-0000-000000000030",
                            "typeEnum": "UTBETALING",
                            "statusEnum": "Utbetalt",
                            "arbeidsgiverNettoBelop": 10000,
                            "personNettoBelop": 0,
                            "arbeidsgiverFagsystemId": "AG123",
                            "personFagsystemId": "P123",
                            "arbeidsgiveroppdrag": null,
                            "personoppdrag": null,
                            "vurdering": null
                          },
                          "periodevilkar": {
                            "sykepengedager": {
                              "skjaeringstidspunkt": "2023-01-01",
                              "maksdato": "2025-01-01",
                              "forbrukteSykedager": 48,
                              "gjenstaendeSykedager": 200,
                              "oppfylt": true
                            },
                            "alder": { "alderSisteSykedag": 40, "oppfylt": true }
                          },
                          "vilkarsgrunnlagId": "00000000-0000-0000-0000-000000000003",
                          "annulleringskandidater": [],
                          "kanAnnulleres": true,
                          "graderteAndreYtelserVersjon": "00000000-0000-0000-0000-000000000040",
                          "grunnlagForLøpendeVilkårId": "00000000-0000-0000-0000-000000000041",
                          "inntektstype": "EnArbeidsgiver"
                        }
                      ]
                    }
                  ]
                }
              ],
              "vilkarsgrunnlag": [
                {
                  "type": "SpleisVilkarsgrunnlag",
                  "id": "00000000-0000-0000-0000-000000000003",
                  "skjaeringstidspunkt": "2023-01-01",
                  "omregnetArsinntekt": 500000.0,
                  "sykepengegrunnlag": 500000.0,
                  "inntekter": [],
                  "arbeidsgiverrefusjoner": [],
                  "beregningsgrunnlag": 500000.0,
                  "grunnbelop": 118620,
                  "sykepengegrunnlagsgrense": {
                    "grunnbelop": 118620,
                    "grense": 711720,
                    "virkningstidspunkt": "2023-05-01"
                  },
                  "antallOpptjeningsdagerErMinst": 28,
                  "opptjeningFra": "2022-12-01",
                  "oppfyllerKravOmMinstelonn": true,
                  "oppfyllerKravOmOpptjening": true,
                  "oppfyllerKravOmMedlemskap": true,
                  "forsikringsvurderingId": null,
                  "opptjeningsvurderingId": "00000000-0000-0000-0000-000000000005",
                  "medlemskapsvurderingId": "00000000-0000-0000-0000-000000000006"
                },
                {
                  "type": "InfotrygdVilkarsgrunnlag",
                  "id": "00000000-0000-0000-0000-000000000004",
                  "skjaeringstidspunkt": "2022-01-01",
                  "omregnetArsinntekt": 400000.0,
                  "sykepengegrunnlag": 400000.0,
                  "inntekter": [],
                  "arbeidsgiverrefusjoner": [],
                  "opptjeningsvurderingId": "00000000-0000-0000-0000-000000000005",
                  "medlemskapsvurderingId": "00000000-0000-0000-0000-000000000007"
                }
              ]
            }
            """.trimIndent()
    }
}
