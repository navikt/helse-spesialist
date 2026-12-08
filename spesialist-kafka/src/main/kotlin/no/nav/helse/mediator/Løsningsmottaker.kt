package no.nav.helse.mediator

import no.nav.helse.MeldingPubliserer
import java.util.UUID

interface Løsningsmottaker {
    fun løsning(
        hendelseId: UUID,
        contextId: UUID,
        behovId: UUID,
        løsning: Any,
        sti: List<Int>,
        kontekstbasertPubliserer: MeldingPubliserer,
    )
}
