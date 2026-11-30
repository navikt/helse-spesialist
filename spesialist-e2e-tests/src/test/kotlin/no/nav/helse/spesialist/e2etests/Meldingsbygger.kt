package no.nav.helse.spesialist.e2etests

import com.github.navikt.tbd_libs.rapids_and_rivers.JsonMessage
import no.nav.helse.modell.utbetaling.Utbetalingtype
import no.nav.helse.modell.vedtaksperiode.Inntektskilde
import no.nav.helse.modell.vedtaksperiode.Periodetype
import no.nav.helse.modell.vedtaksperiode.Yrkesaktivitetstype
import no.nav.helse.spesialist.domain.GrunnlagForLøpendeVilkår
import no.nav.helse.spesialist.domain.SpleisBehandlingId
import no.nav.helse.spesialist.e2etests.context.Arbeidsgiver
import no.nav.helse.spesialist.e2etests.context.Person
import no.nav.helse.spesialist.e2etests.context.Sykepengegrunnlagsfakta
import no.nav.helse.spesialist.e2etests.context.Sykepengegrunnlagsfakta.SkjønnsfastsattArbeidsgiver
import no.nav.helse.spesialist.e2etests.context.Vedtaksperiode
import no.nav.helse.spesialist.kafka.testfixtures.Testmeldingfabrikk
import java.math.BigDecimal
import java.time.LocalDate
import java.time.LocalDateTime
import java.util.UUID

object Meldingsbygger {
    fun byggSendSøknadNav(
        person: Person,
        arbeidsgiver: Arbeidsgiver,
    ) = Testmeldingfabrikk.lagSøknadSendt(
        organisasjonsnummer = arbeidsgiver.organisasjonsnummer,
        aktørId = person.aktørId,
        fødselsnummer = person.fødselsnummer,
    )

    fun byggBehandlingOpprettet(
        vedtaksperiode: Vedtaksperiode,
        person: Person,
        arbeidsgiver: Arbeidsgiver,
    ) = Testmeldingfabrikk.lagBehandlingOpprettet(
        aktørId = person.aktørId,
        fødselsnummer = person.fødselsnummer,
        organisasjonsnummer = arbeidsgiver.organisasjonsnummer,
        vedtaksperiodeId = vedtaksperiode.vedtaksperiodeId,
        spleisBehandlingId = vedtaksperiode.spleisBehandlingIdForÅByggeMelding("behandling_opprettet"),
        fom = vedtaksperiode.fom,
        tom = vedtaksperiode.tom,
    )

    fun byggBehandlingLukket(
        person: Person,
        vedtaksperiode: Vedtaksperiode,
    ) = Testmeldingfabrikk.lagBehandlingLukket(
        fødselsnummer = person.fødselsnummer,
        vedtaksperiodeId = vedtaksperiode.vedtaksperiodeId,
        spleisBehandlingId = vedtaksperiode.spleisBehandlingIdForÅByggeMelding("behandling_opprettet"),
        id = UUID.randomUUID(),
    )

    fun byggVedtaksperiodeNyUtbetaling(
        vedtaksperiode: Vedtaksperiode,
        person: Person,
        arbeidsgiver: Arbeidsgiver,
    ) = Testmeldingfabrikk.lagVedtaksperiodeNyUtbetaling(
        fødselsnummer = person.fødselsnummer,
        aktørId = person.aktørId,
        organisasjonsnummer = arbeidsgiver.organisasjonsnummer,
        vedtaksperiodeId = vedtaksperiode.vedtaksperiodeId,
        utbetalingId = vedtaksperiode.utbetalingIdForÅByggeMelding("vedtaksperiode_ny_utbetaling"),
    )

