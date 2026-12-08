package com.peyzaj.peyzajtakipserver.util;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import static org.assertj.core.api.Assertions.assertThat;

class TextSearchUtilTest {

    @ParameterizedTest
    @CsvSource({
            "Ağaçlar,       agac,         true",
            "Şimşir,        simsir,       true",
            "ZEYTİN AĞACI,  zeytin agaci, true",
            "IŞIK,          isik,         true",
            "Granit Küp Taş, kup tas,     true",
            "Selvi,         SELVİ,        true",
            "Defne,         xyz,          false"
    })
    void turkceKarakterDuyarsizIcerir(String text, String term, boolean expected) {
        assertThat(TextSearchUtil.containsIgnoringTurkish(text, term)).isEqualTo(expected);
    }

    @ParameterizedTest
    @CsvSource({"''", "'   '"})
    void bosAramaHerSeyiEslestirir(String term) {
        assertThat(TextSearchUtil.containsIgnoringTurkish("Defne", term)).isTrue();
        assertThat(TextSearchUtil.containsIgnoringTurkish("Defne", null)).isTrue();
    }

    @ParameterizedTest
    @CsvSource({"Ağaçlar, '  AGACLAR ', true", "Ağaçlar, Ağaç, false", "Döşeme  Taşları, doseme taslari, true"})
    void esitlik(String a, String b, boolean expected) {
        assertThat(TextSearchUtil.equalsIgnoringTurkish(a, b)).isEqualTo(expected);
    }
}
