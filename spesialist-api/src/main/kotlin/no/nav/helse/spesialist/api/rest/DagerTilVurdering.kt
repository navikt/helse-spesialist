package no.nav.helse.spesialist.api.rest

import no.nav.helse.spesialist.application.GrunnlagForLøpendeVilkårHenter
import no.nav.helse.spesialist.application.GrunnlagForLøpendeVilkårKontroll
import no.nav.helse.spesialist.domain.Identitetsnummer
import no.nav.helse.spesialist.domain.oppgave.Oppgave

internal fun KallKontekst.harDagerTilVurdering(
    oppgave: Oppgave,
    identitetsnummer: Identitetsnummer,
    grunnlagForLøpendeVilkårHenter: GrunnlagForLøpendeVilkårHenter,
): Boolean =
    GrunnlagForLøpendeVilkårKontroll(transaksjon, grunnlagForLøpendeVilkårHenter, personPseudoIdProvider)
        .harDagerTilVurdering(oppgave, identitetsnummer, accessToken)
