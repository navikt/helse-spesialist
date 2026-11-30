package no.nav.helse.spesialist.e2etests.tests

import no.nav.helse.spesialist.domain.GrunnlagForLøpendeVilkår
import no.nav.helse.spesialist.e2etests.AbstractE2EIntegrationTest
import org.junit.jupiter.api.Test
import java.util.UUID

class GodkjenningsbehovE2ETest : AbstractE2EIntegrationTest() {
    @Test
    fun `oppretter bare ny oppgave når grunnlag for løpende vilkår endres`() {
        risikovurderingBehovLøser.kanGodkjenneAutomatisk = false
        val grunnlagId = GrunnlagForLøpendeVilkår.Id(UUID.randomUUID())
        søknadOgGodkjenningbehovKommerInn(grunnlagForLøpendeVilkårId = grunnlagId)

        spleisSenderGodkjenningsbehov(førsteVedtaksperiode(), grunnlagForLøpendeVilkårId = grunnlagId)
        assertOppgavestatuserKronoligisk("AvventerSaksbehandler")

        spleisSenderGodkjenningsbehov(
            førsteVedtaksperiode(),
            grunnlagForLøpendeVilkårId = GrunnlagForLøpendeVilkår.Id(UUID.randomUUID()),
        )
        assertOppgavestatuserKronoligisk("Invalidert", "AvventerSaksbehandler")
    }

    @Test
    fun `kan fortsatt fatte vedtak ved godkjenningsbehov med endret skjæringstidspunkt`() {
        risikovurderingBehovLøser.kanGodkjenneAutomatisk = false
        søknadOgGodkjenningbehovKommerInn()

        val vedtaksperiode = førsteVedtaksperiode()
        vedtaksperiode.fom = vedtaksperiode.fom.minusDays(1)
        vedtaksperiode.skjæringstidspunkt = vedtaksperiode.fom

        spleisSenderGodkjenningsbehov(vedtaksperiode)

        medPersonISpeil {
            saksbehandlerTildelerSegSaken() // Må til for å "opprette" saksbehandler
            saksbehandlerGodkjennerAlleVarsler()
            saksbehandlerFatterVedtak(vedtaksperiode.spleisBehandlingId!!, "En begrunnelse")
        }

        assertBehandlingTilstand("VedtakFattet")
    }

    @Test
    fun `saksbehandler beholder tildeling ved endret godkjenningsbehov`() {
        risikovurderingBehovLøser.kanGodkjenneAutomatisk = false
        søknadOgGodkjenningbehovKommerInn()

        medPersonISpeil {
            saksbehandlerTildelerSegSaken() // Må til for å "opprette" saksbehandler
        }

        val vedtaksperiode = førsteVedtaksperiode()
        vedtaksperiode.fom = vedtaksperiode.fom.minusDays(1)
        vedtaksperiode.skjæringstidspunkt = vedtaksperiode.fom

        spleisSenderGodkjenningsbehov(vedtaksperiode)

        medPersonISpeil {
            saksbehandlerGodkjennerAlleVarsler()
            saksbehandlerFatterVedtak(vedtaksperiode.spleisBehandlingId!!, "En begrunnelse")
        }

        assertOppgaveTildeltSaksbehandlerEvent()
        assertBehandlingTilstand("VedtakFattet")
    }
}
