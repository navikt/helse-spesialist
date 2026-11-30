package no.nav.helse.spesialist.bootstrap

import no.nav.helse.bootstrap.EnvironmentToggles
import no.nav.helse.modell.automatisering.stikkprøve.Stikkprøver
import no.nav.helse.spesialist.api.ApiModule
import no.nav.helse.spesialist.application.tilgangskontroll.TilgangsgrupperTilBrukerroller
import no.nav.helse.spesialist.application.tilgangskontroll.TilgangsgrupperTilTilganger
import no.nav.helse.spesialist.client.entraid.ClientEntraIDModule
import no.nav.helse.spesialist.client.krr.ClientKrrModule
import no.nav.helse.spesialist.client.personpseudoid.ClientPersonPseudoIdModule
import no.nav.helse.spesialist.client.sparkel.norg.ClientSparkelNorgModule
import no.nav.helse.spesialist.client.sparkel.sykepengeperioder.ClientSparkelSykepengeperioderModule
import no.nav.helse.spesialist.client.spavslagsdager.ClientSpAvslagsdagerModule
import no.nav.helse.spesialist.client.speed.ClientSpeedModule
import no.nav.helse.spesialist.client.spforsikring.ClientSpForsikringModule
import no.nav.helse.spesialist.client.spleis.ClientSpleisModule
import no.nav.helse.spesialist.client.tilgangsmaskinen.ClientTilgangsmaskinenModule
import no.nav.helse.spesialist.db.DBModule
import no.nav.helse.spesialist.kafka.KafkaModule
import no.nav.helse.spesialist.valkey.ValkeyModule

data class Configuration(
    val api: ApiModule.Configuration,
    val clientEntraID: ClientEntraIDModule.Configuration,
    val clientKrr: ClientKrrModule.Configuration,
    val clientSparkelNorg: ClientSparkelNorgModule.Configuration,
    val clientSparkelSykepengeperioder: ClientSparkelSykepengeperioderModule.Configuration,
    val clientSpeed: ClientSpeedModule.Configuration,
    val clientSpForsikring: ClientSpForsikringModule.Configuration,
    val clientSpAvslagsdager: ClientSpAvslagsdagerModule.Configuration,
    val clientSpleis: ClientSpleisModule.Configuration,
    val clientPersonPseudoId: ClientPersonPseudoIdModule.Configuration,
    val clientTilgangsmaskinen: ClientTilgangsmaskinenModule.Configuration,
    val db: DBModule.Configuration,
    val kafka: KafkaModule.Configuration,
    val valkey: ValkeyModule.Configuration,
    val environmentToggles: EnvironmentToggles,
    val stikkprøver: Stikkprøver.Configuration,
    val tilgangsgrupperTilBrukerroller: TilgangsgrupperTilBrukerroller,
    val tilgangsgrupperTilTilganger: TilgangsgrupperTilTilganger,
)
