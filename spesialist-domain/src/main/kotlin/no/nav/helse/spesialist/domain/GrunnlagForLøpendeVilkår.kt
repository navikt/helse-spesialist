package no.nav.helse.spesialist.domain

import no.nav.helse.modell.vedtaksperiode.Yrkesaktivitetstype
import no.nav.helse.spesialist.domain.ddd.ValueObject
import java.time.LocalDate
import java.util.UUID

class GrunnlagForLøpendeVilkår private constructor(
    val id: Id,
    private val dagerTilVurdering: List<DagTilVurdering>,
    private val vurderteDager: List<VurdertDag>,
) {
    @JvmInline
    value class Id(
        val value: UUID,
    ) : ValueObject

    data class DagTilVurdering(
        val dato: LocalDate,
        val yrkesaktiviteterTilVurdering: List<YrkesaktivitetTilVurdering>,
    ) : ValueObject

    /** En dag med oppgitt utlandsopphold som saksbehandler har vurdert, med yrkesaktivitetene den ellers ville vært til vurdering for. */
    data class VurdertDag(
        val dato: LocalDate,
        val yrkesaktiviteter: List<YrkesaktivitetTilVurdering>,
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

    /** Perioden til en behandling hos en yrkesaktivitet. Selvstendig har typen som organisasjonsnummer. */
    data class Yrkesaktivitetsperiode(
        val yrkesaktivitetstype: Yrkesaktivitetstype,
        val organisasjonsnummer: String,
        val periode: Periode,
    ) : ValueObject {
        internal fun dekker(
            dato: LocalDate,
            yrkesaktiviteter: List<YrkesaktivitetTilVurdering>,
        ): Boolean = dato in periode && yrkesaktiviteter.any { it.gjelder(yrkesaktivitetstype, organisasjonsnummer) }
    }

    fun harDagerTilVurderingTilOgMed(dato: LocalDate): Boolean = dagerTilVurdering.any { it.dato <= dato }

    fun harDagerTilVurderingFor(yrkesaktivitetsperiode: Yrkesaktivitetsperiode): Boolean =
        dagerTilVurdering.any { yrkesaktivitetsperiode.dekker(it.dato, it.yrkesaktiviteterTilVurdering) }

    fun harVurderteDagerFor(yrkesaktivitetsperiode: Yrkesaktivitetsperiode): Boolean =
        vurderteDager.any { yrkesaktivitetsperiode.dekker(it.dato, it.yrkesaktiviteter) }

    companion object {
        fun fraOppslag(
            id: Id,
            dagerTilVurdering: List<DagTilVurdering>,
            vurderteDager: List<VurdertDag>,
        ): GrunnlagForLøpendeVilkår = GrunnlagForLøpendeVilkår(id, dagerTilVurdering.toList(), vurderteDager.toList())
    }
}
