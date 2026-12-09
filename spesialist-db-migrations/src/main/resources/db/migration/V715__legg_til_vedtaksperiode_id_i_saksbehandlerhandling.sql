-- Tilbakerulling: ALTER TABLE saksbehandlerhandling DROP CONSTRAINT saksbehandlerhandling_behandling_eller_vedtaksperiode, DROP COLUMN vedtaksperiode_id;
ALTER TABLE saksbehandlerhandling
    ADD COLUMN vedtaksperiode_id UUID,
    ADD CONSTRAINT saksbehandlerhandling_behandling_eller_vedtaksperiode
        CHECK (behandling_id IS NULL OR vedtaksperiode_id IS NULL);
