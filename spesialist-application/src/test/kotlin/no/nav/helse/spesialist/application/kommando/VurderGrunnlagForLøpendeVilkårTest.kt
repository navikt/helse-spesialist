package no.nav.helse.spesialist.application.kommando

import no.nav.helse.mediator.CommandContextObserver
import no.nav.helse.modell.kommando.CommandContext
import no.nav.helse.modell.kommando.VurderGrunnlagForLøpendeVilkår
import no.nav.helse.modell.melding.Behov
import no.nav.helse.modell.person.vedtaksperiode.Varselkode.RV_IV_2
import no.nav.helse.modell.person.vedtaksperiode.Varselkode.RV_SØ_8
import no.nav.helse.modell.vedtaksperiode.Yrkesaktivitetstype
import no.nav.helse.spesialist.domain.Behandling
import no.nav.helse.spesialist.domain.GrunnlagForLøpendeVilkår
import no.nav.helse.spesialist.domain.GrunnlagForLøpendeVilkår.YrkesaktivitetTilVurdering
import no.nav.helse.spesialist.domain.Varsel
import no.nav.helse.spesialist.domain.testfixtures.jan
import no.nav.helse.spesialist.domain.testfixtures.lagBehandling
import no.nav.helse.spesialist.domain.testfixtures.lagDagTilVurdering
import no.nav.helse.spesialist.domain.testfixtures.lagGrunnlagForLøpendeVilkår
import no.nav.helse.spesialist.domain.testfixtures.lagVedtaksperiode
import no.nav.helse.spesialist.domain.testfixtures.lagVurdertDag
import java.time.LocalDate
import java.util.UUID
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

internal class VurderGrunnlagForLøpendeVilkårTest : ApplicationTest() {
    private val observer =
        object : CommandContextObserver {
            val behov = mutableListOf<Behov>()

            override fun behov(
                behov: Behov,
                commandContextId: UUID,
                sti: List<Int>,
            ) {
                this.behov.add(behov)
            }
        }
    private val commandContext = CommandContext(UUID.randomUUID()).also { it.nyObserver(observer) }
    private val grunnlagId = GrunnlagForLøpendeVilkår.Id(UUID.randomUUID())

    private val a1 = "a1"
    private val a2 = "a2"
    private val gjeldendeBehandling = behandlingFor(a1)

    @Test
    fun `godkjenningsbehov uten grunnlag for løpende vilkår hopper over`() {
        assertTrue(kommando(grunnlagId = null).execute(commandContext, sessionContext, outbox))
        assertEquals(emptyList(), observer.behov)
    }

    @Test
    fun `ber om grunnlaget og venter på løsning`() {
        assertFalse(kommando().execute(commandContext, sessionContext, outbox))
        assertEquals(listOf<Behov>(Behov.GrunnlagForLøpendeVilkår(grunnlagId)), observer.behov)
    }

    @Test
    fun `ber om grunnlaget på nytt når løsningen ikke har kommet ennå`() {
        assertFalse(kommando().resume(commandContext, sessionContext, outbox))
        assertEquals(listOf<Behov>(Behov.GrunnlagForLøpendeVilkår(grunnlagId)), observer.behov)
    }

    @Test
    fun `ber om grunnlaget på nytt når løsningen gjelder et annet grunnlag`() {
        commandContext.add(lagGrunnlagForLøpendeVilkår(dagerTilVurdering = listOf(dagTilVurderingFor(a1))))

        assertFalse(kommando().resume(commandContext, sessionContext, outbox))
        assertEquals(listOf<Behov>(Behov.GrunnlagForLøpendeVilkår(grunnlagId)), observer.behov)
        gjeldendeBehandling.assertHarIkkeVarsel(RV_SØ_8.name)
    }

    @Test
    fun `grunnlag uten dager til vurdering gir ikke varsel`() {
        commandContext.add(lagGrunnlagForLøpendeVilkår(id = grunnlagId))

        assertTrue(kommando().resume(commandContext, sessionContext, outbox))
        gjeldendeBehandling.assertHarIkkeVarsel(RV_SØ_8.name)
    }

