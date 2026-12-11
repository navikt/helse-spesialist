package no.nav.helse.spesialist.db.migrering

import com.zaxxer.hikari.HikariDataSource
import kotliquery.Session
import kotliquery.queryOf
import kotliquery.sessionOf
import no.nav.helse.spesialist.db.DBSessionContext
import no.nav.helse.spesialist.db.migrations.FlywayMigrator
import no.nav.helse.spesialist.db.testfixtures.TestcontainersDatabase
import no.nav.helse.spesialist.domain.SpleisBehandlingId
import no.nav.helse.spesialist.domain.VedtaksperiodeId
import no.nav.helse.spesialist.domain.saksbehandlerhandling.HandlingType
import no.nav.helse.spesialist.domain.saksbehandlerhandling.Saksbehandlerhandling
import no.nav.helse.spesialist.domain.testfixtures.testdata.lagIdentitetsnummer
import org.flywaydb.core.Flyway
import org.intellij.lang.annotations.Language
import org.junit.jupiter.api.AfterAll
import org.junit.jupiter.api.BeforeAll
import org.junit.jupiter.api.TestInstance
import java.util.UUID
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

@TestInstance(TestInstance.Lifecycle.PER_CLASS)
class V716MigrerGraderteAndreYtelserTilVedtaksperiodeTest {
    private val configuration = TestcontainersDatabase("migrering-v716").dbModuleConfiguration
    private val flywayMigrator =
        FlywayMigrator(
            jdbcUrl = configuration.jdbcUrl,
            username = configuration.username,
            password = configuration.password,
        )
    private val dataSource =
        HikariDataSource().apply {
            jdbcUrl = configuration.jdbcUrl
            username = configuration.username
            password = configuration.password
            maximumPoolSize = 2
        }

    private val identitetsnummer = lagIdentitetsnummer()
    private val vedtaksperiodeId = VedtaksperiodeId(UUID.randomUUID())
    private val kjentBehandlingId = SpleisBehandlingId(UUID.randomUUID())
    private val ukjentBehandlingId = SpleisBehandlingId(UUID.randomUUID())
    private val graderteAndreYtelserMedKjentBehandling = UUID.randomUUID()
    private val graderteAndreYtelserMedUkjentBehandling = UUID.randomUUID()
    private val annenHandlingMedKjentBehandling = UUID.randomUUID()

    // Testdataene lagres med SQL for skjemaet i V715, så testen ikke avhenger av senere endringer i repositoriene
    @BeforeAll
    fun migrer() {
        sessionOf(dataSource).use { session ->
            session.run(queryOf("DROP SCHEMA public CASCADE; CREATE SCHEMA public").asExecute)
        }
        Flyway
            .configure()
            .dataSource(dataSource)
            .configuration(mapOf("flyway.postgresql.transactional.lock" to "false"))
            .target("715")
            .load()
            .migrate()

        sessionOf(dataSource).use { session ->
            session.lagreBehandling(kjentBehandlingId)
            session.lagreSaksbehandlerhandling(
                graderteAndreYtelserMedKjentBehandling,
                HandlingType.GRADERTE_ANDRE_YTELSER_ENDRET,
                kjentBehandlingId,
            )
            session.lagreSaksbehandlerhandling(
                graderteAndreYtelserMedUkjentBehandling,
                HandlingType.GRADERTE_ANDRE_YTELSER_ENDRET,
                ukjentBehandlingId,
            )
            session.lagreSaksbehandlerhandling(
                annenHandlingMedKjentBehandling,
                HandlingType.MANUELT_VURDERT_OPPTJENING,
                kjentBehandlingId,
            )
        }

        flywayMigrator.migrate()
    }

    @AfterAll
    fun lukk() {
        dataSource.close()
    }

    @Test
    fun `graderte andre ytelser med kjent behandling kobles til vedtaksperioden`() {
        val handling = finn(graderteAndreYtelserMedKjentBehandling)

        assertEquals(vedtaksperiodeId, handling.vedtaksperiodeId)
        assertNull(handling.behandlingId)
    }

    @Test
    fun `graderte andre ytelser med ukjent behandling beholder behandlingen`() {
        val handling = finn(graderteAndreYtelserMedUkjentBehandling)

        assertEquals(ukjentBehandlingId, handling.behandlingId)
        assertNull(handling.vedtaksperiodeId)
    }

    @Test
    fun `andre handlingstyper endres ikke`() {
        val handling = finn(annenHandlingMedKjentBehandling)

        assertEquals(kjentBehandlingId, handling.behandlingId)
        assertNull(handling.vedtaksperiodeId)
    }

    private fun finn(handlingId: UUID): Saksbehandlerhandling =
        sessionOf(dataSource).use { session ->
            DBSessionContext(session)
                .saksbehandlerhandlingRepository
                .finnAlle(identitetsnummer)
                .single { it.handlingId == handlingId }
        }

    private fun Session.lagreBehandling(spleisBehandlingId: SpleisBehandlingId) {
        @Language("PostgreSQL")
        val sql =
            """
            INSERT INTO behandling (
                unik_id, spleis_behandling_id, vedtaksperiode_id, fom, tom, skjæringstidspunkt, tilstand, tags,
                yrkesaktivitetstype, opprettet_tidspunkt, opprettet_av_hendelse, tilstand_endret_tidspunkt, tilstand_endret_av_hendelse
            )
            VALUES (
                gen_random_uuid(), :spleis_behandling_id, :vedtaksperiode_id, '2026-01-01', '2026-01-31', '2026-01-01',
                'VidereBehandlingAvklares', '{}', 'ARBEIDSTAKER', now(), gen_random_uuid(), now(), gen_random_uuid()
            )
            """.trimIndent()
        run(
            queryOf(
                sql,
                mapOf("spleis_behandling_id" to spleisBehandlingId.value, "vedtaksperiode_id" to vedtaksperiodeId.value),
            ).asUpdate,
        )
    }

    private fun Session.lagreSaksbehandlerhandling(
        handlingId: UUID,
        handlingType: HandlingType,
        behandlingId: SpleisBehandlingId,
    ) {
        @Language("PostgreSQL")
        val sql =
            """
            INSERT INTO saksbehandlerhandling (id, identitetsnummer, handling_id, handling_type, saksbehandler_ident, tidspunkt, behandling_id)
            VALUES (gen_random_uuid(), :identitetsnummer, :handling_id, :handling_type, 'A123456', now(), :behandling_id)
            """.trimIndent()
        run(
            queryOf(
                sql,
                mapOf(
                    "identitetsnummer" to identitetsnummer.value,
                    "handling_id" to handlingId,
                    "handling_type" to handlingType.name,
                    "behandling_id" to behandlingId.value,
                ),
            ).asUpdate,
        )
    }
}
