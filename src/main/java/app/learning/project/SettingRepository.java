package app.learning.project;

import java.util.Optional;

import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

/** Small named settings chosen in the app, such as which IDE you use. */
@Repository
public class SettingRepository {

    private final JdbcClient jdbc;

    public SettingRepository(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    public Optional<String> find(String name) {
        return jdbc.sql("select value from app_setting where name = :name")
                .param("name", name)
                .query(String.class)
                .optional();
    }

    public void save(String name, String value) {
        jdbc.sql("""
                insert into app_setting (name, value) values (:name, :value)
                on conflict (name) do update set value = excluded.value, updated_at = now()
                """).param("name", name).param("value", value).update();
    }
}