    @Test
    fun `varsel på behandlingen til yrkesaktiviteten som er i en AUU, ikke på den som har ferie`() {
        val auuForA2 = behandlingFor(a2, tilstand = Behandling.Tilstand.AvsluttetUtenVedtak)
        commandContext.add(grunnlag(dagTilVurderingFor(a2)))

        assertTrue(kommando().resume(commandContext, sessionContext, outbox))
        auuForA2.assertHarVarsel(RV_SØ_8.name, Varsel.Status.AKTIV)
        gjeldendeBehandling.assertHarIkkeVarsel(RV_SØ_8.name)
    }

    @Test
    fun `aktivt varsel blir inaktivt når nytt grunnlag ikke har dager til vurdering for yrkesaktiviteten`() {
        val behandlingForA2 = behandlingFor(a2).also { it.nyttVarsel(RV_SØ_8.name) }
        commandContext.add(grunnlag(dagTilVurderingFor(a1)))

        assertTrue(kommando().resume(commandContext, sessionContext, outbox))
        behandlingForA2.assertHarVarsel(RV_SØ_8.name, Varsel.Status.INAKTIV)
        gjeldendeBehandling.assertHarVarsel(RV_SØ_8.name, Varsel.Status.AKTIV)
    }

    @Test
    fun `vurdert varsel erstattes av et nytt aktivt varsel når det fortsatt er dager til vurdering`() {
        gjeldendeBehandling.nyttVarsel(RV_SØ_8.name, Varsel.Status.VURDERT)
        commandContext.add(grunnlag(dagTilVurderingFor(a1)))

        assertTrue(kommando().resume(commandContext, sessionContext, outbox))
        gjeldendeBehandling.assertHarVarsel(RV_SØ_8.name, Varsel.Status.AKTIV)
        gjeldendeBehandling.assertAntallVarsler(1)
    }

    @Test
    fun `inaktivt varsel reaktiveres når det kommer dager til vurdering`() {
        gjeldendeBehandling.nyttVarsel(RV_SØ_8.name, Varsel.Status.INAKTIV)
        commandContext.add(grunnlag(dagTilVurderingFor(a1)))

        assertTrue(kommando().resume(commandContext, sessionContext, outbox))
        gjeldendeBehandling.assertHarVarsel(RV_SØ_8.name, Varsel.Status.AKTIV)
        gjeldendeBehandling.assertAntallVarsler(1)
    }

    @Test
    fun `vedtatte behandlinger får ikke varsel`() {
        val vedtattForA2 = behandlingFor(a2, tilstand = Behandling.Tilstand.VedtakFattet)
        commandContext.add(grunnlag(dagTilVurderingFor(a2)))

        assertTrue(kommando().resume(commandContext, sessionContext, outbox))
        vedtattForA2.assertHarIkkeVarsel(RV_SØ_8.name)
        gjeldendeBehandling.assertHarIkkeVarsel(RV_SØ_8.name)
    }

    @Test
    fun `varsel bare på AUU-en med dagen til vurdering, ikke på forlengelsen`() {
        val auu = behandlingFor(a1, fom = 1.jan(2026), tom = 16.jan(2026), tilstand = Behandling.Tilstand.AvsluttetUtenVedtak)
        val forlengelse = behandlingFor(a1, fom = 17.jan(2026), tom = 31.jan(2026))
        commandContext.add(grunnlag(dagTilVurderingFor(a1)))

        assertTrue(kommando(forlengelse).resume(commandContext, sessionContext, outbox))
        auu.assertHarVarsel(RV_SØ_8.name, Varsel.Status.AKTIV)
        forlengelse.assertHarIkkeVarsel(RV_SØ_8.name)
    }

    @Test
    fun `aktivt varsel blir liggende når dagen i perioden er vurdert`() {
        gjeldendeBehandling.nyttVarsel(RV_SØ_8.name)
        commandContext.add(grunnlag(vurderteDager = listOf(vurdertDagFor(a1))))

        assertTrue(kommando().resume(commandContext, sessionContext, outbox))
        gjeldendeBehandling.assertHarVarsel(RV_SØ_8.name, Varsel.Status.AKTIV)
    }

    @Test
    fun `vurdert varsel blir liggende når dagen i perioden er vurdert`() {
        gjeldendeBehandling.nyttVarsel(RV_SØ_8.name, Varsel.Status.VURDERT)
        commandContext.add(grunnlag(vurderteDager = listOf(vurdertDagFor(a1))))

        assertTrue(kommando().resume(commandContext, sessionContext, outbox))
        gjeldendeBehandling.assertHarVarsel(RV_SØ_8.name, Varsel.Status.VURDERT)
        gjeldendeBehandling.assertAntallVarsler(1)
    }

