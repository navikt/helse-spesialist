package no.nav.helse.spleis.rest.hentperson

import com.fasterxml.jackson.annotation.JsonSubTypes
import com.fasterxml.jackson.annotation.JsonTypeInfo
import java.math.BigDecimal
import java.time.LocalDate
import java.time.LocalDateTime
import java.util.*

internal enum class Inntektstype {
    EnArbeidsgiver,
}

internal enum class Periodetype {
    Forstegangsbehandling,
    Forlengelse,
    OvergangFraIt,
    Infotrygdforlengelse,
}

internal enum class Sykdomsdagtype {
    Arbeidsdag,
    Arbeidsgiverdag,
    MeldingTilNavDag,
    AvslattMeldingTilNavDag,
    Feriedag,
    ArbeidIkkeGjenopptattDag,
    ForeldetSykedag,
    FriskHelgedag,
    Permisjonsdag,
    Sykedag,
    SykedagNav,
    SykHelgedag,
    Ubestemtdag,
    AndreYtelserForeldrepenger,
    AndreYtelserAap,
    AndreYtelserOmsorgspenger,
    AndreYtelserPleiepenger,
    AndreYtelserSvangerskapspenger,
    AndreYtelserOpplaringspenger,
    AndreYtelserDagpenger,
    SykUtenforEøs,
}

internal enum class UtbetalingsdagType {
    ArbeidsgiverperiodeDag,
    NavDag,
    NavHelgDag,
    Helgedag,
    Arbeidsdag,
    Feriedag,
    AvvistDag,
    UkjentDag,
    ForeldetDag,
    Ventetidsdag,
}

internal enum class Sykdomsdagkildetype {
    Inntektsmelding,
    Soknad,
    Sykmelding,
    Saksbehandler,
    Ukjent,
}

internal enum class Begrunnelse {
    SykepengedagerOppbrukt,
    SykepengedagerOppbruktOver67,
    MinimumInntekt,
    MinimumInntektOver67,
    EgenmeldingUtenforArbeidsgiverperiode,
    AvslattMeldingTilNavDag,
    MeldingTilNavDagUtenforVentetid,
    AndreYtelser,
    MinimumSykdomsgrad,
    EtterDodsdato,
    ManglerMedlemskap,
    ManglerOpptjening,
    Over70,
    Oppholdskrav,
}

internal enum class Periodetilstand {
    TilUtbetaling,
    TilAnnullering,
    AvventerAnnullering,
    Utbetalt,
    Annullert,
    AnnulleringFeilet,
    IngenUtbetaling,
    RevurderingFeilet,
    TilInfotrygd,
    ForberederGodkjenning,
    ManglerInformasjon,
    VenterPaAnnenPeriode,
    UtbetaltVenterPaAnnenPeriode,
    AvventerInntektsopplysninger,
    TilGodkjenning,
}

internal enum class Utbetalingstatus {
    Annullert,
    GodkjentUtenUtbetaling,
    IkkeGodkjent,
    Overfort,
    Ubetalt,
    Utbetalt,
}

internal enum class Utbetalingtype {
    UTBETALING,
    ETTERUTBETALING,
    ANNULLERING,
    REVURDERING,
    FERIEPENGER,
}

internal data class Sykdomsdagkilde(
    val id: UUID,
    val type: Sykdomsdagkildetype,
)

internal data class Utbetalingsinfo(
    val inntekt: Int?,
    val utbetaling: Int?,
    val personbelop: Int?,
    val arbeidsgiverbelop: Int?,
    val refusjonsbelop: Int?,
    val totalGrad: Double?,
)

internal data class Vurdering(
    val godkjent: Boolean,
    val tidsstempel: LocalDateTime,
    val automatisk: Boolean,
    val ident: String,
)

internal data class Utbetalingslinje(
    val fom: LocalDate,
    val tom: LocalDate,
    val dagsats: Int,
    val grad: Int,
)

internal data class Datoperiode(
    val fom: LocalDate,
    val tom: LocalDate,
)

internal data class Oppdrag(
    val fagsystemId: String,
    val tidsstempel: LocalDateTime,
    val simulering: Simulering?,
    val utbetalingslinjer: List<Utbetalingslinje>,
)

internal data class Utbetaling(
    val id: UUID,
    val typeEnum: Utbetalingtype,
    val statusEnum: Utbetalingstatus,
    val arbeidsgiverNettoBelop: Int,
    val personNettoBelop: Int,
    val arbeidsgiverFagsystemId: String,
    val personFagsystemId: String,
    val arbeidsgiveroppdrag: Oppdrag?,
    val personoppdrag: Oppdrag?,
    val vurdering: Vurdering?,
)

