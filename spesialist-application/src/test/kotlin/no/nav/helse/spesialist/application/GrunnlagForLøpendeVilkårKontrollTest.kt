package no.nav.helse.spesialist.application

import no.nav.helse.spesialist.application.kommando.ApplicationTest
import no.nav.helse.spesialist.application.testfixtures.lagGodkjenningsbehov
import no.nav.helse.spesialist.application.tilgangskontroll.AccessToken
import no.nav.helse.spesialist.domain.GrunnlagForLøpendeVilkår
import no.nav.helse.spesialist.domain.oppgave.Oppgave
import no.nav.helse.spesialist.domain.testfixtures.lagDagTilVurdering
import no.nav.helse.spesialist.domain.testfixtures.lagGrunnlagForLøpendeVilkår
import no.nav.helse.spesialist.domain.testfixtures.lagOppgave
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import java.util.UUID
import kotlin.test.assertFalse
import kotlin.test.assertTrue

internal class GrunnlagForLøpendeVilkårKontrollTest : ApplicationTest() {
    private val henter = FakeGrunnlagForLøpendeVilkårHenter()
    private val kontroll = GrunnlagForLøpendeVilkårKontroll(sessionContext, henter, InMemoryPersonPseudoIdProvider())

    @Test
    fun `grunnlag med dager til vurdering`() {
        val grunnlag = lagGrunnlagForLøpendeVilkår(dagerTilVurdering = listOf(lagDagTilVurdering(behandling1.fom))).also { henter.grunnlag[it.id] = it }

        assertTrue(kontroll.harDagerTilVurdering(lagOppgaveMedBehov(grunnlag.id), person.id, TOKEN))
    }

    @Test
    fun `dager til vurdering før oppgavens vedtaksperiode sperrer`() {
        val dagFørPerioden = behandling1.fom.minusDays(1)
        val grunnlag = lagGrunnlagForLøpendeVilkår(dagerTilVurdering = listOf(lagDagTilVurdering(dagFørPerioden))).also { henter.grunnlag[it.id] = it }

        assertTrue(kontroll.harDagerTilVurdering(lagOppgaveMedBehov(grunnlag.id), person.id, TOKEN))
    }

    @Test
    fun `dager til vurdering etter oppgavens vedtaksperiode sperrer ikke, de sperrer perioden de hører til`() {
        val dagEtterPerioden = behandling1.tom.plusDays(1)
        val grunnlag = lagGrunnlagForLøpendeVilkår(dagerTilVurdering = listOf(lagDagTilVurdering(dagEtterPerioden))).also { henter.grunnlag[it.id] = it }

        assertFalse(kontroll.harDagerTilVurdering(lagOppgaveMedBehov(grunnlag.id), person.id, TOKEN))
    }

    @Test
    fun `grunnlag uten dager til vurdering`() {
        val grunnlag = lagGrunnlagForLøpendeVilkår().also { henter.grunnlag[it.id] = it }

        assertFalse(kontroll.harDagerTilVurdering(lagOppgaveMedBehov(grunnlag.id), person.id, TOKEN))
    }

    @Test
    fun `behov uten grunnlags-ID har ingen dager til vurdering`() {
        assertFalse(kontroll.harDagerTilVurdering(lagOppgaveMedBehov(null), person.id, TOKEN))
    }

    @Test
    fun `oppslagsfeil slippes ikke gjennom`() {
        val oppgave = lagOppgaveMedBehov(GrunnlagForLøpendeVilkår.Id(UUID.randomUUID()))

        assertThrows<NoSuchElementException> { kontroll.harDagerTilVurdering(oppgave, person.id, TOKEN) }
    }

    private fun lagOppgaveMedBehov(grunnlagId: GrunnlagForLøpendeVilkår.Id?): Oppgave {
        val behov = lagGodkjenningsbehov(behandling1, vedtaksperiode1, grunnlagId).also { sessionContext.meldingDao.lagre(it) }
        return lagOppgave(behandling1.spleisBehandlingId!!, behov.id, vedtaksperiode1.id)
    }

    private companion object {
        val TOKEN = AccessToken("saksbehandlers-token")
    }
}
