package no.nav.helse.spesialist.application

import no.nav.helse.db.SessionContext
import no.nav.helse.spesialist.application.tilgangskontroll.AccessToken
import no.nav.helse.spesialist.domain.Identitetsnummer
import no.nav.helse.spesialist.domain.oppgave.Oppgave

class GrunnlagForLøpendeVilkårKontroll(
    private val transaksjon: SessionContext,
    private val henter: GrunnlagForLøpendeVilkårHenter,
    private val personPseudoIdProvider: PersonPseudoIdProvider,
) {
    /**
     * Om grunnlaget for løpende vilkår i oppgavens godkjenningsbehov har dager til og med tom for perioden som saksbehandler
     * ikke har vurdert. Senere dager sperrer perioden de hører til, fordi Spleis godkjenner periodene i rekkefølge.
     * Et behov uten `grunnlagForLøpendeVilkårId` har ingenting å slå opp, og gir `false`.
     */
    fun harDagerTilVurdering(
        oppgave: Oppgave,
        identitetsnummer: Identitetsnummer,
        accessToken: AccessToken,
    ): Boolean {
        val behov = transaksjon.meldingDao.finnGodkjenningsbehov(oppgave.godkjenningsbehovId).data()
        val grunnlagId = behov.grunnlagForLøpendeVilkårId ?: return false
        return henter
            .hent(personPseudoIdProvider.nyPersonPseudoId(identitetsnummer), grunnlagId, accessToken)
            .harDagerTilVurderingTilOgMed(behov.periodeTom)
    }
}