    fun byggVedtaksperiodeEndret(
        vedtaksperiode: Vedtaksperiode,
        person: Person,
        forrigeTilstand: String,
        gjeldendeTilstand: String,
    ) = Testmeldingfabrikk.lagVedtaksperiodeEndret(
        fødselsnummer = person.fødselsnummer,
        aktørId = person.aktørId,
        vedtaksperiodeId = vedtaksperiode.vedtaksperiodeId,
        forrigeTilstand = forrigeTilstand,
        gjeldendeTilstand = gjeldendeTilstand,
        spleisBehandlingId = SpleisBehandlingId(vedtaksperiode.spleisBehandlingId!!),
    )

    fun byggVedtaksperiodeForkastet(
        vedtaksperiode: Vedtaksperiode,
        person: Person,
    ) = Testmeldingfabrikk.lagVedtaksperiodeForkastet(
        fødselsnummer = person.fødselsnummer,
        aktørId = person.aktørId,
        vedtaksperiodeId = vedtaksperiode.vedtaksperiodeId,
    )

    fun byggGodkjenningsbehov(
        person: Person,
        arbeidsgiver: Arbeidsgiver,
        vilkårsgrunnlagId: UUID,
        vedtaksperiode: Vedtaksperiode,
        sykepengegrunnlagsfakta: Sykepengegrunnlagsfakta =
            Sykepengegrunnlagsfakta(
                fastsatt = Sykepengegrunnlagsfakta.FastsattType.EtterHovedregel,
                arbeidsgivere =
                    listOf(
                        Sykepengegrunnlagsfakta.Arbeidsgiver(
                            organisasjonsnummer = arbeidsgiver.organisasjonsnummer,
                            omregnetÅrsinntekt = 123456.7,
                        ),
                    ),
            ),
        tags: List<String> = listOf("Innvilget"),
        kanAvvises: Boolean = true,
        orgnummereMedRelevanteArbeidsforhold: List<String> = emptyList(),
        perioderMedSammeSkjæringstidspunkt: List<Vedtaksperiode>? = null,
        periodetype: Periodetype = Periodetype.FØRSTEGANGSBEHANDLING,
        yrkesaktivitetstype: Yrkesaktivitetstype = Yrkesaktivitetstype.ARBEIDSTAKER,
        inntektskilde: Inntektskilde = Inntektskilde.EN_ARBEIDSGIVER,
        utbetalingtype: Utbetalingtype = Utbetalingtype.UTBETALING,
        maksdato: LocalDate = LocalDate.of(2018, 12, 1),
        grunnlagForLøpendeVilkårId: GrunnlagForLøpendeVilkår.Id? = null,
    ): String {
        val meldingsnavn = "Godkjenningsbehov"
        return Testmeldingfabrikk.lagGodkjenningsbehov(
            aktørId = person.aktørId,
            fødselsnummer = person.fødselsnummer,
            vedtaksperiodeId = vedtaksperiode.vedtaksperiodeId,
            utbetalingId = vedtaksperiode.utbetalingIdForÅByggeMelding(meldingsnavn),
            organisasjonsnummer = arbeidsgiver.organisasjonsnummer,
            periodeFom = vedtaksperiode.fom,
            periodeTom = vedtaksperiode.tom,
            skjæringstidspunkt = vedtaksperiode.skjæringstidspunkt,
            periodetype = periodetype,
            førstegangsbehandling = periodetype == Periodetype.FØRSTEGANGSBEHANDLING,
            yrkesaktivitetstype = yrkesaktivitetstype,
            utbetalingtype = utbetalingtype,
            inntektskilde = inntektskilde,
            orgnummereMedRelevanteArbeidsforhold = orgnummereMedRelevanteArbeidsforhold,
            kanAvvises = kanAvvises,
            spleisBehandlingId = vedtaksperiode.spleisBehandlingIdForÅByggeMelding(meldingsnavn),
            vilkårsgrunnlagId = vilkårsgrunnlagId,
            tags = tags,
            foreløpigBeregnetSluttPåSykepenger = maksdato,
            grunnlagForLøpendeVilkårId = grunnlagForLøpendeVilkårId,
            perioderMedSammeSkjæringstidspunkt =
                (perioderMedSammeSkjæringstidspunkt ?: listOf(vedtaksperiode)).map { periode ->
                    mapOf(
                        "fom" to periode.fom,
                        "tom" to periode.tom,
                        "vedtaksperiodeId" to periode.vedtaksperiodeId,
                        "behandlingId" to periode.spleisBehandlingIdForÅByggeMelding(meldingsnavn),
                    )
                },
            sykepengegrunnlagsfakta =
                if (yrkesaktivitetstype == Yrkesaktivitetstype.SELVSTENDIG) {
                    Testmeldingfabrikk.godkjenningsbehovSelvstendigNæringsdrivende(
                        sykepengegrunnlag = sykepengegrunnlagsfakta.arbeidsgivere.sumOf { it.omregnetÅrsinntekt }.toBigDecimal(),
                        seksG = BigDecimal("666666.66"),
                        beregningsgrunnlag = sykepengegrunnlagsfakta.arbeidsgivere.sumOf { it.omregnetÅrsinntekt }.toBigDecimal(),
                        pensjonsgivendeInntekter = emptyList(),
                    )
                } else {
                    when (sykepengegrunnlagsfakta.fastsatt) {
                        Sykepengegrunnlagsfakta.FastsattType.EtterHovedregel -> {
                            Testmeldingfabrikk.godkjenningsbehovFastsattEtterHovedregel(
                                sykepengegrunnlag = sykepengegrunnlagsfakta.arbeidsgivere.sumOf { it.omregnetÅrsinntekt }.toBigDecimal(),
                                arbeidsgivere =
                                    sykepengegrunnlagsfakta.arbeidsgivere.map {
                                        buildMap {
                                            put("arbeidsgiver", it.organisasjonsnummer)
                                            put("omregnetÅrsinntekt", it.omregnetÅrsinntekt)
                                            put("inntektskilde", it.inntektskilde)
                                        }
                                    },
                            )
                        }

                        Sykepengegrunnlagsfakta.FastsattType.EtterSkjønn -> {
                            Testmeldingfabrikk.godkjenningsbehovFastsattEtterSkjønn(
                                sykepengegrunnlag = sykepengegrunnlagsfakta.arbeidsgivere.sumOf { it.omregnetÅrsinntekt }.toBigDecimal(),
                                arbeidsgivere =
                                    sykepengegrunnlagsfakta.arbeidsgivere.map {
                                        buildMap {
                                            put("arbeidsgiver", it.organisasjonsnummer)
                                            put("omregnetÅrsinntekt", it.omregnetÅrsinntekt)
                                            put("inntektskilde", it.inntektskilde)
                                            if (it is SkjønnsfastsattArbeidsgiver) put("skjønnsfastsatt", it.skjønnsfastsatt)
                                        }
                                    },
                            )
                        }
                    }
                },
        )
    }

