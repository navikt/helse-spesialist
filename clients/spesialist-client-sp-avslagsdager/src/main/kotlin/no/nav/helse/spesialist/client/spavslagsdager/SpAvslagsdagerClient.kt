package no.nav.helse.spesialist.client.spavslagsdager

import com.fasterxml.jackson.annotation.JsonIgnoreProperties
import com.fasterxml.jackson.annotation.JsonProperty
import com.github.navikt.tbd_libs.access_token.AccessTokenProvider
import no.nav.helse.modell.objectMapper
import no.nav.helse.modell.vedtaksperiode.Yrkesaktivitetstype
import no.nav.helse.spesialist.application.GrunnlagForLøpendeVilkårHenter
import no.nav.helse.spesialist.application.PersonPseudoId
import no.nav.helse.spesialist.application.tilgangskontroll.AccessToken
import no.nav.helse.spesialist.domain.GrunnlagForLøpendeVilkår
import org.apache.hc.client5.http.fluent.Request
import org.apache.hc.core5.http.ContentType
import org.apache.hc.core5.http.io.entity.EntityUtils
import org.apache.hc.core5.util.Timeout
import tools.jackson.module.kotlin.readValue
import java.time.LocalDate
import java.util.UUID

internal class SpAvslagsdagerClient(
    private val configuration: ClientSpAvslagsdagerModule.Configuration,
    private val accessTokenProvider: AccessTokenProvider,
) : GrunnlagForLøpendeVilkårHenter {
    override fun hent(
        personId: PersonPseudoId,
        grunnlagId: GrunnlagForLøpendeVilkår.Id,
        accessToken: AccessToken,
    ): GrunnlagForLøpendeVilkår {
        val token = accessTokenProvider.oboToken(accessToken.value, configuration.scope)
        val uri = "${configuration.baseUrl.trimEnd('/')}/api/personer/${personId.value}/avslagsdager/${grunnlagId.value}"
        return Request
            .get(uri)
            .connectTimeout(Timeout.ofSeconds(5))
            .responseTimeout(Timeout.ofSeconds(10))
            .setHeader("Authorization", "Bearer $token")
            .setHeader("Accept", ContentType.APPLICATION_JSON.mimeType)
            .execute()
            .handleResponse { response ->
                check(response.code == 200) { "Oppslag i sp-avslagsdager feilet med HTTP ${response.code}" }
                val grunnlag = objectMapper.readValue<ApiGrunnlag>(EntityUtils.toString(response.entity))
                check(grunnlag.grunnlagForLøpendeVilkårId == grunnlagId.value) { "sp-avslagsdager svarte med et annet grunnlag" }
                // De vurderte dagene i REST-svaret har ikke yrkesaktivitetene, bare Kafka-løsningen har dem. Sperren ved godkjenning trenger bare dagene til vurdering.
                GrunnlagForLøpendeVilkår.fraOppslag(grunnlagId, grunnlag.dagerTilVurdering.map { it.tilDomene() }, vurderteDager = emptyList())
            }
    }
}

@JsonIgnoreProperties(ignoreUnknown = true)
private data class ApiGrunnlag(
    @param:JsonProperty(required = true) val grunnlagForLøpendeVilkårId: UUID,
    @param:JsonProperty(required = true) val dagerTilVurdering: List<ApiDagTilVurdering>,
)

@JsonIgnoreProperties(ignoreUnknown = true)
private data class ApiDagTilVurdering(
    @param:JsonProperty(required = true) val dato: LocalDate,
    @param:JsonProperty(required = true) val yrkesaktiviteterTilVurdering: List<ApiYrkesaktivitet>,
) {
    fun tilDomene() =
        GrunnlagForLøpendeVilkår.DagTilVurdering(
            dato = dato,
            yrkesaktiviteterTilVurdering =
                yrkesaktiviteterTilVurdering.map {
                    GrunnlagForLøpendeVilkår.YrkesaktivitetTilVurdering(it.yrkesaktivitetstype, it.organisasjonsnummer)
                },
        )
}

@JsonIgnoreProperties(ignoreUnknown = true)
private data class ApiYrkesaktivitet(
    @param:JsonProperty(required = true) val yrkesaktivitetstype: Yrkesaktivitetstype,
    val organisasjonsnummer: String?,
)
