package com.peyzaj.peyzajtakipserver;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.core.env.Environment;

import static org.assertj.core.api.Assertions.assertThat;

class PeyzajTakipServerApplicationTests extends IntegrationTest {

    @Autowired
    private Environment environment;

    /** Uygulama açılır ve gerçek veritabanına değil geçici PostgreSQL'e bağlanır. */
    @Test
    void contextLoads() {
        assertThat(environment.getProperty("spring.datasource.url"))
                .isEqualTo(POSTGRES.getJdbcUrl("postgres", "postgres"));
    }
}
