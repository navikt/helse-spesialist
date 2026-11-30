package no.nav.helse.spesialist.domain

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
                dagerTilVurdering = listOf(LocalDate.of(2026, 1, 22)),
            )

        assertTrue(grunnlag.harDagerTilVurdering())
    }
}
