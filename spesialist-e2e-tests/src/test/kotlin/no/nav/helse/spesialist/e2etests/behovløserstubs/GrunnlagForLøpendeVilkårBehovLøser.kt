package no.nav.helse.spesialist.e2etests.behovløserstubs

import tools.jackson.databind.JsonNode
import java.time.LocalDate

class GrunnlagForLøpendeVilkårBehovLøser : AbstractBehovLøser("GrunnlagForLøpendeVilkår") {
    var dagerTilVurdering = emptyList<DagTilVurdering>()

    data class DagTilVurdering(
        val dato: LocalDate,
        val organisasjonsnummer: String,
    )

    override fun løsning(behovJson: JsonNode) =
        mapOf(
            "dagerTilVurdering" to
                dagerTilVurdering.map {
                    mapOf(
                        "dato" to it.dato,
                        "yrkesaktiviteterTilVurdering" to
                            listOf(mapOf("yrkesaktivitetstype" to "ARBEIDSTAKER", "organisasjonsnummer" to it.organisasjonsnummer)),
                    )
                },
        )
}
