package no.nav.helse.spesialist.domain

import no.nav.helse.modell.vedtaksperiode.Yrkesaktivitetstype
import no.nav.helse.spesialist.domain.GrunnlagForLøpendeVilkår.YrkesaktivitetTilVurdering
import no.nav.helse.spesialist.domain.GrunnlagForLøpendeVilkår.Yrkesaktivitetsperiode
import no.nav.helse.spesialist.domain.testfixtures.lagDagTilVurdering
import no.nav.helse.spesialist.domain.testfixtures.lagGrunnlagForLøpendeVilkår
import no.nav.helse.spesialist.domain.testfixtures.lagVurdertDag
import java.time.LocalDate
import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class GrunnlagForLøpendeVilkårTest {
    @Test
    fun `bare dager til og med datoen teller som dager til vurdering til og med datoen`() {
        val grunnlag =
            lagGrunnlagForLøpendeVilkår(
                dagerTilVurdering = listOf(lagDagTilVurdering(LocalDate.of(2026, 1, 22))),
            )

        assertTrue(grunnlag.harDagerTilVurderingTilOgMed(LocalDate.of(2026, 1, 22)))
        assertFalse(grunnlag.harDagerTilVurderingTilOgMed(LocalDate.of(2026, 1, 21)))
        assertFalse(lagGrunnlagForLøpendeVilkår().harDagerTilVurderingTilOgMed(LocalDate.of(2026, 1, 22)))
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

        assertTrue(grunnlag.harDagerTilVurderingFor(Yrkesaktivitetsperiode(Yrkesaktivitetstype.ARBEIDSTAKER, "a1", januar)))
        assertFalse(grunnlag.harDagerTilVurderingFor(Yrkesaktivitetsperiode(Yrkesaktivitetstype.ARBEIDSTAKER, "a2", januar)))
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

        assertTrue(grunnlag.harDagerTilVurderingFor(Yrkesaktivitetsperiode(Yrkesaktivitetstype.SELVSTENDIG, "SELVSTENDIG", januar)))
        assertFalse(grunnlag.harDagerTilVurderingFor(Yrkesaktivitetsperiode(Yrkesaktivitetstype.ARBEIDSTAKER, "a1", januar)))
    }

    @Test
    fun `en dag til vurdering utenfor perioden gjelder ikke perioden`() {
        val grunnlag =
            lagGrunnlagForLøpendeVilkår(
                dagerTilVurdering = listOf(lagDagTilVurdering(LocalDate.of(2026, 1, 10), a1)),
            )

        assertTrue(grunnlag.harDagerTilVurderingFor(Yrkesaktivitetsperiode(Yrkesaktivitetstype.ARBEIDSTAKER, "a1", Periode(LocalDate.of(2026, 1, 1), LocalDate.of(2026, 1, 10)))))
        assertFalse(grunnlag.harDagerTilVurderingFor(Yrkesaktivitetsperiode(Yrkesaktivitetstype.ARBEIDSTAKER, "a1", Periode(LocalDate.of(2026, 1, 11), LocalDate.of(2026, 1, 31)))))
    }

    @Test
    fun `vurderte dager gjelder yrkesaktiviteten innenfor perioden`() {
        val grunnlag =
            lagGrunnlagForLøpendeVilkår(
                vurderteDager = listOf(lagVurdertDag(LocalDate.of(2026, 1, 10), a1)),
            )

        assertFalse(grunnlag.harDagerTilVurderingTilOgMed(januar.tom))
        assertTrue(grunnlag.harVurderteDagerFor(Yrkesaktivitetsperiode(Yrkesaktivitetstype.ARBEIDSTAKER, "a1", januar)))
        assertFalse(grunnlag.harVurderteDagerFor(Yrkesaktivitetsperiode(Yrkesaktivitetstype.ARBEIDSTAKER, "a2", januar)))
        assertFalse(grunnlag.harVurderteDagerFor(Yrkesaktivitetsperiode(Yrkesaktivitetstype.ARBEIDSTAKER, "a1", Periode(LocalDate.of(2026, 1, 11), LocalDate.of(2026, 1, 31)))))
    }

    private companion object {
        val januar = Periode(LocalDate.of(2026, 1, 1), LocalDate.of(2026, 1, 31))
        val a1 = YrkesaktivitetTilVurdering(Yrkesaktivitetstype.ARBEIDSTAKER, "a1")
    }
}
