@file:UseContextualSerialization(
    BigDecimal::class,
    YearMonth::class,
)

package no.nav.helse.spesialist.api.rest

import com.fasterxml.jackson.annotation.JsonFormat
import kotlinx.serialization.Serializable
import kotlinx.serialization.UseContextualSerialization
import java.math.BigDecimal
import java.time.YearMonth

@Serializable
data class ApiAvviksvurderingForVilkarsgrunnlag(
    val avviksvurdering: ApiAvviksvurdering?,
)

@Serializable
data class ApiAvviksvurdering(
    @get:JsonFormat(shape = JsonFormat.Shape.STRING)
    val avviksprosent: BigDecimal,
    @get:JsonFormat(shape = JsonFormat.Shape.STRING)
    val beregningsgrunnlag: BigDecimal,
    @get:JsonFormat(shape = JsonFormat.Shape.STRING)
    val sammenligningsgrunnlag: BigDecimal,
    val sammenligningsgrunnlagPerArbeidsgiver: List<ApiSammenligningsgrunnlagPerArbeidsgiver>,
)

@Serializable
data class ApiSammenligningsgrunnlagPerArbeidsgiver(
    val arbeidsgiver: String,
    val belop: BigDecimal,
    val inntektFraAOrdningen: List<ApiManedsinntektFraAOrdningen>,
)

@Serializable
data class ApiManedsinntektFraAOrdningen(
    val maned: YearMonth,
    val sum: BigDecimal,
)
