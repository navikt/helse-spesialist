package no.nav.helse.spesialist.api.rest.behandlinger

import io.ktor.http.HttpStatusCode
import no.nav.helse.bootstrap.EnvironmentToggles
import no.nav.helse.db.BehandlingRepository
import no.nav.helse.db.SessionContext
import no.nav.helse.modell.melding.OppgaveOppdatert
import no.nav.helse.modell.melding.VarselEndret
import no.nav.helse.modell.melding.VedtaksperiodeGodkjentManuelt
import no.nav.helse.modell.periodehistorikk.Historikkinnslag
import no.nav.helse.spesialist.api.rest.ApiErrorCode
import no.nav.helse.spesialist.api.rest.ApiVedtakRequest
import no.nav.helse.spesialist.api.rest.KallKontekst
import no.nav.helse.spesialist.api.rest.PostBehandler
import no.nav.helse.spesialist.api.rest.RestResponse
import no.nav.helse.spesialist.api.rest.Tags
import no.nav.helse.spesialist.api.rest.behandlinger.ApiPostVedtakErrorCode.BEHANDLING_IKKE_FUNNET
import no.nav.helse.spesialist.api.rest.behandlinger.ApiPostVedtakErrorCode.DAGER_MANGLER_VURDERING_AV_OPPHOLDSKRAV
import no.nav.helse.spesialist.api.rest.behandlinger.ApiPostVedtakErrorCode.KAN_IKKE_FATTE_VEDTAK_PÅ_ELDRE_BEHANDLING
import no.nav.helse.spesialist.api.rest.behandlinger.ApiPostVedtakErrorCode.MANGLER_TILGANG_TIL_PERSON
import no.nav.helse.spesialist.api.rest.behandlinger.ApiPostVedtakErrorCode.OPPGAVE_FEIL_TILSTAND
import no.nav.helse.spesialist.api.rest.behandlinger.ApiPostVedtakErrorCode.OPPGAVE_IKKE_FUNNET
import no.nav.helse.spesialist.api.rest.behandlinger.ApiPostVedtakErrorCode.OVERLAPPER_MED_INFOTRYGD
import no.nav.helse.spesialist.api.rest.behandlinger.ApiPostVedtakErrorCode.SAKSBEHANDLER_KAN_IKKE_BESLUTTE_EGEN_OPPGAVE
import no.nav.helse.spesialist.api.rest.behandlinger.ApiPostVedtakErrorCode.SAKSBEHANDLER_MANGLER_BESLUTTERTILGANG
import no.nav.helse.spesialist.api.rest.behandlinger.ApiPostVedtakErrorCode.TOTRINNSVURDERING_MANGLER_SAKSBEHANDLER
import no.nav.helse.spesialist.api.rest.behandlinger.ApiPostVedtakErrorCode.VARSEL_MANGLER_VARSELDEFINISJON
import no.nav.helse.spesialist.api.rest.behandlinger.ApiPostVedtakErrorCode.VARSLER_MANGLER_VURDERING
import no.nav.helse.spesialist.api.rest.behandlinger.ApiPostVedtakErrorCode.VEDTAK_ALLEREDE_FATTET
import no.nav.helse.spesialist.api.rest.harDagerTilVurdering
import no.nav.helse.spesialist.api.rest.resources.Behandlinger
import no.nav.helse.spesialist.application.GrunnlagForLøpendeVilkårHenter
import no.nav.helse.spesialist.application.Outbox
import no.nav.helse.spesialist.application.VarselRepository
import no.nav.helse.spesialist.application.VarseldefinisjonRepository
import no.nav.helse.spesialist.application.logg.loggInfo
import no.nav.helse.spesialist.domain.Behandling
import no.nav.helse.spesialist.domain.Identitetsnummer
import no.nav.helse.spesialist.domain.IndividuellBegrunnelse
import no.nav.helse.spesialist.domain.Person
import no.nav.helse.spesialist.domain.Saksbehandler
import no.nav.helse.spesialist.domain.SaksbehandlerOid
import no.nav.helse.spesialist.domain.SpleisBehandlingId
import no.nav.helse.spesialist.domain.Totrinnsvurdering
import no.nav.helse.spesialist.domain.Varsel
import no.nav.helse.spesialist.domain.Vedtak
import no.nav.helse.spesialist.domain.Vedtaksperiode
import no.nav.helse.spesialist.domain.VedtaksperiodeId
import no.nav.helse.spesialist.domain.oppgave.Oppgave
import no.nav.helse.spesialist.domain.tilgangskontroll.Brukerrolle
import java.time.LocalDateTime

