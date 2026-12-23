package com.peyzaj.peyzajtakipserver;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.peyzaj.peyzajtakipserver.repository.NotificationRepository;
import com.peyzaj.peyzajtakipserver.service.ProjectService;
import com.peyzaj.peyzajtakipserver.service.StockReportService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.support.TransactionTemplate;

import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.request;

/** İş ve yetki kurallarını HTTP üzerinden, gerçek veritabanıyla denetler. */
class ApiRulesTest extends IntegrationTest {

    private record Reply(int status, JsonNode body) {
        long id() {
            return body.get("id").asLong();
        }
    }

    @Autowired
    private MockMvc mvc;
    @Autowired
    private ObjectMapper json;
    @Autowired
    private JdbcTemplate jdbc;
    @Autowired
    private ProjectService projectService;
    @Autowired
    private StockReportService stockReportService;
    @Autowired
    private NotificationRepository notificationRepository;
    @Autowired
    private TransactionTemplate tx;

    private String admin;
    private long ali;

    @BeforeEach
    void setUp() throws Exception {
        admin = token("admin@makpeyzaj.com", "admin123");
        ali = jdbc.queryForObject("select id from users where email = 'calisan@makpeyzaj.com'", Long.class);
    }

    @Test
    void calisanYalnizKendiAcikBakiminiTamamlar() throws Exception {
        long job = job(ali, "NONE").id();
        String aliToken = token("calisan@makpeyzaj.com", "1234");
        String zeynep = token("zeynep@makpeyzaj.com", "1234");

        assertThat(call("PATCH", "/api/projects/" + job + "/status?status=COMPLETED", zeynep, null).status()).isEqualTo(403);
        assertThat(call("POST", "/api/v1/treatments/" + job, zeynep, null).status()).isEqualTo(403);
        assertThat(call("PATCH", "/api/projects/" + job + "/status?status=COMPLETED", aliToken, null).status()).isEqualTo(200);
        assertThat(call("PATCH", "/api/projects/" + job + "/status?status=PLANNED", aliToken, null).status()).isEqualTo(409);
        assertThat(call("DELETE", "/api/projects/" + job, aliToken, null).status()).isEqualTo(403);
    }

    @Test
    void tekrarTamamlananPeriyodikBakimIkinciKezOlusturmaz() throws Exception {
        long job = job(ali, "WEEKLY").id();
        for (String status : List.of("COMPLETED", "PLANNED", "COMPLETED")) {
            call("PATCH", "/api/projects/" + job + "/status?status=" + status, admin, null);
        }
        assertThat(jdbc.queryForObject("select count(*) from projects where parent_project_id = ?", Long.class, job)).isEqualTo(1);
    }

    @Test
    void gecikenBakimTamamlanmazBirKezBildirilir() throws Exception {
        long job = job(ali, "WEEKLY").id();
        jdbc.update("update projects set scheduled_date_time = now() - interval '3 days' where id = ?", job);

        projectService.notifyOverdue();
        projectService.notifyOverdue();

        assertThat(jdbc.queryForObject("select status from projects where id = ?", String.class, job)).isEqualTo("PLANNED");
        assertThat(jdbc.queryForObject("select count(*) from notifications where project_id = ? and title = 'Bakım gecikti'",
                Long.class, job)).isEqualTo(1);
    }

    @Test
    void eskiEkrandanGelenMiktarStoguEzmez() throws Exception {
        long id = stock(20);
        call("PATCH", "/api/stocks/" + id + "/quantity", admin, Map.of("amount", -5));

        assertThat(call("PUT", "/api/stocks/" + id, admin, stockBody("Yeni " + id, Map.of("quantity", 21, "expectedQuantity", 20)))
                .status()).isEqualTo(409);
        assertThat(call("PATCH", "/api/stocks/" + id + "/quantity", admin, Map.of("amount", 1, "expectedQuantity", 20))
                .status()).isEqualTo(409);

        Reply renamed = call("PUT", "/api/stocks/" + id, admin, stockBody("Yeni " + id, Map.of()));
        assertThat(renamed.status()).isEqualTo(200);
        assertThat(renamed.body().get("quantity").asInt()).isEqualTo(15);
        assertThat(renamed.body().get("description").asText()).isEqualTo("not");
    }

