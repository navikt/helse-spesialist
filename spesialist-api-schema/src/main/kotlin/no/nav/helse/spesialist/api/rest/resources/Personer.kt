@file:kotlinx.serialization.UseContextualSerialization(
    BigDecimal::class,
    Boolean::class,
    Instant::class,
    LocalDate::class,
    LocalDateTime::class,
    UUID::class,
)

package no.nav.helse.spesialist.api.rest.resources

import io.ktor.resources.*
import java.math.BigDecimal
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.util.*

@Resource("personer")
class Personer {
    @Resource("sok")
    class Sok(
        val parent: Personer = Personer(),
    )

    @Resource("{pseudoId}")
    class PersonPseudoId(
        val parent: Personer = Personer(),
        val pseudoId: UUID,
    ) {
        @Resource("saksbilde")
        class Saksbilde(
            val parent: PersonPseudoId,
        )

        @Resource("aktiv-oppgave")
        class AktivOppgave(
            val parent: PersonPseudoId,
        )

        @Resource("totrinnsvurdering")
        class Totrinnsvurdering(
            val parent: PersonPseudoId,
        )

        @Resource("arbeidsforhold")
        class Arbeidsforhold(
            val parent: PersonPseudoId,
        )

        @Resource("inntekter-fra-aordningen")
        class InntekterFraAordningen(
            val parent: PersonPseudoId,
        )

        @Resource("overstyringer")
        class Overstyringer(
            val parent: PersonPseudoId,
        )

        @Resource("pa-vent")
        class PaVent(
            val parent: PersonPseudoId,
        )

        @Resource("behandlende-enhet")
        class BehandlendeEnhet(
            val parent: PersonPseudoId,
        )

        @Resource("tildeling")
        class Tildeling(
            val parent: PersonPseudoId,
        )

        @Resource("sykefravaerstilfeller")
        class Sykefraværstilfeller(
            val parent: PersonPseudoId,
        ) {
            @Resource("{skjæringstidspunkt}")
            class Skjæringstidspunkt(
                val parent: Sykefraværstilfeller,
                val skjæringstidspunkt: LocalDate,
            ) {
                @Resource("sykepengegrunnlag")
                class Sykepengegrunnlag(
                    val parent: Skjæringstidspunkt,
                )
            }
        }

        @Resource("vilkarsgrunnlag")
        class Vilkarsgrunnlag(
            val parent: PersonPseudoId,
        ) {
            @Resource("{vilkarsgrunnlagId}")
            class VilkarsgrunnlagId(
                val parent: Vilkarsgrunnlag,
                val vilkarsgrunnlagId: UUID,
            ) {
                @Resource("avviksvurdering")
                class Avviksvurdering(
                    val parent: VilkarsgrunnlagId,
                )
            }
        }

        @Resource("dokumenter")
        class Dokumenter(
            val parent: PersonPseudoId,
        ) {
            @Resource("{dokumentId}")
            class DokumentId(
                val parent: Dokumenter,
                val dokumentId: UUID,
            ) {
                @Resource("soknad")
                class Soknad(
                    val parent: DokumentId,
                )

                @Resource("inntektsmelding")
                class Inntektsmelding(
                    val parent: DokumentId,
                )
            }
        }

        @Resource("krr-registrert-status")
        class KrrRegistrertStatus(
            val parent: PersonPseudoId,
        )

        @Resource("stans")
        class Stans(
            val parent: PersonPseudoId,
        ) {
            @Resource("saksbehandler")
            class Saksbehandler(
                val parent: Stans,
            )

            @Resource("veileder")
            class Veileder(
                val parent: Stans,
            )
        }

        @Resource("tilkomne-inntektskilder")
        class TilkomneInntektskilder(
            val parent: PersonPseudoId,
        )

        @Resource("saksbehandlerhandlinger")
        class Saksbehandlerhandlinger(
            val parent: PersonPseudoId,
        )

        @Resource("vurderinger")
        class Vurderinger(
            val parent: PersonPseudoId,
        ) {
            @Resource("arbeidstid")
            class Arbeidstid(
                val parent: Vurderinger,
            )
        }

        @Resource("vurderte-inngangsvilkar")
        class VurderteInngangsvilkår(
            val parent: PersonPseudoId,
        ) {
            @Resource("{skjæringstidspunkt}")
            class Skjæringstidspunkt(
                val parent: VurderteInngangsvilkår,
                val skjæringstidspunkt: LocalDate,
            )
        }

        @Resource("notat-vedtaksperiode-ider")
        class NotatVedtaksperiodeIder(
            val parent: PersonPseudoId,
        )

        @Resource("infotrygdperioder")
        class Infotrygdperioder(
            val parent: PersonPseudoId,
        )

        @Resource("forsikringsvurderinger")
        class Forsikringsvurderinger(
            val parent: PersonPseudoId,
        ) {
            @Resource("{forsikringvurderingId}")
            class ForsikringvurderingId(
                val parent: Forsikringsvurderinger,
                val forsikringvurderingId: UUID,
            )
        }
    }
}