    fun byggGosysOppgaveEndret(person: Person) = Testmeldingfabrikk.lagGosysOppgaveEndret(fødselsnummer = person.fødselsnummer)

    fun byggStansAutomatiskBehandling(
        person: Person,
        årsaker: List<String> = listOf("MEDISINSK_VILKAR"),
    ) = Testmeldingfabrikk.lagStansAutomatiskBehandling(
        fødselsnummer = person.fødselsnummer,
        årsaker = årsaker,
    )

    fun byggAktivitetsloggNyAktivitetMedVarsler(
        varselkoder: List<String>,
        person: Person,
        arbeidsgiver: Arbeidsgiver,
        vedtaksperiode: Vedtaksperiode,
    ) = Testmeldingfabrikk.lagAktivitetsloggNyAktivitet(
        id = UUID.randomUUID(),
        aktørId = person.aktørId,
        fødselsnummer = person.fødselsnummer,
        organisasjonsnummer = arbeidsgiver.organisasjonsnummer,
        vedtaksperiodeId = vedtaksperiode.vedtaksperiodeId,
        varselkoder = varselkoder,
    )

    fun byggUtbetalingEndret(
        vedtaksperiode: Vedtaksperiode,
        person: Person,
        arbeidsgiver: Arbeidsgiver,
        forrigeStatus: String,
        gjeldendeStatus: String,
        utbetalingtype: Utbetalingtype = Utbetalingtype.UTBETALING,
        arbeidsgiverbeløp: Int = 20000,
        personbeløp: Int = 0,
    ) = Testmeldingfabrikk.lagUtbetalingEndret(
        aktørId = person.aktørId,
        fødselsnummer = person.fødselsnummer,
        organisasjonsnummer = arbeidsgiver.organisasjonsnummer,
        utbetalingId = vedtaksperiode.utbetalingIdForÅByggeMelding("utbetaling_endret"),
        type = utbetalingtype.name,
        forrigeStatus = enumValueOf(forrigeStatus),
        gjeldendeStatus = enumValueOf(gjeldendeStatus),
        arbeidsgiverbeløp = arbeidsgiverbeløp,
        personbeløp = personbeløp,
        opprettet = LocalDateTime.now(),
        id = UUID.randomUUID(),
    )

