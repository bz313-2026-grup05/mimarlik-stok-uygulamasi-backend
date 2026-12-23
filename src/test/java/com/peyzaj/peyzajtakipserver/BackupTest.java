package com.peyzaj.peyzajtakipserver;

import com.peyzaj.peyzajtakipserver.exception.ConflictException;
import com.peyzaj.peyzajtakipserver.service.BackupService;
import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class BackupTest extends IntegrationTest {

    private static final String ZOR_METIN = "O'Brien \\ \"çınar\"; -- ğüşöı\n2. satır \\'); DROP TABLE users;";

    @Autowired
    private BackupService backupService;
    @Autowired
    private JdbcTemplate jdbc;
    @Autowired
    private MockMvc mvc;

    /** Yedek boş bir veritabanına yüklenir; oradan alınan yedek birebir aynı olmalıdır. */
    @Test
    void yedekBosVeritabaninaEksiksizYuklenir() {
        jdbc.update("insert into category_types (insert_date_time, insert_user_id, last_update_date_time, "
                + "last_update_user_id, is_active, name, description) values (now(), 1, now(), 1, true, ?, null)", ZOR_METIN);
        String backup = backupService.createBackup();

        jdbc.execute("create database geri_yukleme");
        var target = POSTGRES.getDatabase("postgres", "geri_yukleme");
        JdbcTemplate restored = new JdbcTemplate(target);
        restored.execute(backup);

        assertThat(withoutDate(new BackupService(restored).createBackup())).isEqualTo(withoutDate(backup));
        assertThat(restored.queryForObject("select count(*) from category_types where name = ?", Integer.class, ZOR_METIN))
                .isEqualTo(1);
        assertThat(restored.queryForObject("select count(*) from users", Integer.class))
                .isEqualTo(jdbc.queryForObject("select count(*) from users", Integer.class)).isPositive();

        // Uygulama yeni veritabanında açılabilir: geçişler uygulanmış sayılır, yeni kayıt eski id ile çakışmaz.
        assertThat(Flyway.configure().dataSource(target).load().migrate().migrationsExecuted).isZero();
        Long maxId = restored.queryForObject("select max(id) from category_types", Long.class);
        assertThat(restored.queryForObject("insert into category_types (insert_date_time, insert_user_id, "
                + "last_update_date_time, last_update_user_id, is_active, name) values (now(), 1, now(), 1, true, 'yeni') "
                + "returning id", Long.class)).isGreaterThan(maxId);
    }

    @Test
    void desteklenmeyenNesneVarsaEksikYedekVerilmez() {
        jdbc.execute("create view test_gorunumu as select 1 as x");
        try {
            assertThatThrownBy(() -> backupService.createBackup())
                    .isInstanceOf(ConflictException.class).hasMessageContaining("test_gorunumu");
        } finally {
            jdbc.execute("drop view test_gorunumu");
        }
    }

    @Test
    @WithMockUser(roles = "STAFF")
    void calisanYedekAlamaz() throws Exception {
        mvc.perform(get("/api/backup")).andExpect(status().isForbidden());
    }

    @Test
    void girisYapmadanYedekAlinamaz() throws Exception {
        mvc.perform(get("/api/backup")).andExpect(status().isUnauthorized());
    }

    private static String withoutDate(String backup) {
        return backup.substring(backup.indexOf('\n'));
    }
}