    @Test
    void gunSonuRaporuKiminNeKadarEkleyipCikardiginiYoneticiyeBildirir() throws Exception {
        String staff = token("calisan@makpeyzaj.com", "1234");
        long id = stock(10);
        String url = "/api/stocks/" + id + "/quantity";
        assertThat(call("PATCH", url, staff, Map.of("amount", 5)).status()).isEqualTo(200);
        call("PATCH", url, staff, Map.of("amount", -3));
        call("PATCH", url, staff, Map.of("amount", -1));
        String product = jdbc.queryForObject("select name from product_types where id = ?", String.class, id);
        String aliName = jdbc.queryForObject("select full_name from users where id = ?", String.class, ali);
        jdbc.update("update stock_movements set insert_date_time = '2040-01-10 10:00' where product_type_id = ?", id);
        call("GET", "/api/settings/stock-defaults", admin, null); // ayar satırı oluşsun
        jdbc.update("update app_settings set last_stock_report_at = '2040-01-09 20:00'");

        stockReportService.sendDueReport(LocalDateTime.parse("2040-01-10T19:59")); // gün bitmedi
        assertThat(reports("10.01.2040")).isEmpty();
        stockReportService.sendDueReport(LocalDateTime.parse("2040-01-10T20:05"));
        stockReportService.sendDueReport(LocalDateTime.parse("2040-01-10T20:10")); // ikinci kez gönderilmez
        stockReportService.sendDueReport(LocalDateTime.parse("2040-01-12T09:00")); // hareketsiz gün

        long admins = jdbc.queryForObject("select count(*) from users where role = 'ADMIN' and is_active", Long.class);
        assertThat(reports("10.01.2040")).hasSize((int) admins).allSatisfy(m -> assertThat(m)
                .contains("Toplam: 15 eklendi, 4 çıkarıldı")
                .contains(aliName + ": 5 eklendi, 4 çıkarıldı\n• " + product + ": 5 eklendi, 4 çıkarıldı")
                .contains(": 10 eklendi\n• " + product + ": 10 eklendi"));
        assertThat(reports("11.01.2040")).isEmpty();
        assertThat(jdbc.queryForObject("select count(*) from notifications where user_id = ? and title like 'Gün sonu%'",
                Long.class, ali)).isZero();
    }

    private List<String> reports(String date) {
        return jdbc.queryForList("select message from notifications where title = ?", String.class,
                "Gün sonu stok raporu - " + date);
    }

    @Test
    void hasarKaydiKritikStokBildirimiOlusturur() throws Exception {
        long id = stock(20);
        assertThat(call("POST", "/api/v1/stock-logs/damage", admin, Map.of("productTypeId", id, "quantity", 15)).status()).isEqualTo(200);
        assertThat(jdbc.queryForObject("select count(*) from notifications where product_type_id = ? and user_id = ?",
                Long.class, id, ali)).isEqualTo(1);
    }

    @Test
    void pasifCalisanGirisYapamazVeAtanamaz() throws Exception {
        String email = UUID.randomUUID() + "@test.com";
        long id = user(email, "sifre1234").id();
        String token = token(email, "sifre1234");
        long job = job(id, "NONE").id();
        String active = "/api/users/" + id + "/active?active=";

        assertThat(call("PATCH", active + false, admin, null).status()).isEqualTo(409);
        call("DELETE", "/api/projects/" + job, admin, null);
        assertThat(call("PATCH", active + false, admin, null).body().get("isActive").asBoolean()).isFalse();

        assertThat(call("GET", "/api/projects", token, null).status()).isEqualTo(401);
        assertThat(login(email, "sifre1234", "10.0.0.9").status()).isEqualTo(400);
        assertThat(job(id, "NONE").status()).isEqualTo(400);
        call("PATCH", active + true, admin, null);
        assertThat(login(email, "sifre1234", "10.0.0.9").status()).isEqualTo(200);
    }

    @Test
    void gecersizEpostaVeZayifSifreReddedilir() throws Exception {
        assertThat(user("abc", "sifre1234").status()).isEqualTo(400);
        assertThat(user("a@b", "sifre1234").status()).isEqualTo(400);
        assertThat(user("a..b@test.com", "sifre1234").status()).isEqualTo(400);
        assertThat(user("ali.veli+" + UUID.randomUUID() + "@alt-alan.test.com", "sifre1234").status()).isEqualTo(201);
        assertThat(user("yeni@test.com", "1").status()).isEqualTo(400);
        assertThat(user("yeni@test.com", "rakamsizsifre").status()).isEqualTo(400);
        assertThat(call("PUT", "/api/users/" + ali + "/password", admin, Map.of("password", "rakamsizsifre")).status()).isEqualTo(400);
    }

