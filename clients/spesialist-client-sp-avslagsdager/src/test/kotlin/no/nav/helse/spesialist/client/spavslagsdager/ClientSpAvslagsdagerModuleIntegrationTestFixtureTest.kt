package no.nav.helse.spesialist.client.spavslagsdager

import com.github.navikt.tbd_libs.access_token.AccessTokenProvider
import no.nav.helse.spesialist.application.PersonPseudoId
import no.nav.helse.spesialist.application.tilgangskontroll.AccessToken
import no.nav.helse.spesialist.client.spavslagsdager.testfixtures.ClientSpAvslagsdagerModuleIntegrationTestFixture
import no.nav.helse.spesialist.domain.GrunnlagForLøpendeVilkår
import java.time.LocalDate
import java.util.UUID
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse

class ClientSpAvslagsdagerModuleIntegrationTestFixtureTest {
    @Test
    fun `fixturen svarer med det etterspurte grunnlaget uten dager til vurdering`() {
        val grunnlagId = GrunnlagForLøpendeVilkår.Id(UUID.randomUUID())
        val klient =
            ClientSpAvslagsdagerModule(
                ClientSpAvslagsdagerModuleIntegrationTestFixture.moduleConfiguration,
                object : AccessTokenProvider {
                    override fun machineToken(scope: String): String = "machine-token"

                    override fun oboToken(
                        accessToken: String,
                        scope: String,
                    ): String = "obo-token"
                },
            ).grunnlagForLøpendeVilkårHenter

        val grunnlag = klient.hent(PersonPseudoId.fraUUID(UUID.randomUUID()), grunnlagId, AccessToken("saksbehandler-token"))

        assertEquals(grunnlagId, grunnlag.id)
        assertFalse(grunnlag.harDagerTilVurderingTilOgMed(LocalDate.MAX))
    }
}