class PostVedtakBehandler(
    private val environmentToggles: EnvironmentToggles,
    private val grunnlagForLøpendeVilkårHenter: GrunnlagForLøpendeVilkårHenter,
) : PostBehandler<Behandlinger.BehandlingId.Vedtak, ApiVedtakRequest, Unit, ApiPostVedtakErrorCode> {
    override val tag = Tags.BEHANDLINGER

    override fun behandle(
        resource: Behandlinger.BehandlingId.Vedtak,
        request: ApiVedtakRequest,
        kallKontekst: KallKontekst,
    ): RestResponse<Unit, ApiPostVedtakErrorCode> =
        kallKontekst.medBehandling(
            spleisBehandlingId = SpleisBehandlingId(resource.parent.behandlingId),
            behandlingIkkeFunnet = { BEHANDLING_IKKE_FUNNET },
            manglerTilgangTilPerson = { MANGLER_TILGANG_TIL_PERSON },
        ) { behandling, vedtaksperiode, person ->
            behandleForBehandling(request, behandling, vedtaksperiode, person, kallKontekst)
        }

    private fun behandleForBehandling(
        request: ApiVedtakRequest,
        behandling: Behandling,
        vedtaksperiode: Vedtaksperiode,
        person: Person,
        kallKontekst: KallKontekst,
    ): RestResponse<Unit, ApiPostVedtakErrorCode> {
        try {
            val spleisBehandlingId = behandling.spleisBehandlingId!!

            if (kallKontekst.transaksjon.behandlingRepository.finnNyesteForVedtaksperiode(vedtaksperiode.id) != behandling) {
                return RestResponse.Error(KAN_IKKE_FATTE_VEDTAK_PÅ_ELDRE_BEHANDLING)
            }

            val totrinnsvurdering =
                kallKontekst.transaksjon.totrinnsvurderingRepository.finnAktivForPersonOrNull(person.id.value)
            val saksbehandlerSomFattetVedtaket: Saksbehandler
            val beslutter: Saksbehandler?

            val eksisterendeVedtak = kallKontekst.transaksjon.vedtakRepository.finnOrNull(spleisBehandlingId)
            if (eksisterendeVedtak?.behandletAvSpleis == true) {
                loggInfo("Det er allerede fattet vedtak for behandlingen, og spleis har behandlet det")
                return RestResponse.Error(VEDTAK_ALLEREDE_FATTET)
            }

            val oppgave =
                kallKontekst.transaksjon.oppgaveRepository.finnOrNull(spleisBehandlingId)
                    ?: return RestResponse.Error(OPPGAVE_IKKE_FUNNET)
            if (oppgave.tilstand !in setOf(Oppgave.Tilstand.AvventerSaksbehandler, Oppgave.Tilstand.AvventerSystem)) {
                return RestResponse.Error(OPPGAVE_FEIL_TILSTAND)
            }
            if (kallKontekst.harDagerTilVurdering(oppgave, person.id, grunnlagForLøpendeVilkårHenter)) {
                return RestResponse.Error(DAGER_MANGLER_VURDERING_AV_OPPHOLDSKRAV)
            }

            var vedtak: Vedtak? =
                eksisterendeVedtak?.also {
                    loggInfo("Det er tidligere forsøkt å fatte vedtak for behandlingen, men spesialist har ikke sett at spleis har behandlet svar på godkjenningsbehovet")
                    it.oppdaterTidspunkt()
                }
            if (totrinnsvurdering != null) {
                beslutter = kallKontekst.saksbehandler
                saksbehandlerSomFattetVedtaket =
                    totrinnsvurdering.saksbehandler?.let { kallKontekst.transaksjon.saksbehandlerRepository.finnOrNull(it) }
                        ?: return RestResponse.Error(TOTRINNSVURDERING_MANGLER_SAKSBEHANDLER)
                vedtak = vedtak ?: Vedtak.manueltMedTotrinnskontroll(
                    id = spleisBehandlingId,
                    saksbehandlerIdent = saksbehandlerSomFattetVedtaket.ident,
                    beslutterIdent = beslutter.ident,
                )
                totrinnsvurdering.godkjenn(beslutter, kallKontekst.brukerroller)
                val innslag = Historikkinnslag.totrinnsvurderingFerdigbehandletInnslag(beslutter)
                kallKontekst.transaksjon.periodehistorikkDao.lagreMedOppgaveId(innslag, oppgave.id.value)
                kallKontekst.transaksjon.totrinnsvurderingRepository.lagre(totrinnsvurdering)
            } else {
                beslutter = null
                saksbehandlerSomFattetVedtaket = kallKontekst.saksbehandler
                vedtak = vedtak ?: Vedtak.manueltUtenTotrinnskontroll(
                    spleisBehandlingId,
                    saksbehandlerSomFattetVedtaket.ident,
                )
            }
            kallKontekst.transaksjon.vedtakRepository.lagre(vedtak)
            kallKontekst.transaksjon.reservasjonDao.reserverPerson(
                saksbehandlerSomFattetVedtaket.id.value,
                person.id.value,
            )
            behandling.fattVedtak(
                transaksjon = kallKontekst.transaksjon,
                identitetsnummer = person.id,
                saksbehandler = saksbehandlerSomFattetVedtaket,
                oppgave = oppgave,
                spleisBehandlingId = spleisBehandlingId,
                begrunnelse = request.begrunnelse,
                outbox = kallKontekst.outbox,
            )

            byttTilstandOgPubliserMeldinger(
                identitetsnummer = person.id,
                behandling = behandling,
                oppgave = oppgave,
                totrinnsvurdering = totrinnsvurdering,
                saksbehandlerSomFattetVedtak = saksbehandlerSomFattetVedtaket,
                beslutter = beslutter,
                outbox = kallKontekst.outbox,
                transaksjon = kallKontekst.transaksjon,
            )
        } catch (e: FattVedtakException) {
            return RestResponse.Error(e.code)
        }

        loggInfo("Fattet vedtak for behandling")

        return RestResponse.NoContent()
    }

    private fun Behandling.fattVedtak(
        transaksjon: SessionContext,
        identitetsnummer: Identitetsnummer,
        saksbehandler: Saksbehandler,
        oppgave: Oppgave,
        spleisBehandlingId: SpleisBehandlingId,
        begrunnelse: String?,
        outbox: Outbox,
    ) {
        if (overlapperMedInfotrygd()) throw FattVedtakException(OVERLAPPER_MED_INFOTRYGD)
        val saksbehandlerOid = saksbehandler.id
        validerOgGodkjennVarsler(
            behandlingRepository = transaksjon.behandlingRepository,
            varselRepository = transaksjon.varselRepository,
            varseldefinisjonRepository = transaksjon.varseldefinisjonRepository,
            identitetsnummer = identitetsnummer,
            spleisBehandlingId = spleisBehandlingId,
            outbox = outbox,
        )
        oppgave.avventerSystem(saksbehandler.ident, saksbehandlerOid.value)
        oppgave.fjernFraPåVent()
        transaksjon.påVentDao.slettPåVent(oppgave.id.value)
        transaksjon.oppgaveRepository.lagre(oppgave)
        outbox.leggTil(identitetsnummer, OppgaveOppdatert(oppgave), "oppgave avventer system")
        oppdaterVedtakBegrunnelse(transaksjon, begrunnelse, saksbehandlerOid, spleisBehandlingId)
    }

    private fun Behandling.oppdaterVedtakBegrunnelse(
        transaksjon: SessionContext,
        begrunnelse: String?,
        saksbehandlerOid: SaksbehandlerOid,
        spleisBehandlingId: SpleisBehandlingId,
    ) {
        val repo = transaksjon.individuellBegrunnelseRepository
        val eksisterende = repo.finnOrNull(spleisBehandlingId)
        val nyBegrunnelse = IndividuellBegrunnelse.ny(spleisBehandlingId, begrunnelse.orEmpty(), utfall(), saksbehandlerOid)
        if (eksisterende == null) {
            repo.lagre(nyBegrunnelse)
        } else if (eksisterende.erForskjelligFra(begrunnelse.orEmpty(), utfall())) {
            eksisterende.invalider()
            repo.lagre(eksisterende)
            repo.lagre(nyBegrunnelse)
        }
    }

    private fun Behandling.validerOgGodkjennVarsler(
        varseldefinisjonRepository: VarseldefinisjonRepository,
        behandlingRepository: BehandlingRepository,
        varselRepository: VarselRepository,
        identitetsnummer: Identitetsnummer,
        spleisBehandlingId: SpleisBehandlingId,
        outbox: Outbox,
    ) {
        val behandlingspakke = behandlingRepository.finnBehandlingspakke(this, identitetsnummer.value)
        val behandlingUnikIder = behandlingspakke.map { behandling -> behandling.id }
        val varsler = varselRepository.finnVarslerFor(behandlingUnikIder)
        if (varsler.any { it.trengerVurdering() }) throw FattVedtakException(VARSLER_MANGLER_VURDERING)
        varsler
            .filter { it.kanGodkjennes() }
            .forEach {
                it.godkjennOgPubliserEndring(
                    vedtaksperiodeId = vedtaksperiodeId,
                    spleisBehandlingId = spleisBehandlingId,
                    varseldefinisjonRepository = varseldefinisjonRepository,
                    outbox = outbox,
                    identitetsnummer = identitetsnummer,
                )
            }
        varselRepository.lagre(varsler)
    }

    private fun Varsel.godkjennOgPubliserEndring(
        vedtaksperiodeId: VedtaksperiodeId,
        spleisBehandlingId: SpleisBehandlingId,
        varseldefinisjonRepository: VarseldefinisjonRepository,
        outbox: Outbox,
        identitetsnummer: Identitetsnummer,
    ) {
        val gammelStatus = status
        godkjenn()
        val varseldefinisjon =
            varseldefinisjonRepository.finnGjeldendeForOrNull(kode)
                ?: throw FattVedtakException(VARSEL_MANGLER_VARSELDEFINISJON)
        outbox.leggTil(
            identitetsnummer = identitetsnummer,
            hendelse =
                VarselEndret(
                    vedtaksperiodeId = vedtaksperiodeId.value,
                    behandlingIdForBehandlingSomBleGodkjent = spleisBehandlingId.value,
                    varselId = id.value,
                    varseltittel = varseldefinisjon.tittel,
                    varselkode = kode,
                    forrigeStatus = gammelStatus.name,
                    gjeldendeStatus = status.name,
                ),
            årsak = "varsel godkjent",
        )
    }

    private fun Totrinnsvurdering.godkjenn(
        beslutter: Saksbehandler,
        brukerroller: Set<Brukerrolle>,
    ) {
        if (Brukerrolle.Beslutter !in brukerroller && !environmentToggles.kanGodkjenneUtenBesluttertilgang) {
            throw FattVedtakException(SAKSBEHANDLER_MANGLER_BESLUTTERTILGANG)
        }
        if (this.saksbehandler?.value == beslutter.id.value && !environmentToggles.kanBeslutteEgneSaker) {
            throw FattVedtakException(SAKSBEHANDLER_KAN_IKKE_BESLUTTE_EGEN_OPPGAVE)
        }
        settBeslutter(beslutter.id)
        ferdigstill()
    }

    private fun byttTilstandOgPubliserMeldinger(
        identitetsnummer: Identitetsnummer,
        behandling: Behandling,
        oppgave: Oppgave,
        totrinnsvurdering: Totrinnsvurdering?,
        saksbehandlerSomFattetVedtak: Saksbehandler,
        beslutter: Saksbehandler?,
        outbox: Outbox,
        transaksjon: SessionContext,
    ) {
        val vedtaksperiodeId = behandling.vedtaksperiodeId
        val saksbehandleroverstyringer =
            totrinnsvurdering
                ?.overstyringer
                ?.filter { it.vedtaksperiodeId == vedtaksperiodeId.value }
                ?.map { it.eksternHendelseId } ?: emptyList()

        val godkjenningsbehov = transaksjon.meldingDao.finnGodkjenningsbehov(oppgave.godkjenningsbehovId)

        val behandlingspakke = transaksjon.behandlingRepository.finnBehandlingspakke(behandling, identitetsnummer.value)
        behandlingspakke.forEach(Behandling::håndterGodkjentAvSaksbehandler)
        transaksjon.behandlingRepository.lagreAlle(behandlingspakke)

        val behov = godkjenningsbehov.data()
        behov.godkjennManuelt(
            saksbehandlerIdent = saksbehandlerSomFattetVedtak.ident,
            saksbehandlerEpost = saksbehandlerSomFattetVedtak.epost,
            godkjenttidspunkt = LocalDateTime.now(),
            saksbehandleroverstyringer = saksbehandleroverstyringer,
        )

        outbox.leggTil(
            identitetsnummer = identitetsnummer,
            hendelse = behov.medLøsning(),
            årsak = "saksbehandlergodkjenning",
        )

        outbox.leggTil(
            identitetsnummer = identitetsnummer,
            hendelse =
                VedtaksperiodeGodkjentManuelt(
                    vedtaksperiodeId = behov.vedtaksperiodeId,
                    behandlingId = behov.spleisBehandlingId,
                    fødselsnummer = behov.fødselsnummer,
                    yrkesaktivitetstype = behov.yrkesaktivitetstype,
                    periodetype = behov.periodetype.name,
                    saksbehandlerIdent = saksbehandlerSomFattetVedtak.ident,
                    saksbehandlerEpost = saksbehandlerSomFattetVedtak.epost,
                    beslutterIdent = beslutter?.ident,
                    beslutterEpost = beslutter?.epost,
                ),
            årsak = "saksbehandlergodkjenning",
        )
    }

    private fun BehandlingRepository.finnBehandlingspakke(
        behandling: Behandling,
        fødselsnummer: String,
    ): List<Behandling> =
        finnAndreBehandlingerISykefraværstilfelle(
            behandling = behandling,
            fødselsnummer = fødselsnummer,
        ).toList()
            .sortedByDescending { it.tom }
            .filter { it.fom <= behandling.tom }
            .plus(behandling)

    class FattVedtakException(
        val code: ApiPostVedtakErrorCode,
    ) : Exception()
}

