package no.nav.helse.spesialist.domain

import no.nav.helse.modell.vedtaksperiode.Yrkesaktivitetstype
import no.nav.helse.spesialist.domain.GrunnlagForLøpendeVilkår.YrkesaktivitetTilVurdering
import no.nav.helse.spesialist.domain.testfixtures.lagDagTilVurdering
import no.nav.helse.spesialist.domain.testfixtures.lagGrunnlagForLøpendeVilkår
import java.time.LocalDate
import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class GrunnlagForLøpendeVilkårTest {
    @Test
    fun `grunnlag uten dager til vurdering trenger ingen vurdering`() {
        val grunnlag = lagGrunnlagForLøpendeVilkår()

        assertFalse(grunnlag.harDagerTilVurdering())
    }

    @Test
    fun `grunnlag med dager til vurdering trenger vurdering`() {
        val grunnlag =
            lagGrunnlagForLøpendeVilkår(
                dagerTilVurdering = listOf(lagDagTilVurdering(LocalDate.of(2026, 1, 22))),
            )

        assertTrue(grunnlag.harDagerTilVurdering())
    }

    @Test
    fun `arbeidstaker har dager til vurdering når organisasjonsnummeret står på en dag til vurdering`() {
        val grunnlag =
            lagGrunnlagForLøpendeVilkår(
                dagerTilVurdering =
                    listOf(
                        lagDagTilVurdering(
                            LocalDate.of(2026, 1, 22),
                            YrkesaktivitetTilVurdering(Yrkesaktivitetstype.ARBEIDSTAKER, "a1"),
                        ),
                    ),
            )

        assertTrue(grunnlag.harDagerTilVurderingFor(Yrkesaktivitetstype.ARBEIDSTAKER, "a1"))
        assertFalse(grunnlag.harDagerTilVurderingFor(Yrkesaktivitetstype.ARBEIDSTAKER, "a2"))
    }

    @Test
    fun `selvstendig har dager til vurdering når typen står på en dag til vurdering`() {
        val grunnlag =
            lagGrunnlagForLøpendeVilkår(
                dagerTilVurdering =
                    listOf(
                        lagDagTilVurdering(
                            LocalDate.of(2026, 1, 22),
                            YrkesaktivitetTilVurdering(Yrkesaktivitetstype.SELVSTENDIG, null),
                        ),
                    ),
            )

        assertTrue(grunnlag.harDagerTilVurderingFor(Yrkesaktivitetstype.SELVSTENDIG, "SELVSTENDIG"))
        assertFalse(grunnlag.harDagerTilVurderingFor(Yrkesaktivitetstype.ARBEIDSTAKER, "a1"))
    }
}
