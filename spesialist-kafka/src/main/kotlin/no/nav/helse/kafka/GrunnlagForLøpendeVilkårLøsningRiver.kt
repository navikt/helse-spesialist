package no.nav.helse.kafka

import com.github.navikt.tbd_libs.rapids_and_rivers.JsonMessage
import com.github.navikt.tbd_libs.rapids_and_rivers.River
import com.github.navikt.tbd_libs.rapids_and_rivers.asLocalDate
import com.github.navikt.tbd_libs.rapids_and_rivers_api.MessageContext
import com.github.navikt.tbd_libs.rapids_and_rivers_api.MessageMetadata
import io.micrometer.core.instrument.MeterRegistry
import no.nav.helse.mediator.Løsningsmottaker
import no.nav.helse.mediator.asUUID
import no.nav.helse.modell.vedtaksperiode.Yrkesaktivitetstype
import no.nav.helse.spesialist.domain.GrunnlagForLøpendeVilkår
import tools.jackson.databind.JsonNode

class GrunnlagForLøpendeVilkårLøsningRiver(
    private val mediator: Løsningsmottaker,
) : SpesialistRiver {
    override fun preconditions(): River.PacketValidation =
        River.PacketValidation {
            it.requireValue("@event_name", "behov")
            it.requireValue("@final", true)
            it.requireAll("@behov", listOf(BEHOV))
            it.requireKey("fødselsnummer", "contextId", "hendelseId", "@id")
        }

    override fun validations(): River.PacketValidation =
        River.PacketValidation {
            it.requireKey("$BEHOV.grunnlagForLøpendeVilkårId", "sti")
            it.requireArray("@løsning.$BEHOV.dagerTilVurdering") {
                requireKey("dato")
                requireArray("yrkesaktiviteterTilVurdering") {
                    requireKey("yrkesaktivitetstype")
                    interestedIn("organisasjonsnummer")
                }
            }
            it.interestedIn("@løsning.$BEHOV.vurderteDager")
        }

    override fun onPacket(
        packet: JsonMessage,
        context: MessageContext,
        metadata: MessageMetadata,
        meterRegistry: MeterRegistry,
    ) {
        mediator.løsning(
            hendelseId = packet["hendelseId"].asUUID(),
            contextId = packet["contextId"].asUUID(),
            behovId = packet["@id"].asUUID(),
            løsning = grunnlag(packet),
            kontekstbasertPubliserer = MessageContextMeldingPubliserer(context),
            sti = packet["sti"].toList().map { it.asInt() },
        )
    }

    private fun grunnlag(packet: JsonMessage): GrunnlagForLøpendeVilkår =
        GrunnlagForLøpendeVilkår.fraOppslag(
            id = GrunnlagForLøpendeVilkår.Id(packet["$BEHOV.grunnlagForLøpendeVilkårId"].asUUID()),
            dagerTilVurdering =
                packet["@løsning.$BEHOV.dagerTilVurdering"].toList().map { dag ->
                    GrunnlagForLøpendeVilkår.DagTilVurdering(dag["dato"].asLocalDate(), yrkesaktiviteter(dag["yrkesaktiviteterTilVurdering"]))
                },
            // Mangler i løsninger fra eldre versjoner av sp-avslagsdager
            vurderteDager =
                packet["@løsning.$BEHOV.vurderteDager"].toList().map { dag ->
                    GrunnlagForLøpendeVilkår.VurdertDag(dag["dato"].asLocalDate(), yrkesaktiviteter(dag["yrkesaktiviteter"]))
                },
        )

    private fun yrkesaktiviteter(node: JsonNode) =
        node.toList().map { yrkesaktivitet ->
            GrunnlagForLøpendeVilkår.YrkesaktivitetTilVurdering(
                yrkesaktivitetstype = Yrkesaktivitetstype.valueOf(yrkesaktivitet["yrkesaktivitetstype"].asString()),
                organisasjonsnummer =
                    yrkesaktivitet["organisasjonsnummer"]
                        ?.takeUnless { it.isNull || it.isMissingNode }
                        ?.asString(),
            )
        }

    private companion object {
        const val BEHOV = "GrunnlagForLøpendeVilkår"
    }
}