enum class ApiPostVedtakErrorCode(
    override val title: String,
    override val statusCode: HttpStatusCode,
) : ApiErrorCode {
    MANGLER_TILGANG_TIL_PERSON("Mangler tilgang til person", HttpStatusCode.Forbidden),
    OPPGAVE_IKKE_FUNNET("Fant ikke oppgave", HttpStatusCode.BadRequest),
    OPPGAVE_FEIL_TILSTAND("Oppgaven er i feil tilstand", HttpStatusCode.BadRequest),
    SAKSBEHANDLER_MANGLER_BESLUTTERTILGANG("Mangler besluttertilgang", HttpStatusCode.Forbidden),
    SAKSBEHANDLER_KAN_IKKE_BESLUTTE_EGEN_OPPGAVE("Kan ikke beslutte egen oppgave", HttpStatusCode.Forbidden),
    VARSLER_MANGLER_VURDERING(
        "Kan ikke godkjenne varsler som ikke er vurdert av en saksbehandler",
        HttpStatusCode.BadRequest,
    ),
    OVERLAPPER_MED_INFOTRYGD(
        "Kan ikke fatte vedtak fordi perioden overlapper med infotrygd",
        HttpStatusCode.BadRequest,
    ),
    DAGER_MANGLER_VURDERING_AV_OPPHOLDSKRAV(
        "Dager med opphold utenfor EØS mangler vurdering av oppholdskravet",
        HttpStatusCode.BadRequest,
    ),
    BEHANDLING_IKKE_FUNNET("Fant ikke behandling", HttpStatusCode.NotFound),
    KAN_IKKE_FATTE_VEDTAK_PÅ_ELDRE_BEHANDLING(
        "Kan ikke fatte vedtak på en eldre behandling av vedtaksperioden",
        HttpStatusCode.BadRequest,
    ),
    TOTRINNSVURDERING_MANGLER_SAKSBEHANDLER(
        "Behandlende saksbehandler mangler i totrinnsvurdering",
        HttpStatusCode.Conflict,
    ),
    VARSEL_MANGLER_VARSELDEFINISJON("Varsel mangler varseldefinisjon", HttpStatusCode.BadRequest),
    VEDTAK_ALLEREDE_FATTET("Vedtaket er allerede fattet", HttpStatusCode.Conflict),
}
