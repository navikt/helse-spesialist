package no.nav.helse.modell.vedtaksperiode

import no.nav.helse.db.SessionContext
import no.nav.helse.mediator.*
import no.nav.helse.mediator.meldinger.Vedtaksperiodemelding
import no.nav.helse.mediator.oppgave.OppgaveService
import no.nav.helse.modell.automatisering.Automatisering
import no.nav.helse.modell.automatisering.VurderAutomatiskAvvisning
import no.nav.helse.modell.automatisering.VurderAutomatiskInnvilgelse
import no.nav.helse.modell.egenansatt.KontrollerEgenAnsattstatus
import no.nav.helse.modell.gosysoppgaver.VurderÅpenGosysoppgave
import no.nav.helse.modell.kommando.*
import no.nav.helse.modell.objectMapper
import no.nav.helse.modell.person.vedtaksperiode.SpleisBehandling
import no.nav.helse.modell.risiko.VurderVurderingsmomenter
import no.nav.helse.modell.utbetaling.Utbetaling
import no.nav.helse.modell.utbetaling.Utbetalingtype
import no.nav.helse.modell.varsel.VurderEnhetUtland
import no.nav.helse.modell.vergemal.VurderVergemålOgFullmakt
import no.nav.helse.spesialist.application.ForsikringsvurderingHenter
import no.nav.helse.spesialist.domain.GrunnlagForLøpendeVilkår
import no.nav.helse.spesialist.domain.Identitetsnummer
import no.nav.helse.spesialist.domain.Periode
import no.nav.helse.spesialist.domain.SpleisBehandlingId
import no.nav.helse.spesialist.domain.UtbetalingId
import no.nav.helse.spesialist.domain.VedtaksperiodeId
import tools.jackson.core.type.TypeReference
import tools.jackson.databind.JsonNode
import java.math.BigDecimal
import java.time.LocalDate
import java.time.LocalDateTime
import java.util.*

