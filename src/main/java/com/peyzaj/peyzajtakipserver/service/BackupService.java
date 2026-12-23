package com.peyzaj.peyzajtakipserver.service;

import com.peyzaj.peyzajtakipserver.exception.ConflictException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

/**
 * Tüm veritabanını (şema, kayıtlar, sayaçlar, Flyway geçmişi) boş bir PostgreSQL'e yüklenebilen tek SQL
 * betiği olarak verir. Yapı katalogdan okunur; yeni tablo veya sütun eklenince burada değişiklik gerekmez.
 */
@Service
public class BackupService {

    /** Eklentilere (extension) ait olmayan tablo, dizin ve sayaçlar (pg_class c). */
    private static final String NOT_EXTENSION =
            " and not exists (select 1 from pg_depend e where e.objid = c.oid and e.deptype = 'e')";

    private final JdbcTemplate jdbc;

    public BackupService(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    /** REPEATABLE_READ: yedek alınırken yapılan kayıtlar tablolar arasında tutarsızlık oluşturmaz. */
    @Transactional(readOnly = true, isolation = Isolation.REPEATABLE_READ)
    public String createBackup() {
        rejectUnsupportedObjects();

        StringBuilder sql = new StringBuilder();
        sql.append("-- MAK PEYZAJ veritabanı yedeği, ").append(LocalDateTime.now().withNano(0)).append('\n');
        sql.append("""
                -- Boş bir veritabanına yükleyin: psql -v ON_ERROR_STOP=1 -d <veritabani> -f <bu dosya>
                BEGIN;
                SET LOCAL client_encoding = 'UTF8';
                SET LOCAL standard_conforming_strings = on;
                SET LOCAL search_path = public;

                """);

        appendStandaloneSequences(sql);
        List<Map<String, Object>> tables = jdbc.queryForList("""
                select c.oid::bigint as oid, quote_ident(c.relname) as name
                from pg_class c
                where c.relnamespace = 'public'::regnamespace and c.relkind = 'r'
                """ + NOT_EXTENSION + " order by c.relname");
        for (Map<String, Object> table : tables) {
            appendTable(sql, (Long) table.get("oid"), (String) table.get("name"));
        }
        // Yabancı anahtarlar kayıtlardan sonra eklenir, böylece tablo sırası önemli olmaz.
        appendConstraints(sql, false);
        appendConstraints(sql, true);
        appendIndexes(sql);
        appendSequenceValues(sql);

        return sql.append("\nCOMMIT;\n-- Yedek sonu\n").toString();
    }

    /** Eksik bir yedeği sessizce vermek yerine durur. */
    private void rejectUnsupportedObjects() {
        List<String> unsupported = jdbc.queryForList("""
                select c.relname::text from pg_class c
                where c.relnamespace = 'public'::regnamespace
                  and (c.relkind in ('v', 'm', 'p', 'f') or c.relispartition or c.relrowsecurity)
                """ + NOT_EXTENSION + """
                 union all
                select t.tgname::text from pg_trigger t join pg_class c on c.oid = t.tgrelid
                where c.relnamespace = 'public'::regnamespace and not t.tgisinternal
                union all
                select p.proname::text from pg_proc p where p.pronamespace = 'public'::regnamespace
                  and not exists (select 1 from pg_depend e where e.objid = p.oid and e.deptype = 'e')
                union all
                select t.typname::text from pg_type t
                where t.typnamespace = 'public'::regnamespace and t.typtype in ('e', 'd', 'r')
                  and not exists (select 1 from pg_depend e where e.objid = t.oid and e.deptype = 'e')
                union all
                select a.attname::text from pg_attribute a join pg_class c on c.oid = a.attrelid
                where c.relnamespace = 'public'::regnamespace and a.attgenerated <> '' and not a.attisdropped
                """, String.class);
        if (!unsupported.isEmpty()) {
            throw new ConflictException("Yedek alınamadı, desteklenmeyen veritabanı nesneleri var: "
                    + String.join(", ", unsupported) + ". pg_dump kullanın.");
        }
    }

    private void appendStandaloneSequences(StringBuilder sql) {
        jdbc.query("""
                select 'CREATE SEQUENCE ' || quote_ident(c.relname) || ' AS ' || format_type(s.seqtypid, null)
                       || ' INCREMENT BY ' || s.seqincrement || ' MINVALUE ' || s.seqmin || ' MAXVALUE ' || s.seqmax
                       || ' START WITH ' || s.seqstart || case when s.seqcycle then ' CYCLE' else '' end || ';'
                from pg_sequence s join pg_class c on c.oid = s.seqrelid
                where c.relnamespace = 'public'::regnamespace
                  and not exists (select 1 from pg_depend d where d.objid = c.oid and d.deptype in ('i', 'e'))
                order by c.relname
                """, rs -> {
            sql.append(rs.getString(1)).append('\n');
        });
    }

    /**
     * Tablo ve sütun adı parametre olarak verilemez. Adlar kullanıcıdan değil katalogdan gelir ve
     * quote_ident ile tırnaklanır; bu yüzden SQL enjeksiyonu mümkün değildir.
     */
    @SuppressWarnings("java:S2077")
    private void appendTable(StringBuilder sql, Long oid, String table) {
        List<Map<String, Object>> columns = jdbc.queryForList("""
                select quote_ident(a.attname) as name,
                       quote_ident(a.attname) || ' ' || format_type(a.atttypid, a.atttypmod)
                       || case when a.attidentity <> '' then
                              ' GENERATED ' || case a.attidentity when 'a' then 'ALWAYS' else 'BY DEFAULT' end
                              || ' AS IDENTITY (SEQUENCE NAME ' || seq.name || ' START WITH ' || seq.seqstart
                              || ' INCREMENT BY ' || seq.seqincrement || ')'
                          when d.adbin is not null then ' DEFAULT ' || pg_get_expr(d.adbin, d.adrelid)
                          else '' end
                       || case when a.attnotnull then ' NOT NULL' else '' end as definition
                from pg_attribute a
                left join pg_attrdef d on d.adrelid = a.attrelid and d.adnum = a.attnum
                left join lateral (
                    select quote_ident(sc.relname) as name, s.seqstart, s.seqincrement
                    from pg_depend dep join pg_class sc on sc.oid = dep.objid join pg_sequence s on s.seqrelid = sc.oid
                    where dep.refobjid = a.attrelid and dep.refobjsubid = a.attnum and dep.deptype = 'i'
                ) seq on true
                where a.attrelid = ?::oid and a.attnum > 0 and not a.attisdropped
                order by a.attnum
                """, oid);
        List<String> names = columns.stream().map(c -> (String) c.get("name")).toList();
        List<String> definitions = columns.stream().map(c -> "    " + c.get("definition")).toList();
        sql.append("\nCREATE TABLE ").append(table).append(" (\n")
                .append(String.join(",\n", definitions)).append("\n);\n");
        if (names.isEmpty()) {
            return;
        }

        // Değerleri PostgreSQL'in kendisi tırnaklar; tür bilgisi hedef sütundan gelir.
        String values = String.join(" || ', ' || ", names.stream().map(n -> "quote_nullable(" + n + "::text)").toList());
        String insert = "INSERT INTO " + table + " (" + String.join(", ", names) + ") OVERRIDING SYSTEM VALUE VALUES (";
        jdbc.query("select " + values + " from " + table + " order by 1", rs -> {
            sql.append(insert).append(rs.getString(1)).append(");\n");
        });
    }

    private void appendConstraints(StringBuilder sql, boolean foreignKeys) {
        sql.append('\n');
        jdbc.query("""
                select 'ALTER TABLE ' || quote_ident(c.relname) || ' ADD CONSTRAINT ' || quote_ident(k.conname)
                       || ' ' || pg_get_constraintdef(k.oid) || ';'
                from pg_constraint k join pg_class c on c.oid = k.conrelid
                where c.relnamespace = 'public'::regnamespace and c.relkind = 'r'
                  and k.contype in ('p', 'u', 'c', 'x', 'f') and (k.contype = 'f') = ?
                """ + NOT_EXTENSION + " order by c.relname, k.conname", rs -> {
            sql.append(rs.getString(1)).append('\n');
        }, foreignKeys);
    }

    private void appendIndexes(StringBuilder sql) {
        sql.append('\n');
        jdbc.query("""
                select pg_get_indexdef(i.indexrelid) || ';'
                from pg_index i join pg_class c on c.oid = i.indrelid
                where c.relnamespace = 'public'::regnamespace and c.relkind = 'r'
                  and not exists (select 1 from pg_constraint k where k.conindid = i.indexrelid
                                  and k.contype in ('p', 'u', 'x'))
                """ + NOT_EXTENSION + " order by 1", rs -> {
            sql.append(rs.getString(1)).append('\n');
        });
    }

    private void appendSequenceValues(StringBuilder sql) {
        sql.append('\n');
        // last_value, sayaç hiç kullanılmadıysa null'dır
        jdbc.query("""
                select 'SELECT setval(' || quote_literal(quote_ident(c.relname)) || ', '
                       || coalesce(s.last_value, s.start_value) || ', ' || (s.last_value is not null) || ');'
                from pg_sequences s join pg_class c on c.relname = s.sequencename
                where s.schemaname = 'public' and c.relnamespace = 'public'::regnamespace and c.relkind = 'S'
                """ + NOT_EXTENSION + " order by c.relname", rs -> {
            sql.append(rs.getString(1)).append('\n');
        });
    }
}
