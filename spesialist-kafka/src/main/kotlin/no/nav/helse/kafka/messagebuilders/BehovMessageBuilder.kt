package no.nav.helse.kafka.messagebuilders

import com.github.navikt.tbd_libs.rapids_and_rivers.JsonMessage
import no.nav.helse.modell.melding.Behov
import java.util.UUID

fun Collection<Behov>.somJsonMessage(
    contextId: UUID,
    fødselsnummer: String,
    hendelseId: UUID,
    sti: List<Int>,
): JsonMessage =
    JsonMessage.newNeed(
        behov = this.map { behov -> behov.behovName() },
        map =
            this.associate {
                it.behovName() to it.detaljer()
            } +
                mapOf(
                    "fødselsnummer" to fødselsnummer,
                    "contextId" to contextId,
                    "hendelseId" to hendelseId,
                    "sti" to sti,
                ),
    )

fun Behov.behovName() =
    when (this) {
        is Behov.Arbeidsforhold -> "Arbeidsforhold"

        is Behov.Arbeidsgiverinformasjon.OrdinærArbeidsgiver -> "Arbeidsgiverinformasjon"

        is Behov.Enhet -> "HentEnhet"

        is Behov.Fullmakt -> "Fullmakt"

        is Behov.InntekterForSykepengegrunnlag -> "InntekterForSykepengegrunnlag"

        is Behov.EgenAnsatt -> "EgenAnsatt"

        is Behov.Arbeidsgiverinformasjon.Enkeltpersonforetak,
        is Behov.Personinfo,
        -> "HentPersoninfoV2"

        is Behov.Risikovurdering -> "Risikovurdering"

        is Behov.Vergemål -> "Vergemål"

        is Behov.ÅpneOppgaver -> "ÅpneOppgaver"

        is Behov.Avviksvurdering -> "Avviksvurdering"

        is Behov.GrunnlagForLøpendeVilkår -> "GrunnlagForLøpendeVilkår"
    }

private fun Behov.detaljer(): Map<String, Any?> =
    when (this) {
        is Behov.EgenAnsatt -> emptyMap()
        is Behov.Enhet -> emptyMap()
        is Behov.Fullmakt -> emptyMap()
        is Behov.Vergemål -> emptyMap()
        is Behov.Arbeidsforhold -> this.detaljer()
        is Behov.Arbeidsgiverinformasjon.OrdinærArbeidsgiver -> this.detaljer()
        is Behov.Arbeidsgiverinformasjon.Enkeltpersonforetak -> this.detaljer()
        is Behov.InntekterForSykepengegrunnlag -> this.detaljer()
        is Behov.Personinfo -> emptyMap()
        is Behov.Risikovurdering -> this.detaljer()
        is Behov.ÅpneOppgaver -> this.detaljer()
        is Behov.Avviksvurdering -> this.detaljer()
        is Behov.GrunnlagForLøpendeVilkår -> mapOf("grunnlagForLøpendeVilkårId" to grunnlagForLøpendeVilkårId.value)
    }

private fun Behov.Avviksvurdering.detaljer(): Map<String, Any> =
    mapOf(
        "organisasjonsnummer" to organisasjonsnummer,
        "vedtaksperiodeId" to vedtaksperiodeId,
        "vilkårsgrunnlagId" to vilkårsgrunnlagId,
        "skjæringstidspunkt" to skjæringstidspunkt,
        "omregnedeÅrsinntekter" to
            omregnedeÅrsinntekter.map {
                mapOf(
                    "organisasjonsnummer" to it.arbeidsgiverreferanse,
                    "beløp" to it.beløp,
                )
            },
    )

private fun Behov.Arbeidsforhold.detaljer(): Map<String, Any> =
    mapOf(
        "fødselsnummer" to fødselsnummer,
        "organisasjonsnummer" to organisasjonsnummer,
    )

private fun Behov.Arbeidsgiverinformasjon.OrdinærArbeidsgiver.detaljer(): Map<String, Any> =
    mapOf(
        "organisasjonsnummer" to this.organisasjonsnumre,
    )

private fun Behov.Arbeidsgiverinformasjon.Enkeltpersonforetak.detaljer(): Map<String, Any> =
    mapOf(
        "ident" to this.identer,
    )

private fun Behov.InntekterForSykepengegrunnlag.detaljer(): Map<String, Any> =
    mapOf(
        "beregningStart" to this.fom.toString(),
        "beregningSlutt" to this.tom.toString(),
    )

private fun Behov.Risikovurdering.detaljer(): Map<String, Any?> =
    mapOf(
        "vedtaksperiodeId" to vedtaksperiodeId,
        "organisasjonsnummer" to organisasjonsnummer,
        "førstegangsbehandling" to førstegangsbehandling,
        "kunRefusjon" to kunRefusjon,
        "inntekt" to inntekt,
        "periode" to periode,
        "skjæringstidspunkt" to skjæringstidspunkt,
        "perioderMedSammeSkjæringstidspunkt" to perioderMedSammeSkjæringstidspunkt,
    )

private fun Behov.ÅpneOppgaver.detaljer(): Map<String, Any> = mapOf("ikkeEldreEnn" to this.ikkeEldreEnn)