internal data class Dag(
    val dato: LocalDate,
    val sykdomsdagtype: Sykdomsdagtype,
    val utbetalingsdagtype: UtbetalingsdagType,
    val kilde: Sykdomsdagkilde,
    val grad: Double?,
    val utbetalingsinfo: Utbetalingsinfo?,
    val begrunnelser: List<Begrunnelse>?,
    val vurderingerAvLøpendeVilkår: List<VurderingAvLøpendeVilkår> = emptyList(),
)

internal data class VurderingAvLøpendeVilkår(
    val vilkår: LøpendeVilkår,
    val vurderingId: UUID,
    val utfall: UtfallAvLøpendeVilkår,
)

internal enum class LøpendeVilkår {
    Oppholdskrav,
}

internal enum class UtfallAvLøpendeVilkår {
    Oppfylt,
    IkkeOppfylt,
}

@JsonTypeInfo(use = JsonTypeInfo.Id.NAME, include = JsonTypeInfo.As.PROPERTY, property = "type")
@JsonSubTypes(
    JsonSubTypes.Type(value = BeregnetPeriode::class, name = "BeregnetPeriode"),
    JsonSubTypes.Type(value = UberegnetPeriode::class, name = "UberegnetPeriode"),
)
internal sealed interface Tidslinjeperiode {
    val behandlingId: UUID
    val kilde: UUID
    val fom: LocalDate
    val tom: LocalDate
    val tidslinje: List<Dag>
    val periodetype: Periodetype
    val hendelser: List<Hendelse>
    val inntektstype: Inntektstype
    val erForkastet: Boolean
    val opprettet: LocalDateTime
    val vedtaksperiodeId: UUID
    val periodetilstand: Periodetilstand
    val skjaeringstidspunkt: LocalDate
    val pensjonsgivendeInntekter: List<PensjonsgivendeInntekt>
}

internal data class UberegnetPeriode(
    override val behandlingId: UUID,
    override val kilde: UUID,
    override val fom: LocalDate,
    override val tom: LocalDate,
    override val tidslinje: List<Dag>,
    override val periodetype: Periodetype,
    override val erForkastet: Boolean,
    override val opprettet: LocalDateTime,
    override val vedtaksperiodeId: UUID,
    override val periodetilstand: Periodetilstand,
    override val skjaeringstidspunkt: LocalDate,
    override val hendelser: List<Hendelse>,
    override val pensjonsgivendeInntekter: List<PensjonsgivendeInntekt>,
    val arbeidsgiverperiode: List<Datoperiode>? = null,
    val ventetid: List<Datoperiode>? = null,
    override val inntektstype: Inntektstype = Inntektstype.EnArbeidsgiver,
) : Tidslinjeperiode

internal data class BeregnetPeriode(
    override val behandlingId: UUID,
    override val kilde: UUID,
    override val fom: LocalDate,
    override val tom: LocalDate,
    override val tidslinje: List<Dag>,
    override val periodetype: Periodetype,
    override val erForkastet: Boolean,
    override val opprettet: LocalDateTime,
    override val vedtaksperiodeId: UUID,
    override val periodetilstand: Periodetilstand,
    override val skjaeringstidspunkt: LocalDate,
    override val hendelser: List<Hendelse>,
    override val pensjonsgivendeInntekter: List<PensjonsgivendeInntekt>,
    val grunnbeløpsjustertGjennomsnitt: BigDecimal?,
    val beregningId: UUID,
    val gjenstaendeSykedager: Int?,
    val forbrukteSykedager: Int?,
    val maksdato: LocalDate,
    val utbetaling: Utbetaling,
    val periodevilkar: Periodevilkar,
    val vilkarsgrunnlagId: UUID?,
    val annulleringskandidater: List<Annulleringskandidat>,
    val graderteAndreYtelserVersjon: UUID?,
    val arbeidsgiverperiode: List<Datoperiode>? = null,
    val ventetid: List<Datoperiode>? = null,
    val grunnlagForLøpendeVilkårId: UUID?,
    override val inntektstype: Inntektstype = Inntektstype.EnArbeidsgiver,
) : Tidslinjeperiode

internal data class Periodevilkar(
    val sykepengedager: Sykepengedager,
    val alder: Alder,
) {
    data class Sykepengedager(
        val skjaeringstidspunkt: LocalDate,
        val maksdato: LocalDate,
        val forbrukteSykedager: Int?,
        val gjenstaendeSykedager: Int?,
        val oppfylt: Boolean,
    )

    data class Alder(
        val alderSisteSykedag: Int,
        val oppfylt: Boolean,
    )
}

internal data class PensjonsgivendeInntekt(
    val inntektsar: Int,
    val arligBelop: Double,
)

internal data class Annulleringskandidat(
    val vedtaksperiodeId: UUID,
    val organisasjonsnummer: String,
    val fom: LocalDate,
    val tom: LocalDate,
)
