package no.nav.helse.spesialist.domain

import no.nav.helse.spesialist.domain.ddd.ValueObject
import java.time.LocalDate
import java.util.UUID

class GrunnlagForLøpendeVilkår private constructor(
    val id: Id,
    private val dagerTilVurdering: List<LocalDate>,
) {
    @JvmInline
    value class Id(
        val value: UUID,
    ) : ValueObject

    fun harDagerTilVurdering(): Boolean = dagerTilVurdering.isNotEmpty()

    companion object {
        fun fraOppslag(
            id: Id,
            dagerTilVurdering: List<LocalDate>,
        ): GrunnlagForLøpendeVilkår = GrunnlagForLøpendeVilkår(id, dagerTilVurdering.toList())
    }
}
