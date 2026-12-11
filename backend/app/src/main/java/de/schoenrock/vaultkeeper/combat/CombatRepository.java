package de.schoenrock.vaultkeeper.combat;

import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;
import tools.jackson.databind.json.JsonMapper;

import java.util.Optional;

@Repository
class CombatRepository {

    private final JdbcClient jdbc;
    private final JsonMapper json;

    CombatRepository(JdbcClient jdbc, JsonMapper json) {
        this.jdbc = jdbc;
        this.json = json;
    }

    void save(Combat combat) {
        jdbc.sql("""
                insert into combat_state (id, state, updated_at)
                values (1, cast(:state as jsonb), now())
                on conflict (id) do update set state = excluded.state, updated_at = excluded.updated_at
                """)
                .param("state", json.writeValueAsString(combat))
                .update();
    }

    Optional<Combat> load() {
        return jdbc.sql("select state from combat_state where id = 1")
                .query(String.class)
                .optional()
                .map(state -> json.readValue(state, Combat.class));
    }
}