class Godkjenningsbehov(
    override val id: UUID,
    val opprettet: LocalDateTime,
    private val fødselsnummer: String,
    val organisasjonsnummer: String,
    val yrkesaktivitetstype: Yrkesaktivitetstype,
    private val vedtaksperiodeId: UUID,
    private val spleisBehandlinger: List<SpleisBehandling>,
    private val utbetalingId: UUID,
    val spleisBehandlingId: UUID,
    private val vilkårsgrunnlagId: UUID,
    val forsikringsvurderingId: UUID?,
    val opptjeningsvurderingId: UUID?,
    private val tags: List<String>,
    val grunnlagForLøpendeVilkårId: GrunnlagForLøpendeVilkår.Id?,
    val periodeFom: LocalDate,
    val periodeTom: LocalDate,
    val periodetype: Periodetype,
    val førstegangsbehandling: Boolean,
    val utbetalingtype: Utbetalingtype,
    val kanAvvises: Boolean,
    val inntektskilde: Inntektskilde,
    val orgnummereMedRelevanteArbeidsforhold: List<String>,
    val skjæringstidspunkt: LocalDate,
    val sykepengegrunnlagsfakta: Sykepengegrunnlagsfakta,
    val foreløpigBeregnetSluttPåSykepenger: LocalDate,
    val relevanteSøknader: List<UUID>,
    val utbetalingsdager: List<Map<String, Any?>>?,
    private val json: String,
) : Vedtaksperiodemelding {
    override fun fødselsnummer() = fødselsnummer

    override fun vedtaksperiodeId() = vedtaksperiodeId

    override fun toJson() = json

    override fun behandle(
        kommandostarter: Kommandostarter,
        sessionContext: SessionContext,
    ) {
        kommandostarter { godkjenningsbehov(data(), sessionContext) }
    }

    fun data(): GodkjenningsbehovData =
        GodkjenningsbehovData(
            id = id,
            fødselsnummer = fødselsnummer,
            organisasjonsnummer = organisasjonsnummer,
            yrkesaktivitetstype = yrkesaktivitetstype,
            vedtaksperiodeId = vedtaksperiodeId,
            spleisBehandlinger = spleisBehandlinger,
            utbetalingId = utbetalingId,
            spleisBehandlingId = spleisBehandlingId,
            vilkårsgrunnlagId = vilkårsgrunnlagId,
            forsikringsvurderingId = forsikringsvurderingId,
            tags = tags,
            grunnlagForLøpendeVilkårId = grunnlagForLøpendeVilkårId,
            periodeFom = periodeFom,
            periodeTom = periodeTom,
            periodetype = periodetype,
            førstegangsbehandling = førstegangsbehandling,
            utbetalingtype = utbetalingtype,
            kanAvvises = kanAvvises,
            inntektskilde = inntektskilde,
            sykepengegrunnlagsfakta = sykepengegrunnlagsfakta,
            orgnummereMedRelevanteArbeidsforhold = orgnummereMedRelevanteArbeidsforhold,
            skjæringstidspunkt = skjæringstidspunkt,
            foreløpigBeregnetSluttPåSykepenger = foreløpigBeregnetSluttPåSykepenger,
            relevanteSøknader = relevanteSøknader,
            json = json,
        )

    companion object {
        fun fraJson(json: String): Godkjenningsbehov {
            val jsonNode = objectMapper.readTree(json)
            val godkjenning = jsonNode["Godkjenning"]
            val yrkesaktivitetstype = jsonNode["yrkesaktivitetstype"].asEnum<Yrkesaktivitetstype>()
            return Godkjenningsbehov(
                id = jsonNode["@id"].asUUID(),
                opprettet = jsonNode["@opprettet"].asLocalDateTime(),
                fødselsnummer = jsonNode["fødselsnummer"].asString(),
                organisasjonsnummer = jsonNode["organisasjonsnummer"].asString(),
                yrkesaktivitetstype = yrkesaktivitetstype,
                vedtaksperiodeId = jsonNode["vedtaksperiodeId"].asUUID(),
                spleisBehandlinger =
                    godkjenning["perioderMedSammeSkjæringstidspunkt"].toList().map { periode ->
                        periode.asSpleisBehandling(
                            skjæringstidspunkt = godkjenning["skjæringstidspunkt"].asLocalDate(),
                        )
                    },
                utbetalingId = jsonNode["utbetalingId"].asUUID(),
                spleisBehandlingId = godkjenning["behandlingId"].asUUID(),
                vilkårsgrunnlagId = godkjenning["vilkårsgrunnlagId"].asUUID(),
                forsikringsvurderingId =
                    godkjenning["forsikringsvurderingId"]
                        ?.takeUnless { it.isNull }
                        ?.takeUnless { it.asString() == "null" } // Serialisert feil én gang, nå et evig kompatibilitetsbehov...
                        ?.asUUID(),
                opptjeningsvurderingId =
                    godkjenning["opptjeningsvurderingId"]
                        ?.takeUnless { it.isNull }
                        ?.asUUID(),
                tags = godkjenning["tags"].toList().map { it.asString() },
                grunnlagForLøpendeVilkårId =
                    godkjenning["grunnlagForLøpendeVilkårId"]
                        ?.takeUnless { it.isNull }
                        ?.asUUID()
                        ?.let(GrunnlagForLøpendeVilkår::Id),
                periodeFom = godkjenning["periodeFom"].asLocalDate(),
                periodeTom = godkjenning["periodeTom"].asLocalDate(),
                periodetype = godkjenning["periodetype"].asEnum<Periodetype>(),
                førstegangsbehandling = godkjenning["førstegangsbehandling"].asBoolean(),
                utbetalingtype = godkjenning["utbetalingtype"].asEnum<Utbetalingtype>(),
                kanAvvises = godkjenning["kanAvvises"].asBoolean(),
                inntektskilde = godkjenning["inntektskilde"].asEnum<Inntektskilde>(),
                orgnummereMedRelevanteArbeidsforhold =
                    godkjenning["orgnummereMedRelevanteArbeidsforhold"]
                        ?.toList()
                        ?.map(JsonNode::asString)
                        .orEmpty(),
                skjæringstidspunkt = godkjenning["skjæringstidspunkt"].asLocalDate(),
                sykepengegrunnlagsfakta =
                    godkjenning["sykepengegrunnlagsfakta"].asSykepengegrunnlagsfakta(yrkesaktivitetstype),
                foreløpigBeregnetSluttPåSykepenger = godkjenning["foreløpigBeregnetSluttPåSykepenger"].asLocalDate(),
                relevanteSøknader = godkjenning["relevanteSøknader"].toList().map { it.asUUID() },
                utbetalingsdager =
                    godkjenning["utbetalingsdager"]
                        ?.takeUnless { it.isNull }
                        ?.let { objectMapper.convertValue(it, object : TypeReference<List<Map<String, Any?>>>() {}) },
                json = json,
            )
        }

        private fun JsonNode.asSpleisBehandling(skjæringstidspunkt: LocalDate): SpleisBehandling =
            SpleisBehandling(
                vedtaksperiodeId = this["vedtaksperiodeId"].asUUID(),
                spleisBehandlingId = this["behandlingId"].asUUID(),
                fom = this["fom"].asLocalDate(),
                tom = this["tom"].asLocalDate(),
                skjæringstidspunkt = skjæringstidspunkt,
                yrkesaktivitet =
                    this["yrkesaktivitet"]?.let { ya ->
                        SpleisBehandling.Yrkesaktivitet(
                            yrkesaktivitetstype = ya["yrkesaktivitetstype"].asString(),
                            organisasjonsnummer = ya["organisasjonsnummer"]?.asString(),
                        )
                    },
            )

        private fun JsonNode.asSykepengegrunnlagsfakta(yrkesaktivitetstype: Yrkesaktivitetstype): Sykepengegrunnlagsfakta =
            if (yrkesaktivitetstype == Yrkesaktivitetstype.SELVSTENDIG) {
                when (val fastsatt = this["fastsatt"].asString()) {
                    "EtterHovedregel" -> {
                        check(this["arbeidsgivere"] == null || this["arbeidsgivere"].isEmpty) {
                            "Selvstendig næringsdrivende har arbeidsgiver(e)"
                        }
                        Sykepengegrunnlagsfakta.Spleis.SelvstendigNæringsdrivende(
                            seksG = this["6G"].asDouble(),
                            sykepengegrunnlag = this["sykepengegrunnlag"].asBigDecimal(),
                            selvstendig = this["selvstendig"].tilSelvstendig(),
                        )
                    }

                    else -> {
                        error("Ugyldig verdi for fastsatt for selvstendig næringsdrivende: \"$fastsatt\"")
                    }
                }
            } else {
                when (val fastsatt = this["fastsatt"].asString()) {
                    "IInfotrygd" -> {
                        Sykepengegrunnlagsfakta.Infotrygd(
                            this["sykepengegrunnlag"].asBigDecimal(),
                        )
                    }

                    "EtterSkjønn" -> {
                        Sykepengegrunnlagsfakta.Spleis.Arbeidstaker.EtterSkjønn(
                            seksG = this["6G"].asDouble(),
                            arbeidsgivere =
                                this["arbeidsgivere"].toList().map { arbeidsgiver ->
                                    Sykepengegrunnlagsfakta.Spleis.Arbeidsgiver.EtterSkjønn(
                                        organisasjonsnummer = arbeidsgiver["arbeidsgiver"].asString(),
                                        omregnetÅrsinntekt = arbeidsgiver["omregnetÅrsinntekt"].asDouble(),
                                        skjønnsfastsatt = arbeidsgiver["skjønnsfastsatt"].asDouble(),
                                        inntektskilde = arbeidsgiver["inntektskilde"].asInntektskilde(),
                                    )
                                },
                            sykepengegrunnlag = this["sykepengegrunnlag"].asBigDecimal(),
                        )
                    }

                    "EtterHovedregel" -> {
                        Sykepengegrunnlagsfakta.Spleis.Arbeidstaker.EtterHovedregel(
                            seksG = this["6G"].asDouble(),
                            sykepengegrunnlag = this["sykepengegrunnlag"].asBigDecimal(),
                            arbeidsgivere =
                                this["arbeidsgivere"].toList().map { arbeidsgiver ->
                                    Sykepengegrunnlagsfakta.Spleis.Arbeidsgiver.EtterHovedregel(
                                        organisasjonsnummer = arbeidsgiver["arbeidsgiver"].asString(),
                                        omregnetÅrsinntekt = arbeidsgiver["omregnetÅrsinntekt"].asDouble(),
                                        inntektskilde = arbeidsgiver["inntektskilde"].asInntektskilde(),
                                    )
                                },
                        )
                    }

                    else -> {
                        error("Ukjent verdi for fastsatt: \"$fastsatt\"")
                    }
                }
            }

        private fun JsonNode.tilSelvstendig(): Sykepengegrunnlagsfakta.Spleis.SelvstendigNæringsdrivende.Selvstendig =
            Sykepengegrunnlagsfakta.Spleis.SelvstendigNæringsdrivende.Selvstendig(
                beregningsgrunnlag = this["beregningsgrunnlag"].asBigDecimal(),
                pensjonsgivendeInntekter =
                    this["pensjonsgivendeInntekter"].toList().map { inntekt ->
                        Sykepengegrunnlagsfakta.Spleis.SelvstendigNæringsdrivende.Selvstendig.PensjonsgivendeInntekt(
                            årstall = inntekt["årstall"].asInt(),
                            beløp = inntekt["beløp"].asBigDecimal(),
                        )
                    },
            )

        private fun JsonNode.asInntektskilde(): Sykepengegrunnlagsfakta.Spleis.Arbeidsgiver.Inntektskilde =
            when (val inntektskilde = asString()) {
                "Arbeidsgiver" -> Sykepengegrunnlagsfakta.Spleis.Arbeidsgiver.Inntektskilde.Arbeidsgiver
                "AOrdningen" -> Sykepengegrunnlagsfakta.Spleis.Arbeidsgiver.Inntektskilde.AOrdningen
                "Saksbehandler" -> Sykepengegrunnlagsfakta.Spleis.Arbeidsgiver.Inntektskilde.Saksbehandler
                "Sigrun" -> Sykepengegrunnlagsfakta.Spleis.Arbeidsgiver.Inntektskilde.Sigrun
                else -> error("Ukjent verdi for inntektskilde: \"$inntektskilde\"")
            }
    }

    sealed interface Sykepengegrunnlagsfakta {
        val sykepengegrunnlag: BigDecimal

        data class Infotrygd(
            override val sykepengegrunnlag: BigDecimal,
        ) : Sykepengegrunnlagsfakta

        sealed class Spleis : Sykepengegrunnlagsfakta {
            abstract val seksG: Double

            sealed class Arbeidstaker : Spleis() {
                abstract val arbeidsgivere: List<Arbeidsgiver>

                data class EtterSkjønn(
                    override val seksG: Double,
                    override val arbeidsgivere: List<Arbeidsgiver.EtterSkjønn>,
                    override val sykepengegrunnlag: BigDecimal,
                ) : Arbeidstaker()

                data class EtterHovedregel(
                    override val seksG: Double,
                    override val arbeidsgivere: List<Arbeidsgiver.EtterHovedregel>,
                    override val sykepengegrunnlag: BigDecimal,
                ) : Arbeidstaker()
            }

            data class SelvstendigNæringsdrivende(
                override val sykepengegrunnlag: BigDecimal,
                override val seksG: Double,
                val selvstendig: Selvstendig,
            ) : Spleis() {
                data class Selvstendig(
                    val beregningsgrunnlag: BigDecimal,
                    val pensjonsgivendeInntekter: List<PensjonsgivendeInntekt>,
                ) {
                    data class PensjonsgivendeInntekt(
                        val årstall: Int,
                        val beløp: BigDecimal,
                    )
                }
            }

            sealed interface Arbeidsgiver {
                val organisasjonsnummer: String
                val omregnetÅrsinntekt: Double
                val inntektskilde: Inntektskilde

                data class EtterSkjønn(
                    override val organisasjonsnummer: String,
                    override val omregnetÅrsinntekt: Double,
                    override val inntektskilde: Inntektskilde,
                    val skjønnsfastsatt: Double,
                ) : Arbeidsgiver

                data class EtterHovedregel(
                    override val organisasjonsnummer: String,
                    override val omregnetÅrsinntekt: Double,
                    override val inntektskilde: Inntektskilde,
                ) : Arbeidsgiver

                enum class Inntektskilde {
                    Arbeidsgiver,
                    AOrdningen,
                    Saksbehandler,
                    Sigrun,
                }
            }
        }
    }
}

