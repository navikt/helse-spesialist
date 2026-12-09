package no.nav.helse.spesialist.domain.saksbehandlerhandling

import no.nav.helse.spesialist.domain.SpleisBehandlingId
import no.nav.helse.spesialist.domain.VedtaksperiodeId
import no.nav.helse.spesialist.domain.testfixtures.testdata.lagIdentitetsnummer
import org.junit.jupiter.api.assertThrows
import java.time.Instant
import java.util.UUID
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class SaksbehandlerhandlingTest {
    @Test
    fun `kan ikke kobles til både en behandling og en vedtaksperiode`() {
        assertThrows<IllegalArgumentException> {
            lagSaksbehandlerhandling(
                behandlingId = SpleisBehandlingId(UUID.randomUUID()),
                vedtaksperiodeId = VedtaksperiodeId(UUID.randomUUID()),
            )
        }
    }

    @Test
    fun `hører til behandlingen som var åpen ved tidspunktet for handlingen`() {
        val åpenVedHandlingen = lagBehandling(lukket = Instant.parse("2026-10-01T11:00:00Z"))
        val senere = lagBehandling(lukket = null)
        val handling =
            lagSaksbehandlerhandling(
                tidspunkt = Instant.parse("2026-10-01T10:00:00Z"),
                vedtaksperiodeId = VedtaksperiodeId(UUID.randomUUID()),
            )

        assertEquals(åpenVedHandlingen.id, handling.behandlingHandlingenHørerTil(listOf(senere, åpenVedHandlingen)))
    }

    @Test
    fun `hører til den første behandlingen etter tidspunktet når behandlingen var lukket`() {
        val lukketFørHandlingen = lagBehandling(lukket = Instant.parse("2026-10-01T09:00:00Z"))
        val nyEtterHandlingen = lagBehandling(lukket = Instant.parse("2026-10-02T09:00:00Z"))
        val nyestEtterHandlingen = lagBehandling(lukket = null)
        val handling =
            lagSaksbehandlerhandling(
                tidspunkt = Instant.parse("2026-10-01T10:00:00Z"),
                vedtaksperiodeId = VedtaksperiodeId(UUID.randomUUID()),
            )

        assertEquals(
            nyEtterHandlingen.id,
            handling.behandlingHandlingenHørerTil(listOf(nyestEtterHandlingen, lukketFørHandlingen, nyEtterHandlingen)),
        )
    }

    @Test
    fun `hører til den siste lukkede behandlingen når ingen ny behandling finnes ennå`() {
        val eldre = lagBehandling(lukket = Instant.parse("2026-09-01T09:00:00Z"))
        val sisteLukkede = lagBehandling(lukket = Instant.parse("2026-10-01T09:00:00Z"))
        val handling =
            lagSaksbehandlerhandling(
                tidspunkt = Instant.parse("2026-10-01T10:00:00Z"),
                vedtaksperiodeId = VedtaksperiodeId(UUID.randomUUID()),
            )

        assertEquals(sisteLukkede.id, handling.behandlingHandlingenHørerTil(listOf(sisteLukkede, eldre)))
    }

    @Test
    fun `hopper over forkastede behandlinger`() {
        val forkastetÅpenVedHandlingen = lagBehandling(lukket = Instant.parse("2026-10-01T11:00:00Z"), forkastet = true)
        val sisteLukkede = lagBehandling(lukket = Instant.parse("2026-10-01T09:00:00Z"))
        val handling =
            lagSaksbehandlerhandling(
                tidspunkt = Instant.parse("2026-10-01T10:00:00Z"),
                vedtaksperiodeId = VedtaksperiodeId(UUID.randomUUID()),
            )

        assertEquals(sisteLukkede.id, handling.behandlingHandlingenHørerTil(listOf(forkastetÅpenVedHandlingen, sisteLukkede)))
    }

    @Test
    fun `hører ikke til noen behandling når vedtaksperioden bare har forkastede behandlinger`() {
        val handling =
            lagSaksbehandlerhandling(
                tidspunkt = Instant.parse("2026-10-01T10:00:00Z"),
                vedtaksperiodeId = VedtaksperiodeId(UUID.randomUUID()),
            )

        assertNull(
            handling.behandlingHandlingenHørerTil(
                listOf(lagBehandling(lukket = Instant.parse("2026-10-01T11:00:00Z"), forkastet = true)),
            ),
        )
    }

    @Test
    fun `hører ikke til noen behandling når vedtaksperioden ikke har behandlinger`() {
        val handling = lagSaksbehandlerhandling(vedtaksperiodeId = VedtaksperiodeId(UUID.randomUUID()))

        assertNull(handling.behandlingHandlingenHørerTil(emptyList()))
    }

    @Test
    fun `hører til behandlingen den ble koblet til ved lagring`() {
        val behandlingId = SpleisBehandlingId(UUID.randomUUID())
        val handling = lagSaksbehandlerhandling(behandlingId = behandlingId)

        assertEquals(behandlingId, handling.behandlingHandlingenHørerTil(listOf(lagBehandling(lukket = null))))
    }

    private fun lagBehandling(
        lukket: Instant?,
        forkastet: Boolean = false,
    ) = BehandlingAvVedtaksperiode(
        id = SpleisBehandlingId(UUID.randomUUID()),
        lukket = lukket,
        forkastet = forkastet,
    )

    private fun lagSaksbehandlerhandling(
        tidspunkt: Instant = Instant.parse("2026-10-01T10:00:00Z"),
        behandlingId: SpleisBehandlingId? = null,
        vedtaksperiodeId: VedtaksperiodeId? = null,
    ) = Saksbehandlerhandling.ny(
        id = SaksbehandlerhandlingId(UUID.randomUUID()),
        identitetsnummer = lagIdentitetsnummer(),
        handlingId = UUID.randomUUID(),
        handlingType = HandlingType.GRADERTE_ANDRE_YTELSER_ENDRET,
        saksbehandlerIdent = "A123456",
        tidspunkt = tidspunkt,
        skjæringstidspunkt = null,
        behandlingId = behandlingId,
        vedtaksperiodeId = vedtaksperiodeId,
        totrinnsvurderingId = null,
    )
}
