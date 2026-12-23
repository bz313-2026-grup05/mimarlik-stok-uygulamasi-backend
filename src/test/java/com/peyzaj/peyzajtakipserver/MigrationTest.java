package com.peyzaj.peyzajtakipserver;

import io.zonky.test.db.postgres.embedded.EmbeddedPostgres;
import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.Test;
import org.springframework.core.io.ClassPathResource;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.init.ResourceDatabasePopulator;

import static org.assertj.core.api.Assertions.assertThat;

class MigrationTest {

    /** Flyway öncesinde ddl-auto=update ile oluşmuş, içinde kayıt bulunan veritabanı. */
    @Test
    void eskiVeritabaniKayitlarKorunarakYukseltilir() throws Exception {
        try (EmbeddedPostgres postgres = EmbeddedPostgres.start()) {
            var dataSource = postgres.getPostgresDatabase();
            new ResourceDatabasePopulator(new ClassPathResource("db/migration/V1__ilk_sema.sql")).execute(dataSource);
            JdbcTemplate jdbc = new JdbcTemplate(dataSource);
            jdbc.execute("alter table projects add constraint projects_period_check check (period in ('NONE','WEEKLY'))");
            jdbc.execute("insert into users (critical_stock_badge_enabled, dark_theme_enabled, email, font_size, "
                    + "full_name, password, role) values (true, false, 'a@b.com', 'NORMAL', 'A', 'x', 'ADMIN')");

            Flyway.configure().dataSource(dataSource).baselineOnMigrate(true).baselineVersion("1").load().migrate();

            assertThat(jdbc.queryForObject("select is_active from users where email = 'a@b.com'", Boolean.class)).isTrue();
            jdbc.execute("insert into projects (insert_date_time, insert_user_id, last_update_date_time, "
                    + "last_update_user_id, name, period, period_interval, period_unit, scheduled_date_time, status, "
                    + "assigned_user_id) values (now(), 1, now(), 1, 'x', 'CUSTOM', 10, 'DAY', now(), 'PLANNED', 1)");
        }
    }
}