    @Test
    void besHataliGiristenSonraAyniAdresKilitlenir() throws Exception {
        String email = UUID.randomUUID() + "@test.com";
        user(email, "sifre1234");
        for (int i = 0; i < 5; i++) {
            assertThat(login(email, "yanlis", "10.0.0.1").status()).isEqualTo(400);
        }
        assertThat(login(email, "sifre1234", "10.0.0.1").status()).isEqualTo(429);
        assertThat(login(email, "sifre1234", "10.0.0.2").status()).isEqualTo(200);
    }

    @Test
    void kayitUcuKapalidir() throws Exception {
        assertThat(call("POST", "/api/auth/register", null, Map.of()).status()).isEqualTo(401);
    }

    @Test
    void bildirimSiniriOkunmamislariGizlemezTemizlikSonBesiKorur() throws Exception {
        String email = UUID.randomUUID() + "@test.com";
        long id = user(email, "sifre1234").id();
        String token = token(email, "sifre1234");
        for (int i = 0; i < 8; i++) {
            job(id, "NONE");
        }
        List<Long> ids = ids(call("GET", "/api/notifications?limit=5", token, null));
        assertThat(ids).hasSize(8);
        // en eski hariç hepsi okundu: son 5 + okunmamış en eski
        call("PATCH", "/api/notifications/read?ids=" + String.join(",", ids.subList(0, 7).stream().map(String::valueOf).toList()), token, null);
        List<Long> expected = new ArrayList<>(ids.subList(0, 5));
        expected.add(ids.get(7));
        assertThat(ids(call("GET", "/api/notifications?limit=5", token, null))).isEqualTo(expected);
        assertThat(call("GET", "/api/notifications?limit=-1", token, null).status()).isEqualTo(400);

        jdbc.update("update notifications set insert_date_time = insert_date_time - interval '100 days' where user_id = ?", id);
        tx.executeWithoutResult(s -> notificationRepository.deleteReadBefore(LocalDateTime.now().minusDays(90)));
        assertThat(ids(call("GET", "/api/notifications", token, null))).isEqualTo(expected);
    }

    // ---------- yardımcılar ----------

    private Reply job(long userId, String period) throws Exception {
        return call("POST", "/api/projects", admin, Map.of("name", "Test", "assignedUserId", userId, "period", period,
                "scheduledDateTime", LocalDateTime.now().plusDays(1).withNano(0).toString()));
    }

    private Reply user(String email, String password) throws Exception {
        return call("POST", "/api/users", admin, Map.of("fullName", "Test", "email", email, "password", password, "role", "STAFF"));
    }

    private long stock(int quantity) throws Exception {
        return call("POST", "/api/stocks", admin, stockBody(UUID.randomUUID().toString(),
                Map.of("quantity", quantity, "description", "not"))).id();
    }

    private Map<String, Object> stockBody(String name, Map<String, Object> extra) {
        Map<String, Object> body = new java.util.HashMap<>(extra);
        body.put("name", name);
        body.put("minStockLevel", 10);
        body.put("categoryId", jdbc.queryForObject("select min(id) from category_types", Long.class));
        return body;
    }

    private static List<Long> ids(Reply reply) {
        List<Long> ids = new ArrayList<>();
        reply.body().forEach(n -> ids.add(n.get("id").asLong()));
        return ids;
    }

    private String token(String email, String password) throws Exception {
        return login(email, password, "10.1.1.1").body().get("token").asText();
    }

    private Reply login(String email, String password, String address) throws Exception {
        return send("POST", "/api/auth/login", null, Map.of("email", email, "password", password), address);
    }

    private Reply call(String method, String url, String token, Object body) throws Exception {
        return send(method, url, token, body, "127.0.0.1");
    }

    private Reply send(String method, String url, String token, Object body, String address) throws Exception {
        var request = request(HttpMethod.valueOf(method), url).with(r -> {
            r.setRemoteAddr(address);
            return r;
        });
        if (token != null) {
            request.header("Authorization", "Bearer " + token);
        }
        if (body != null) {
            request.contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsString(body));
        }
        MockHttpServletResponse response = mvc.perform(request).andReturn().getResponse();
        String text = response.getContentAsString(StandardCharsets.UTF_8);
        return new Reply(response.getStatus(), text.isEmpty() ? null : json.readTree(text));
    }
}
