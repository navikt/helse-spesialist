-- Tilbakerulling: ikke mulig å gjenopprette behandling_id, siden en vedtaksperiode kan ha flere behandlinger.
-- Handlinger med vedtaksperiode_id kobles uansett til riktig behandling når historikken leses (ADR 0030).
DO
$$
DECLARE
    antall_uten_behandling INTEGER;
BEGIN
    UPDATE saksbehandlerhandling s
    SET vedtaksperiode_id = b.vedtaksperiode_id,
        behandling_id     = NULL
    FROM behandling b
    WHERE s.handling_type = 'GRADERTE_ANDRE_YTELSER_ENDRET'
      AND s.behandling_id = b.spleis_behandling_id;

    SELECT count(*)
    INTO antall_uten_behandling
    FROM saksbehandlerhandling
    WHERE handling_type = 'GRADERTE_ANDRE_YTELSER_ENDRET'
      AND behandling_id IS NOT NULL;

    RAISE NOTICE '% handlinger for graderte andre ytelser beholder behandling_id fordi behandlingen ikke finnes', antall_uten_behandling;
END
$$;