    fun byggAvsluttetMedVedtak(
        person: Person,
        arbeidsgiver: Arbeidsgiver,
        vedtaksperiode: Vedtaksperiode,
        yrkesaktivitetstype: String = "ARBEIDSTAKER",
    ) = Testmeldingfabrikk.lagAvsluttetMedVedtak(
        aktørId = person.aktørId,
        fødselsnummer = person.fødselsnummer,
        organisasjonsnummer = arbeidsgiver.organisasjonsnummer,
        vedtaksperiodeId = vedtaksperiode.vedtaksperiodeId,
        spleisBehandlingId = vedtaksperiode.spleisBehandlingIdForÅByggeMelding("avsluttet_med_vedtak"),
        utbetalingId = vedtaksperiode.utbetalingIdForÅByggeMelding("avsluttet_med_vedtak"),
        fom = vedtaksperiode.fom,
        tom = vedtaksperiode.tom,
        skjæringstidspunkt = vedtaksperiode.skjæringstidspunkt,
        yrkesaktivitetstype = yrkesaktivitetstype,
        sykepengegrunnlagsfakta =
            if (yrkesaktivitetstype == Yrkesaktivitetstype.SELVSTENDIG.name) {
                Testmeldingfabrikk.avsluttetMedVedtakFastsattEtterHovedregelSelvstendig(
                    sykepengegrunnlag = vedtaksperiode.sykepengegrunnlagsfakta.arbeidsgivere.sumOf { it.omregnetÅrsinntekt },
                    beregningsgrunnlag =
                        vedtaksperiode.sykepengegrunnlagsfakta.arbeidsgivere
                            .sumOf { it.omregnetÅrsinntekt }
                            .toBigDecimal(),
                )
            } else {
                when (vedtaksperiode.sykepengegrunnlagsfakta.fastsatt) {
                    Sykepengegrunnlagsfakta.FastsattType.EtterHovedregel -> {
                        Testmeldingfabrikk.avsluttetMedVedtakFastsattEtterHovedregel(
                            organisasjonsnummer = arbeidsgiver.organisasjonsnummer,
                            omregnetÅrsinntektTotalt = 600000.0,
                            innrapportertÅrsinntekt = 600000.0,
                            avviksprosent = 0.0,
                            sykepengegrunnlag = vedtaksperiode.sykepengegrunnlagsfakta.arbeidsgivere.sumOf { it.omregnetÅrsinntekt },
                            arbeidsgivere =
                                vedtaksperiode.sykepengegrunnlagsfakta.arbeidsgivere.map {
                                    buildMap {
                                        put("arbeidsgiver", it.organisasjonsnummer)
                                        put("omregnetÅrsinntekt", it.omregnetÅrsinntekt)
                                        put("inntektskilde", it.inntektskilde)
                                    }
                                },
                        )
                    }

                    Sykepengegrunnlagsfakta.FastsattType.EtterSkjønn -> {
                        Testmeldingfabrikk.avsluttetMedVedtakFastsattEtterSkjønn(
                            organisasjonsnummer = arbeidsgiver.organisasjonsnummer,
                            omregnetÅrsinntektTotalt = 600000.0,
                            innrapportertÅrsinntekt = 600000.0,
                            avviksprosent = 0.0,
                            skjønnsfastsatt = vedtaksperiode.sykepengegrunnlagsfakta.arbeidsgivere.sumOf { it.omregnetÅrsinntekt },
                            sykepengegrunnlag = vedtaksperiode.sykepengegrunnlagsfakta.arbeidsgivere.sumOf { it.omregnetÅrsinntekt },
                            arbeidsgivere =
                                vedtaksperiode.sykepengegrunnlagsfakta.arbeidsgivere.map {
                                    buildMap {
                                        put("arbeidsgiver", it.organisasjonsnummer)
                                        put("omregnetÅrsinntekt", it.omregnetÅrsinntekt)
                                        put("inntektskilde", it.inntektskilde)
                                        if (it is SkjønnsfastsattArbeidsgiver) put("skjønnsfastsatt", it.skjønnsfastsatt)
                                    }
                                },
                        )
                    }
                }
            },
        id = UUID.randomUUID(),
    )

