package no.nav.helse.kafka

import com.github.navikt.tbd_libs.rapids_and_rivers.test_support.TestRapid
import no.nav.helse.MeldingPubliserer
import no.nav.helse.mediator.Løsningsmottaker
import no.nav.helse.modell.vedtaksperiode.Yrkesaktivitetstype
import no.nav.helse.spesialist.domain.GrunnlagForLøpendeVilkår
import no.nav.helse.spesialist.domain.Periode
import no.nav.helse.spesialist.domain.testfixtures.testdata.lagIdentitetsnummer
import no.nav.helse.spesialist.kafka.medRivers
import org.intellij.lang.annotations.Language
import org.junit.jupiter.api.Test
import java.time.LocalDate
import java.util.UUID
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertTrue

class GrunnlagForLøpendeVilkårLøsningRiverTest {
    private val mottatteLøsninger = mutableListOf<Any>()
    private val løsningsmottaker =
        object : Løsningsmottaker {
            override fun løsning(
                hendelseId: UUID,
                contextId: UUID,
                behovId: UUID,
                løsning: Any,
                sti: List<Int>,
                kontekstbasertPubliserer: MeldingPubliserer,
            ) {
                mottatteLøsninger.add(løsning)
            }
        }
    private val testRapid = TestRapid().medRivers(GrunnlagForLøpendeVilkårLøsningRiver(løsningsmottaker))

    private val grunnlagId = UUID.randomUUID()
    private val januar = Periode(LocalDate.of(2026, 1, 1), LocalDate.of(2026, 1, 31))

    @Test
    fun `tar inn løsning uten vurderte dager`() {
        testRapid.sendTestMessage(
            løsning(
                """
                {
                  "dagerTilVurdering": [
                    {
                      "dato": "2026-01-22",
                      "yrkesaktiviteterTilVurdering": [ { "yrkesaktivitetstype": "ARBEIDSTAKER", "organisasjonsnummer": "a1" } ]
                    }
                  ]
                }
                """,
            ),
        )

        val grunnlag = assertIs<GrunnlagForLøpendeVilkår>(mottatteLøsninger.single())
        assertEquals(GrunnlagForLøpendeVilkår.Id(grunnlagId), grunnlag.id)
        assertTrue(grunnlag.harDagerTilVurderingFor(GrunnlagForLøpendeVilkår.Yrkesaktivitetsperiode(Yrkesaktivitetstype.ARBEIDSTAKER, "a1", januar)))
        assertFalse(grunnlag.harVurderteDagerFor(GrunnlagForLøpendeVilkår.Yrkesaktivitetsperiode(Yrkesaktivitetstype.ARBEIDSTAKER, "a1", januar)))
    }

    @Test
    fun `tar inn de vurderte dagene`() {
        testRapid.sendTestMessage(
            løsning(
                """
                {
                  "dagerTilVurdering": [],
                  "vurderteDager": [
                    {
                      "dato": "2026-01-22",
                      "yrkesaktiviteter": [ { "yrkesaktivitetstype": "SELVSTENDIG", "organisasjonsnummer": null } ]
                    }
                  ]
                }
                """,
            ),
        )

        val grunnlag = assertIs<GrunnlagForLøpendeVilkår>(mottatteLøsninger.single())
        assertFalse(grunnlag.harDagerTilVurderingFor(GrunnlagForLøpendeVilkår.Yrkesaktivitetsperiode(Yrkesaktivitetstype.SELVSTENDIG, "SELVSTENDIG", januar)))
        assertTrue(grunnlag.harVurderteDagerFor(GrunnlagForLøpendeVilkår.Yrkesaktivitetsperiode(Yrkesaktivitetstype.SELVSTENDIG, "SELVSTENDIG", januar)))
    }

    @Language("JSON")
    private fun løsning(løsning: String): String =
        """
        {
          "@event_name": "behov",
          "@behov": [ "GrunnlagForLøpendeVilkår" ],
          "@final": true,
          "@id": "${UUID.randomUUID()}",
          "@opprettet": "2026-01-23T00:00:00.000",
          "fødselsnummer": "${lagIdentitetsnummer().value}",
          "contextId": "${UUID.randomUUID()}",
          "hendelseId": "${UUID.randomUUID()}",
          "sti": [0, 3],
          "GrunnlagForLøpendeVilkår": { "grunnlagForLøpendeVilkårId": "$grunnlagId" },
          "@løsning": { "GrunnlagForLøpendeVilkår": $løsning }
        }
        """
}
