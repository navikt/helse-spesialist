package no.nav.helse.spesialist.application.testfixtures

import no.nav.helse.modell.person.vedtaksperiode.SpleisBehandling
import no.nav.helse.modell.utbetaling.Utbetalingtype
import no.nav.helse.modell.vedtaksperiode.Godkjenningsbehov
import no.nav.helse.modell.vedtaksperiode.Inntektskilde
import no.nav.helse.modell.vedtaksperiode.Periodetype
import no.nav.helse.spesialist.domain.Behandling
import no.nav.helse.spesialist.domain.GrunnlagForLøpendeVilkår
import no.nav.helse.spesialist.domain.Vedtaksperiode
import java.math.BigDecimal
import java.time.LocalDateTime
import java.util.UUID

fun lagGodkjenningsbehov(
    behandling: Behandling,
    vedtaksperiode: Vedtaksperiode,
    grunnlagForLøpendeVilkårId: GrunnlagForLøpendeVilkår.Id? = null,
    medbehandlinger: List<Behandling> = emptyList(),
    opprettet: LocalDateTime = LocalDateTime.now(),
): Godkjenningsbehov =
    Godkjenningsbehov(
        id = UUID.randomUUID(),
        opprettet = opprettet,
        fødselsnummer = vedtaksperiode.identitetsnummer.value,
        organisasjonsnummer = vedtaksperiode.organisasjonsnummer,
        yrkesaktivitetstype = behandling.yrkesaktivitetstype,
        vedtaksperiodeId = vedtaksperiode.id.value,
        spleisBehandlinger =
            medbehandlinger.map {
                SpleisBehandling(
                    vedtaksperiodeId = it.vedtaksperiodeId.value,
                    spleisBehandlingId = it.spleisBehandlingId!!.value,
                    fom = it.fom,
                    tom = it.tom,
                    skjæringstidspunkt = it.skjæringstidspunkt,
                )
            },
        utbetalingId = behandling.utbetalingId?.value!!,
        spleisBehandlingId = behandling.spleisBehandlingId!!.value,
        vilkårsgrunnlagId = UUID.randomUUID(),
        forsikringsvurderingId = null,
        opptjeningsvurderingId = null,
        tags = behandling.tags.toList(),
        grunnlagForLøpendeVilkårId = grunnlagForLøpendeVilkårId,
        periodeFom = behandling.fom,
        periodeTom = behandling.tom,
        periodetype = Periodetype.FØRSTEGANGSBEHANDLING,
        førstegangsbehandling = true,
        utbetalingtype = Utbetalingtype.UTBETALING,
        kanAvvises = true,
        inntektskilde = Inntektskilde.EN_ARBEIDSGIVER,
        orgnummereMedRelevanteArbeidsforhold = emptyList(),
        skjæringstidspunkt = behandling.skjæringstidspunkt,
        sykepengegrunnlagsfakta =
            Godkjenningsbehov.Sykepengegrunnlagsfakta.Spleis.Arbeidstaker.EtterHovedregel(
                seksG = 6 * 118620.0,
                arbeidsgivere =
                    listOf(
                        Godkjenningsbehov.Sykepengegrunnlagsfakta.Spleis.Arbeidsgiver.EtterHovedregel(
                            organisasjonsnummer = vedtaksperiode.organisasjonsnummer,
                            inntektskilde = Godkjenningsbehov.Sykepengegrunnlagsfakta.Spleis.Arbeidsgiver.Inntektskilde.Arbeidsgiver,
                            omregnetÅrsinntekt = 700_000.0,
                        ),
                    ),
                sykepengegrunnlag = BigDecimal("700000.0"),
            ),
        foreløpigBeregnetSluttPåSykepenger = behandling.fom.plusYears(1),
        relevanteSøknader = listOf(UUID.randomUUID()),
        utbetalingsdager = listOf(mapOf("utbetaling" to "medFriStruktur")),
        json = "{}",
    )