    fun byggVarselkodeNyDefinisjon(varselkode: String) =
        JsonMessage
            .newMessage(
                mapOf(
                    "@event_name" to "varselkode_ny_definisjon",
                    "@id" to UUID.randomUUID(),
                    "@opprettet" to LocalDateTime.now(),
                    "varselkode" to varselkode,
                    "gjeldende_definisjon" to
                        mapOf(
                            "id" to UUID.randomUUID(),
                            "kode" to varselkode,
                            "tittel" to "En tittel for varselkode=$varselkode",
                            "forklaring" to "En forklaring for varselkode=$varselkode",
                            "handling" to "En handling for varselkode=$varselkode",
                            "avviklet" to false,
                            "opprettet" to LocalDateTime.now(),
                        ),
                ),
            ).toJson()

    fun byggAdressebeskyttelseEndret(person: Person) =
        Testmeldingfabrikk.lagAdressebeskyttelseEndret(
            aktørId = person.aktørId,
            fødselsnummer = person.fødselsnummer,
        )

    fun byggEndretSkjermetinfo(
        person: Person,
        skjermet: Boolean,
    ) = Testmeldingfabrikk.lagEndretSkjermetinfo(
        fødselsnummer = person.fødselsnummer,
        skjermet = skjermet,
        id = UUID.randomUUID(),
    )

    fun byggAvsluttetUtenVedtak(
        vedtaksperiode: Vedtaksperiode,
        person: Person,
        arbeidsgiver: Arbeidsgiver,
        skjæringstidspunkt: LocalDate = vedtaksperiode.skjæringstidspunkt,
    ) = Testmeldingfabrikk.lagAvsluttetUtenVedtak(
        aktørId = person.aktørId,
        fødselsnummer = person.fødselsnummer,
        organisasjonsnummer = arbeidsgiver.organisasjonsnummer,
        vedtaksperiodeId = vedtaksperiode.vedtaksperiodeId,
        spleisBehandlingId = vedtaksperiode.spleisBehandlingIdForÅByggeMelding("avsluttet_uten_vedtak"),
        fom = vedtaksperiode.fom,
        tom = vedtaksperiode.tom,
        skjæringstidspunkt = skjæringstidspunkt,
        id = UUID.randomUUID(),
    )
}
