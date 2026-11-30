package no.nav.helse.spesialist.application

import no.nav.helse.spesialist.application.tilgangskontroll.AccessToken
import no.nav.helse.spesialist.domain.GrunnlagForLøpendeVilkår

class FakeGrunnlagForLøpendeVilkårHenter : GrunnlagForLøpendeVilkårHenter {
    val grunnlag = mutableMapOf<GrunnlagForLøpendeVilkår.Id, GrunnlagForLøpendeVilkår>()

    override fun hent(
        personId: PersonPseudoId,
        grunnlagId: GrunnlagForLøpendeVilkår.Id,
        accessToken: AccessToken,
    ): GrunnlagForLøpendeVilkår {
        check(accessToken.value.isNotBlank()) { "Saksbehandlerens token mangler" }
        return grunnlag.getValue(grunnlagId)
    }
}
