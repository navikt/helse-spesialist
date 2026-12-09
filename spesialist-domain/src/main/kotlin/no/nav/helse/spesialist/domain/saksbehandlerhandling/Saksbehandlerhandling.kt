package no.nav.helse.spesialist.domain.saksbehandlerhandling

import no.nav.helse.spesialist.domain.Identitetsnummer
import no.nav.helse.spesialist.domain.SpleisBehandlingId
import no.nav.helse.spesialist.domain.TotrinnsvurderingId
import no.nav.helse.spesialist.domain.VedtaksperiodeId
import no.nav.helse.spesialist.domain.ddd.AggregateRoot
import no.nav.helse.spesialist.domain.ddd.ValueObject
import java.time.Instant
import java.time.LocalDate
import java.util.*

@JvmInline
value class SaksbehandlerhandlingId(
    val value: UUID,
) : ValueObject

class Saksbehandlerhandling private constructor(
    id: SaksbehandlerhandlingId,
    val identitetsnummer: Identitetsnummer,
    val handlingId: UUID,
    val handlingType: HandlingType,
    val saksbehandlerIdent: String,
    val tidspunkt: Instant,
    val totrinnsvurderingId: TotrinnsvurderingId?,
    val skjæringstidspunkt: LocalDate?,
    val behandlingId: SpleisBehandlingId?,
    val vedtaksperiodeId: VedtaksperiodeId?,
) : AggregateRoot<SaksbehandlerhandlingId>(id) {
    fun behandlingHandlingenHørerTil(behandlingerAvVedtaksperioden: List<BehandlingAvVedtaksperiode>): SpleisBehandlingId? {
        if (vedtaksperiodeId == null) return behandlingId
        val aktuelle = behandlingerAvVedtaksperioden.filterNot { it.forkastet }
        // Behandlingene av en vedtaksperiode følger etter hverandre, så den første som ikke var lukket ved tidspunktet,
        // er enten den som var åpen da, eller den første som ble opprettet etterpå.
        val førsteIkkeLukketVedTidspunktet =
            aktuelle
                .filter { it.lukket == null || it.lukket > tidspunkt }
                .minByOrNull { it.lukket ?: Instant.MAX }
        return (førsteIkkeLukketVedTidspunktet ?: aktuelle.maxByOrNull { it.lukket ?: Instant.MIN })?.id
    }

    companion object {
        fun ny(
            id: SaksbehandlerhandlingId,
            identitetsnummer: Identitetsnummer,
            handlingId: UUID,
            handlingType: HandlingType,
            saksbehandlerIdent: String,
            tidspunkt: Instant,
            skjæringstidspunkt: LocalDate?,
            behandlingId: SpleisBehandlingId?,
            vedtaksperiodeId: VedtaksperiodeId?,
            totrinnsvurderingId: TotrinnsvurderingId?,
        ): Saksbehandlerhandling {
            require(behandlingId == null || vedtaksperiodeId == null) {
                "En saksbehandlerhandling kan ikke kobles til både en behandling og en vedtaksperiode"
            }
            return Saksbehandlerhandling(
                id = id,
                identitetsnummer = identitetsnummer,
                handlingId = handlingId,
                handlingType = handlingType,
                saksbehandlerIdent = saksbehandlerIdent,
                tidspunkt = tidspunkt,
                skjæringstidspunkt = skjæringstidspunkt,
                behandlingId = behandlingId,
                vedtaksperiodeId = vedtaksperiodeId,
                totrinnsvurderingId = totrinnsvurderingId,
            )
        }

        fun fraLagring(
            id: SaksbehandlerhandlingId,
            identitetsnummer: Identitetsnummer,
            handlingId: UUID,
            handlingType: HandlingType,
            saksbehandlerIdent: String,
            tidspunkt: Instant,
            skjæringstidspunkt: LocalDate?,
            behandlingId: SpleisBehandlingId?,
            vedtaksperiodeId: VedtaksperiodeId?,
            totrinnsvurderingId: TotrinnsvurderingId?,
        ) = Saksbehandlerhandling(
            id = id,
            identitetsnummer = identitetsnummer,
            handlingId = handlingId,
            handlingType = handlingType,
            saksbehandlerIdent = saksbehandlerIdent,
            tidspunkt = tidspunkt,
            skjæringstidspunkt = skjæringstidspunkt,
            behandlingId = behandlingId,
            vedtaksperiodeId = vedtaksperiodeId,
            totrinnsvurderingId = totrinnsvurderingId,
        )
    }
}