    @Test
    fun `varselet på forlengelsen blir inaktivt når den vurderte dagen er i AUU-en`() {
        val auu = behandlingFor(a1, fom = 1.jan(2026), tom = 16.jan(2026), tilstand = Behandling.Tilstand.AvsluttetUtenVedtak).also { it.nyttVarsel(RV_SØ_8.name) }
        val forlengelse = behandlingFor(a1, fom = 17.jan(2026), tom = 31.jan(2026)).also { it.nyttVarsel(RV_SØ_8.name) }
        commandContext.add(grunnlag(vurderteDager = listOf(vurdertDagFor(a1))))

        assertTrue(kommando(forlengelse).resume(commandContext, sessionContext, outbox))
        auu.assertHarVarsel(RV_SØ_8.name, Varsel.Status.AKTIV)
        forlengelse.assertHarVarsel(RV_SØ_8.name, Varsel.Status.INAKTIV)
    }

    @Test
    fun `andre aktive varsler blir ikke deaktivert`() {
        gjeldendeBehandling.nyttVarsel(RV_IV_2.name)
        commandContext.add(lagGrunnlagForLøpendeVilkår(id = grunnlagId))

        assertTrue(kommando().resume(commandContext, sessionContext, outbox))
        gjeldendeBehandling.assertHarVarsel(RV_IV_2.name, Varsel.Status.AKTIV)
    }

    @Test
    fun `andre vurderte varsler blir ikke slettet`() {
        gjeldendeBehandling.nyttVarsel(RV_IV_2.name, Varsel.Status.VURDERT)
        commandContext.add(grunnlag(dagTilVurderingFor(a1)))

        assertTrue(kommando().resume(commandContext, sessionContext, outbox))
        gjeldendeBehandling.assertHarVarsel(RV_IV_2.name, Varsel.Status.VURDERT)
        gjeldendeBehandling.assertHarVarsel(RV_SØ_8.name, Varsel.Status.AKTIV)
    }

    private fun kommando(grunnlagId: GrunnlagForLøpendeVilkår.Id? = this.grunnlagId) = kommando(gjeldendeBehandling, grunnlagId)

    private fun kommando(
        behandling: Behandling,
        grunnlagId: GrunnlagForLøpendeVilkår.Id? = this.grunnlagId,
    ) = VurderGrunnlagForLøpendeVilkår(
        fødselsnummer = person.id.value,
        grunnlagForLøpendeVilkårId = grunnlagId,
        spleisBehandlingId = behandling.spleisBehandlingId!!,
    )

    private fun grunnlag(
        vararg dagerTilVurdering: GrunnlagForLøpendeVilkår.DagTilVurdering,
        vurderteDager: List<GrunnlagForLøpendeVilkår.VurdertDag> = emptyList(),
    ) = lagGrunnlagForLøpendeVilkår(id = grunnlagId, dagerTilVurdering = dagerTilVurdering.toList(), vurderteDager = vurderteDager)

    private fun dagTilVurderingFor(organisasjonsnummer: String) = lagDagTilVurdering(10.jan(2026), YrkesaktivitetTilVurdering(Yrkesaktivitetstype.ARBEIDSTAKER, organisasjonsnummer))

    private fun vurdertDagFor(organisasjonsnummer: String) = lagVurdertDag(10.jan(2026), YrkesaktivitetTilVurdering(Yrkesaktivitetstype.ARBEIDSTAKER, organisasjonsnummer))

    private fun behandlingFor(
        organisasjonsnummer: String,
        fom: LocalDate = 1.jan(2026),
        tom: LocalDate = 31.jan(2026),
        tilstand: Behandling.Tilstand = Behandling.Tilstand.KlarTilBehandling,
    ): Behandling {
        val vedtaksperiode = lagVedtaksperiode(identitetsnummer = person.id, organisasjonsnummer = organisasjonsnummer).also { sessionContext.vedtaksperiodeRepository.lagre(it) }
        return lagBehandling(vedtaksperiodeId = vedtaksperiode.id, fom = fom, tom = tom, skjæringstidspunkt = 1.jan(2026), tilstand = tilstand)
            .also { sessionContext.behandlingRepository.lagre(it) }
    }
}
