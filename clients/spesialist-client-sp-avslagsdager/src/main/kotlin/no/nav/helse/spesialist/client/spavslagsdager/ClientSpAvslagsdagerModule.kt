package no.nav.helse.spesialist.client.spavslagsdager

import com.github.navikt.tbd_libs.access_token.AccessTokenProvider
import no.nav.helse.spesialist.application.GrunnlagForLøpendeVilkårHenter

class ClientSpAvslagsdagerModule(
    configuration: Configuration,
    accessTokenProvider: AccessTokenProvider,
) {
    data class Configuration(
        val baseUrl: String,
        val scope: String,
    )

    val grunnlagForLøpendeVilkårHenter: GrunnlagForLøpendeVilkårHenter = SpAvslagsdagerClient(configuration, accessTokenProvider)
}
