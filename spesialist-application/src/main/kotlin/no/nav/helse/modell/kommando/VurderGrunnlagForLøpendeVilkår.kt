package no.nav.helse.modell.kommando

import no.nav.helse.db.SessionContext
import no.nav.helse.modell.melding.Behov
import no.nav.helse.modell.person.vedtaksperiode.Varselkode.RV_SØ_8
import no.nav.helse.spesialist.application.Outbox
import no.nav.helse.spesialist.domain.Behandling
import no.nav.helse.spesialist.domain.GrunnlagForLøpendeVilkår
import no.nav.helse.spesialist.domain.Periode
import no.nav.helse.spesialist.domain.SpleisBehandlingId
import no.nav.helse.spesialist.domain.Varsel
import no.nav.helse.spesialist.domain.Varsel.Companion.reaktiverEksisterendeEllerOpprettNytt

/**
 * Henter grunnlaget for løpende vilkår fra sp-avslagsdager før automatiseringen, og legger på eller deaktiverer
 * varsler ut fra dagene til vurdering. I dag er oppholdskravet det eneste løpende vilkåret, og dager til vurdering
 * gir RV_SØ_8 på behandlingene som har dagen i perioden sin. En behandling med bare vurderte dager beholder varselet,
 * så saksbehandler må vurdere det. De andre behandlingene får varselet deaktivert.
 */
internal class VurderGrunnlagForLøpendeVilkår(
    private val fødselsnummer: String,
    private val grunnlagForLøpendeVilkårId: GrunnlagForLøpendeVilkår.Id?,
    private val spleisBehandlingId: SpleisBehandlingId,
) : Command {
    override fun execute(
        commandContext: CommandContext,
        sessionContext: SessionContext,
        outbox: Outbox,
    ): Boolean {
        if (grunnlagForLøpendeVilkårId == null) return true
        return behov(commandContext, grunnlagForLøpendeVilkårId)
    }

    override fun resume(
        commandContext: CommandContext,
        sessionContext: SessionContext,
        outbox: Outbox,
    ): Boolean {
        if (grunnlagForLøpendeVilkårId == null) return true
        val grunnlag =
            commandContext.get<GrunnlagForLøpendeVilkår>()?.takeIf { it.id == grunnlagForLøpendeVilkårId }
                ?: return behov(commandContext, grunnlagForLøpendeVilkårId)

        val behandling = sessionContext.behandlingRepository.finn(spleisBehandlingId)
        val behandlingerSomKanEndres =
            sessionContext.behandlingRepository
                .finnBehandlingspakke(behandling, fødselsnummer)
                .filterNot { it.tilstand == Behandling.Tilstand.VedtakFattet }
        val yrkesaktivitetsperioder = behandlingerSomKanEndres.associateWith { yrkesaktivitetsperiode(sessionContext, it) }
        val behandlingerTilVurdering =
            yrkesaktivitetsperioder.filterValues { it != null && grunnlag.harDagerTilVurderingFor(it) }.keys

        yrkesaktivitetsperioder.forEach { (behandlingIPakken, yrkesaktivitetsperiode) ->
            val varsler = sessionContext.varselRepository.finnVarslerFor(behandlingIPakken.id)
            when {
                behandlingIPakken in behandlingerTilVurdering -> leggPåVarsel(sessionContext, behandlingIPakken, varsler)
                yrkesaktivitetsperiode != null && grunnlag.harVurderteDagerFor(yrkesaktivitetsperiode) -> Unit
                else -> deaktiverVarsel(sessionContext, varsler)
            }
        }
        return true
    }

    private fun yrkesaktivitetsperiode(
        sessionContext: SessionContext,
        behandling: Behandling,
    ): GrunnlagForLøpendeVilkår.Yrkesaktivitetsperiode? {
        val vedtaksperiode = sessionContext.vedtaksperiodeRepository.finnOrNull(behandling.vedtaksperiodeId) ?: return null
        return GrunnlagForLøpendeVilkår.Yrkesaktivitetsperiode(
            behandling.yrkesaktivitetstype,
            vedtaksperiode.organisasjonsnummer,
            Periode(behandling.fom, behandling.tom),
        )
    }

    private fun leggPåVarsel(
        sessionContext: SessionContext,
        behandling: Behandling,
        varsler: List<Varsel>,
    ) {
        val vurdertVarsel = varsler.find { it.kode == RV_SØ_8.name && it.status == Varsel.Status.VURDERT }
        if (vurdertVarsel != null) sessionContext.varselRepository.slett(vurdertVarsel.id)
        varsler
            .filterNot { it == vurdertVarsel }
            .reaktiverEksisterendeEllerOpprettNytt(RV_SØ_8, behandling)
            ?.let { sessionContext.varselRepository.lagre(it) }
    }

    private fun deaktiverVarsel(
        sessionContext: SessionContext,
        varsler: List<Varsel>,
    ) {
        varsler
            .find { it.kode == RV_SØ_8.name && it.status == Varsel.Status.AKTIV }
            ?.let {
                it.deaktiver()
                sessionContext.varselRepository.lagre(it)
            }
    }

    private fun behov(
        commandContext: CommandContext,
        grunnlagForLøpendeVilkårId: GrunnlagForLøpendeVilkår.Id,
    ): Boolean {
        commandContext.behov(Behov.GrunnlagForLøpendeVilkår(grunnlagForLøpendeVilkårId))
        return false
    }
}
