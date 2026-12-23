package com.peyzaj.peyzajtakipserver.Security;

import com.peyzaj.peyzajtakipserver.entity.User;
import io.jsonwebtoken.JwtException;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class JwtServiceTest {

    @Test
    void repodaYayimlanmisAnahtarReddedilir() {
        assertThatThrownBy(() -> new JwtService("degistir-bu-en-az-256-bit-uzunlugunda-rastgele-bir-anahtar-olmali", 1000))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    void anahtarYoksaHerBaslatmadaFarkliAnahtarUretilir() {
        User user = new User();
        user.setEmail("a@b.com");
        JwtService first = new JwtService("", 60_000);
        String token = first.generateToken(user);

        assertThat(first.extractUsername(token)).isEqualTo("a@b.com");
        assertThatThrownBy(() -> new JwtService("", 60_000).extractUsername(token)).isInstanceOf(JwtException.class);
    }
}
