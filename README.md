# peyzaj-takip-server

MAK PEYZAJ stok ve bakım takip uygulamasının Spring Boot API'si (Java 21, PostgreSQL).

## Çalıştırma
```
SEED_DEMO_DATA=true ./mvnw spring-boot:run   # geliştirme
./mvnw test                                  # geçici PostgreSQL kullanır, kendi veritabanınıza dokunmaz
```

| Ortam değişkeni | Açıklama |
|---|---|
| `DB_URL`, `DB_USERNAME`, `DB_PASSWORD` | Varsayılan `jdbc:postgresql://localhost:5432/peyzaj_takip`, `postgres` / `postgres` |
| `JWT_SECRET` | **Canlıda zorunlu**, en az 32 karakter (`openssl rand -base64 48`). Boşsa her açılışta geçici anahtar üretilir ve oturumlar kapanır. |
| `ADMIN_EMAIL`, `ADMIN_PASSWORD` | Hiç kullanıcı yokken ilk yöneticiyi oluşturur |
| `SEED_DEMO_DATA` | `true` ise şifreleri herkesçe bilinen demo hesapları oluşturur. Canlıda kullanmayın. |
| `STOCK_REPORT_TIME` | Yöneticilere gün sonu stok raporunun gönderildiği saat, varsayılan `20:00`. Sunucunun saat dilimi kullanılır (Türkiye için `TZ=Europe/Istanbul`). |
| `SHOW_SQL` | SQL günlüğü, varsayılan `false` |

## Render'a yükleme
Kökteki `Dockerfile` kullanılır. Mevcut veritabanı ilk açılışta kendiliğinden yükseltilir; **önce `pg_dump` ile yedek alın**.
Ortam değişkenleri: `DB_URL` (`jdbc:postgresql://...` biçiminde), `DB_USERNAME`, `DB_PASSWORD`, `JWT_SECRET`,
`TZ=Europe/Istanbul`. `DDL_AUTO` ve `SEED_DEMO_DATA` tanımlamayın.

## Veritabanı şeması
Şema `src/main/resources/db/migration` altındaki Flyway dosyalarıyla değişir; Hibernate yalnızca doğrular.
Entity değiştirdiğinizde yeni bir `V<n>__aciklama.sql` ekleyin, uygulanmış dosyaları değiştirmeyin.
Flyway öncesi veritabanları ilk açılışta V1 kabul edilir ve sonraki geçişler uygulanır; önce yedek alın.

## Yedek alma ve veritabanı taşıma
Yönetici, uygulamada **Ayarlar > Veritabanı yedeği > Yedek al** ile (veya `GET /api/backup`) tüm veritabanını tek `.sql`
dosyası olarak indirir: şema, bütün kayıtlar, id sayaçları ve Flyway geçmişi. Sunucuda `pg_dump` gerekmez.

Yeni sunucuya yükleme (backend'i yeni veritabanıyla **ilk kez açmadan önce**, veritabanı boşken):
```
createdb peyzaj_takip
psql -v ON_ERROR_STOP=1 -d peyzaj_takip -f makpeyzaj-yedek-....sql
```
Yükleme tek işlemde yapılır; hata olursa hiçbir şey yazılmaz. Ardından backend'i yeni `DB_URL` ile başlatın.
Dosya kişisel bilgileri ve şifre özetlerini içerir; güvenli yerde saklayın, git'e eklemeyin.

## Lisans

Kaynak kod [MIT lisansı](LICENSE) ile sunulur. MAK Peyzaj adı ve logosu, müşteri verileri ve `Doc` klasöründeki belgeler bu lisansın kapsamı dışındadır.
