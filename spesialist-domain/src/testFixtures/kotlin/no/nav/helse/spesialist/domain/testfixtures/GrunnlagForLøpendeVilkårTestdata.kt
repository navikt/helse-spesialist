package no.nav.helse.spesialist.domain.testfixtures

import no.nav.helse.spesialist.domain.GrunnlagForLøpendeVilkår
import no.nav.helse.spesialist.domain.GrunnlagForLøpendeVilkår.DagTilVurdering
import no.nav.helse.spesialist.domain.GrunnlagForLøpendeVilkår.VurdertDag
import no.nav.helse.spesialist.domain.GrunnlagForLøpendeVilkår.YrkesaktivitetTilVurdering
import java.time.LocalDate
import java.util.UUID

fun lagGrunnlagForLøpendeVilkår(
    id: GrunnlagForLøpendeVilkår.Id = GrunnlagForLøpendeVilkår.Id(UUID.randomUUID()),
    dagerTilVurdering: List<DagTilVurdering> = emptyList(),
    vurderteDager: List<VurdertDag> = emptyList(),
): GrunnlagForLøpendeVilkår = GrunnlagForLøpendeVilkår.fraOppslag(id, dagerTilVurdering, vurderteDager)

fun lagDagTilVurdering(
    dato: LocalDate,
    vararg yrkesaktiviteterTilVurdering: YrkesaktivitetTilVurdering,
): DagTilVurdering = DagTilVurdering(dato, yrkesaktiviteterTilVurdering.toList())

fun lagVurdertDag(
    dato: LocalDate,
    vararg yrkesaktiviteter: YrkesaktivitetTilVurdering,
): VurdertDag = VurdertDag(dato, yrkesaktiviteter.toList())
