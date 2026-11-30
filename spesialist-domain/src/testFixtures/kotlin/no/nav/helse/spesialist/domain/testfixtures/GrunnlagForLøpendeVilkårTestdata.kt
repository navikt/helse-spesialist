package no.nav.helse.spesialist.domain.testfixtures

import no.nav.helse.spesialist.domain.GrunnlagForLøpendeVilkår
import java.time.LocalDate
import java.util.UUID

fun lagGrunnlagForLøpendeVilkår(
    id: GrunnlagForLøpendeVilkår.Id = GrunnlagForLøpendeVilkår.Id(UUID.randomUUID()),
    dagerTilVurdering: List<LocalDate> = emptyList(),
): GrunnlagForLøpendeVilkår = GrunnlagForLøpendeVilkår.fraOppslag(id, dagerTilVurdering)