internal class GodkjenningsbehovCommand(
    godkjenningsbehovData: GodkjenningsbehovData,
    utbetaling: Utbetaling,
    automatisering: Automatisering,
    oppgaveService: OppgaveService,
    godkjenningMediator: GodkjenningMediator,
    forsikringsvurderingHenter: ForsikringsvurderingHenter,
) : MacroCommand() {
    private val identitetsnummer = Identitetsnummer.fraString(godkjenningsbehovData.fødselsnummer)
    private val vedtaksperiodeId = VedtaksperiodeId(godkjenningsbehovData.vedtaksperiodeId)
    val spleisBehandlingId = SpleisBehandlingId(godkjenningsbehovData.spleisBehandlingId)
    val utbetalingId = UtbetalingId(godkjenningsbehovData.utbetalingId)
    override val commands: List<Command> =
        listOf(
            ForberedBehandlingAvGodkjenningsbehov(
                godkjenningsbehovData = godkjenningsbehovData,
            ),
            VurderVidereBehandlingAvGodkjenningsbehov(
                godkjenningsbehovData = godkjenningsbehovData,
                fødselsnummer = godkjenningsbehovData.fødselsnummer,
            ),
            OpprettKoblingTilHendelseCommand(
                godkjenningsbehovData = godkjenningsbehovData,
            ),
            AvbrytContextCommand(
                vedtaksperiodeId = vedtaksperiodeId,
            ),
            VurderBehovForAvviksvurdering(
                fødselsnummer = godkjenningsbehovData.fødselsnummer,
                skjæringstidspunkt = godkjenningsbehovData.skjæringstidspunkt,
                sykepengegrunnlagsfakta = godkjenningsbehovData.sykepengegrunnlagsfakta,
                vilkårsgrunnlagId = godkjenningsbehovData.vilkårsgrunnlagId,
                yrkesaktivitetstype = godkjenningsbehovData.yrkesaktivitetstype,
                organisasjonsnummer = godkjenningsbehovData.organisasjonsnummer,
                vedtaksperiodeId = vedtaksperiodeId,
                spleisBehandlingId = spleisBehandlingId,
            ),
            VurderGrunnlagForLøpendeVilkår(
                fødselsnummer = godkjenningsbehovData.fødselsnummer,
                grunnlagForLøpendeVilkårId = godkjenningsbehovData.grunnlagForLøpendeVilkårId,
                spleisBehandlingId = spleisBehandlingId,
            ),
            PersisterVedtaksperiodetypeCommand(
                vedtaksperiodeId = godkjenningsbehovData.vedtaksperiodeId,
                vedtaksperiodetype = godkjenningsbehovData.periodetype,
                inntektskilde = godkjenningsbehovData.inntektskilde,
            ),
            OpprettKoblingTilUtbetalingCommand(
                vedtaksperiodeId = vedtaksperiodeId,
                utbetalingId = utbetalingId,
            ),
            ForberedVisningCommand(
                fødselsnummer = godkjenningsbehovData.fødselsnummer,
                organisasjonsnummer = godkjenningsbehovData.organisasjonsnummer,
                arbeidsgiverIdentifikatorer = (godkjenningsbehovData.orgnummereMedRelevanteArbeidsforhold + godkjenningsbehovData.organisasjonsnummer).toSet(),
            ),
            KontrollerEgenAnsattstatus(
                fødselsnummer = godkjenningsbehovData.fødselsnummer,
            ),
            VurderVergemålOgFullmakt(
                identitetsnummer = identitetsnummer,
                spleisBehandlingId = spleisBehandlingId,
            ),
            VurderEnhetUtland(
                identitetsnummer = identitetsnummer,
                spleisBehandlingId = spleisBehandlingId,
            ),
            VurderÅpenGosysoppgave(
                vedtaksperiodeId = godkjenningsbehovData.vedtaksperiodeId,
                harTildeltOppgave = false,
                oppgaveService = oppgaveService,
                skjæringstidspunkt = godkjenningsbehovData.skjæringstidspunkt,
                spleisBehandlingId = spleisBehandlingId,
            ),
            VurderVurderingsmomenter(
                periode = Periode(godkjenningsbehovData.periodeFom, godkjenningsbehovData.periodeTom),
                organisasjonsnummer = godkjenningsbehovData.organisasjonsnummer,
                yrkesaktivitetstype = godkjenningsbehovData.yrkesaktivitetstype,
                førstegangsbehandling = godkjenningsbehovData.førstegangsbehandling,
                utbetaling = utbetaling,
                sykepengegrunnlagsfakta = godkjenningsbehovData.sykepengegrunnlagsfakta,
                spleisVedtaksperioder = godkjenningsbehovData.spleisBehandlinger,
                spleisBehandlingId = spleisBehandlingId,
            ),
            VurderAutomatiskAvvisning(
                godkjenningsbehov = godkjenningsbehovData,
            ),
            VurderBehovForTotrinnskontroll(
                fødselsnummer = identitetsnummer.value,
                oppgaveService = oppgaveService,
                spleisBehandlingId = spleisBehandlingId,
            ),
            VurderAutomatiskInnvilgelse(
                automatisering = automatisering,
                godkjenningMediator = godkjenningMediator,
                utbetaling = utbetaling,
                godkjenningsbehov = godkjenningsbehovData,
                oppgaveService = oppgaveService,
                spleisBehandlingId = spleisBehandlingId,
            ),
            OpprettSaksbehandleroppgave(
                behovData = godkjenningsbehovData,
                oppgaveService = oppgaveService,
                automatisering = automatisering,
                utbetalingtype = godkjenningsbehovData.utbetalingtype,
                utbetaling = utbetaling,
                forsikringsvurderingHenter = forsikringsvurderingHenter,
            ),
            PersisterInntektCommand(
                fødselsnummer = godkjenningsbehovData.fødselsnummer,
                skjæringstidspunkt = godkjenningsbehovData.skjæringstidspunkt,
            ),
        )
}

private class ForberedVisningCommand(
    fødselsnummer: String,
    organisasjonsnummer: String,
    arbeidsgiverIdentifikatorer: Set<String>,
) : MacroCommand() {
    override val commands: List<Command> =
        listOf(
            OppdaterPersonCommand(
                fødselsnummer = fødselsnummer,
            ),
            OpprettEllerOppdaterInntektskilder(
                fødselsnummer = fødselsnummer,
                identifikatorer = arbeidsgiverIdentifikatorer,
            ),
            OpprettEllerOppdaterArbeidsforhold(
                fødselsnummer = fødselsnummer,
                organisasjonsnummer = organisasjonsnummer,
            ),
        )
}
