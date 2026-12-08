package no.nav.helse.spesialist.domain

import no.nav.helse.modell.vedtaksperiode.Yrkesaktivitetstype
import no.nav.helse.spesialist.domain.ddd.ValueObject
import java.time.LocalDate
import java.util.UUID

class GrunnlagForLøpendeVilkår private constructor(
    val id: Id,
    private val dagerTilVurdering: List<DagTilVurdering>,
) {
    @JvmInline
    value class Id(
        val value: UUID,
    ) : ValueObject

    data class DagTilVurdering(
        val dato: LocalDate,
        val yrkesaktiviteterTilVurdering: List<YrkesaktivitetTilVurdering>,
    ) : ValueObject

    /** Selvstendig har ikke organisasjonsnummer. */
    data class YrkesaktivitetTilVurdering(
        val yrkesaktivitetstype: Yrkesaktivitetstype,
        val organisasjonsnummer: String?,
    ) : ValueObject {
        internal fun gjelder(
            yrkesaktivitetstype: Yrkesaktivitetstype,
            organisasjonsnummer: String,
        ): Boolean =
            this.yrkesaktivitetstype == yrkesaktivitetstype &&
                (this.organisasjonsnummer == null || this.organisasjonsnummer == organisasjonsnummer)
    }

    fun harDagerTilVurdering(): Boolean = dagerTilVurdering.isNotEmpty()

    fun harDagerTilVurderingFor(
        yrkesaktivitetstype: Yrkesaktivitetstype,
        organisasjonsnummer: String,
    ): Boolean =
        dagerTilVurdering.any { dag ->
            dag.yrkesaktiviteterTilVurdering.any { it.gjelder(yrkesaktivitetstype, organisasjonsnummer) }
        }

    companion object {
        fun fraOppslag(
            id: Id,
            dagerTilVurdering: List<DagTilVurdering>,
        ): GrunnlagForLøpendeVilkår = GrunnlagForLøpendeVilkår(id, dagerTilVurdering.toList())
    }
}
