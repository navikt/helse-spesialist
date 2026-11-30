package no.nav.helse.spesialist.api.rest.personer

import io.ktor.http.*
import no.nav.helse.modell.vilkårsprøving.Avviksvurdering
import no.nav.helse.spesialist.api.AuditLogger
import no.nav.helse.spesialist.api.rest.*
import no.nav.helse.spesialist.api.rest.resources.Personer
import no.nav.helse.spesialist.application.PersonPseudoId
import no.nav.helse.spesialist.application.logg.MdcKey
import no.nav.helse.spesialist.application.logg.loggWarn

class GetAvviksvurderingForVilkarsgrunnlagBehandler :
    GetBehandler<
        Personer.PersonPseudoId.Vilkarsgrunnlag.VilkarsgrunnlagId.Avviksvurdering,
        ApiAvviksvurderingForVilkarsgrunnlag,
        ApiGetAvviksvurderingForVilkarsgrunnlagErrorCode,
    > {
    override val tag = Tags.PERSONER

    override fun behandle(
        resource: Personer.PersonPseudoId.Vilkarsgrunnlag.VilkarsgrunnlagId.Avviksvurdering,
        kallKontekst: KallKontekst,
    ): RestResponse<ApiAvviksvurderingForVilkarsgrunnlag, ApiGetAvviksvurderingForVilkarsgrunnlagErrorCode> {
        val personPseudoId = PersonPseudoId.fraUUID(resource.parent.parent.parent.pseudoId)
        return kallKontekst.medMdcOgAttribute(MdcKey.PERSON_PSEUDO_ID to personPseudoId.value.toString()) {
            val identitetsnummer =
                kallKontekst.personPseudoIdProvider.hentIdentitetsnummer(personPseudoId)
                    ?: run {
                        loggWarn("Identitetsnummeret ble ikke funnet", "personPseudoId" to personPseudoId)
                        return@medMdcOgAttribute RestResponse.Error(
                            ApiGetAvviksvurderingForVilkarsgrunnlagErrorCode.PERSON_PSEUDO_ID_IKKE_FUNNET,
                        )
                    }

            kallKontekst.medPerson(
                identitetsnummer = identitetsnummer,
                personIkkeFunnet = { ApiGetAvviksvurderingForVilkarsgrunnlagErrorCode.PERSON_IKKE_FUNNET },
                manglerTilgangTilPerson = {
                    AuditLogger.loggManglendeTilgang(saksbehandler = kallKontekst.saksbehandler, identitetsnummer = identitetsnummer)
                    ApiGetAvviksvurderingForVilkarsgrunnlagErrorCode.MANGLER_TILGANG_TIL_PERSON
                },
            ) { person ->
                // Et vilkårsgrunnlag-id fra URL-en er ikke bundet til personen, så vi sjekker eierskapet her
                val avviksvurdering =
                    kallKontekst.transaksjon.avviksvurderingRepository
                        .hentAvviksvurdering(resource.parent.vilkarsgrunnlagId)
                        ?.takeIf { it.fødselsnummer == person.id.value }
                AuditLogger.loggOk(saksbehandler = kallKontekst.saksbehandler, identitetsnummer = identitetsnummer)
                RestResponse.OK(ApiAvviksvurderingForVilkarsgrunnlag(avviksvurdering = avviksvurdering?.tilApiAvviksvurdering()))
            }
        }
    }

    private fun Avviksvurdering.tilApiAvviksvurdering() =
        ApiAvviksvurdering(
            avviksprosent = avviksprosent.toBigDecimal(),
            beregningsgrunnlag = beregningsgrunnlag.totalbeløp.toBigDecimal(),
            sammenligningsgrunnlag = sammenligningsgrunnlag.totalbeløp.toBigDecimal(),
            sammenligningsgrunnlagPerArbeidsgiver =
                sammenligningsgrunnlag.innrapporterteInntekter.map { innrapportertInntekt ->
                    ApiSammenligningsgrunnlagPerArbeidsgiver(
                        arbeidsgiver = innrapportertInntekt.arbeidsgiverreferanse,
                        belop = innrapportertInntekt.inntekter.sumOf { it.beløp.toBigDecimal() },
                        inntektFraAOrdningen =
                            innrapportertInntekt.inntekter.map { inntekt ->
                                ApiManedsinntektFraAOrdningen(maned = inntekt.årMåned, sum = inntekt.beløp.toBigDecimal())
                            },
                    )
                },
        )
}

enum class ApiGetAvviksvurderingForVilkarsgrunnlagErrorCode(
    override val title: String,
    override val statusCode: HttpStatusCode,
) : ApiErrorCode {
    PERSON_PSEUDO_ID_IKKE_FUNNET("PersonPseudoId har utløpt (eller aldri eksistert)", HttpStatusCode.NotFound),
    PERSON_IKKE_FUNNET("Fant ikke data for person", HttpStatusCode.NotFound),
    MANGLER_TILGANG_TIL_PERSON("Mangler tilgang til person", HttpStatusCode.Forbidden),
}
