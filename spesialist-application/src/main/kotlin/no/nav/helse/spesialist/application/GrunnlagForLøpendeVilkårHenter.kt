package no.nav.helse.spesialist.application

import no.nav.helse.spesialist.application.tilgangskontroll.AccessToken
import no.nav.helse.spesialist.domain.GrunnlagForLøpendeVilkår

interface GrunnlagForLøpendeVilkårHenter {
    fun hent(
        personId: PersonPseudoId,
        grunnlagId: GrunnlagForLøpendeVilkår.Id,
        accessToken: AccessToken,
    ): GrunnlagForLøpendeVilkår
}
