package com.peyzaj.peyzajtakipserver.util;

import java.text.Normalizer;
import java.util.Locale;
import java.util.regex.Pattern;

/**
 * Türkçe karakter ve büyük/küçük harf duyarsız metin karşılaştırma.
 * "Ağaçlar", "AGACLAR" ve "agaclar" aynı kabul edilir; "Şimşir" -> "simsir", "IŞIK" -> "isik".
 * Veritabanı collation/extension gerektirmeden Java tarafında çalışır.
 */
public final class TextSearchUtil {

    private static final Pattern COMBINING_MARKS = Pattern.compile("\\p{M}+");
    private static final Pattern WHITESPACE = Pattern.compile("\\s+");

    private TextSearchUtil() {
    }

    public static String normalize(String text) {
        if (text == null) {
            return "";
        }
        String s = text
                .replace('İ', 'i').replace('I', 'i').replace('ı', 'i')
                .replace('Ğ', 'g').replace('ğ', 'g')
                .replace('Ü', 'u').replace('ü', 'u')
                .replace('Ş', 's').replace('ş', 's')
                .replace('Ö', 'o').replace('ö', 'o')
                .replace('Ç', 'c').replace('ç', 'c');
        s = Normalizer.normalize(s, Normalizer.Form.NFD);
        s = COMBINING_MARKS.matcher(s).replaceAll("");
        s = WHITESPACE.matcher(s.trim()).replaceAll(" ");
        return s.toLowerCase(Locale.ROOT);
    }

    /** term boşsa true; aksi halde normalize edilmiş text, normalize edilmiş term'i içeriyor mu. */
    public static boolean containsIgnoringTurkish(String text, String term) {
        String t = normalize(term);
        return t.isEmpty() || normalize(text).contains(t);
    }

    public static boolean equalsIgnoringTurkish(String a, String b) {
        return normalize(a).equals(normalize(b));
    }
}
