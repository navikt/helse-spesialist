package no.nav.helse.spesialist.domain.saksbehandlerhandling

import no.nav.helse.spesialist.domain.SpleisBehandlingId
import no.nav.helse.spesialist.domain.ddd.ValueObject
import java.time.Instant

data class BehandlingAvVedtaksperiode(
    val id: SpleisBehandlingId,
    val lukket: Instant?,
    val forkastet: Boolean,
) : ValueObject
