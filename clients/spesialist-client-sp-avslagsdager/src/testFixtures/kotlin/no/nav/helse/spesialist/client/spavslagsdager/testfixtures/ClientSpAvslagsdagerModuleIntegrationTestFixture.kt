package no.nav.helse.spesialist.client.spavslagsdager.testfixtures

import com.github.tomakehurst.wiremock.WireMockServer
import com.github.tomakehurst.wiremock.client.WireMock.get
import com.github.tomakehurst.wiremock.client.WireMock.okJson
import com.github.tomakehurst.wiremock.client.WireMock.urlPathTemplate
import com.github.tomakehurst.wiremock.core.WireMockConfiguration
import no.nav.helse.spesialist.client.spavslagsdager.ClientSpAvslagsdagerModule

object ClientSpAvslagsdagerModuleIntegrationTestFixture {
    private val wireMockServer: WireMockServer =
        WireMockServer(WireMockConfiguration.options().dynamicPort())
            .also(
                WireMockServer::start,
            ).also {
                it.stubFor(
                    get(urlPathTemplate("/api/personer/{personId}/avslagsdager/{grunnlagId}")).willReturn(
                        okJson(
                            """
                            {
                              "grunnlagForLøpendeVilkårId": "{{request.path.grunnlagId}}",
                              "dagerTilVurdering": []
                            }
                            """.trimIndent(),
                        ).withTransformers("response-template"),
                    ),
                )
            }

    val moduleConfiguration =
        ClientSpAvslagsdagerModule.Configuration(
            baseUrl = wireMockServer.baseUrl(),
            scope = "local-app",
        )
}
