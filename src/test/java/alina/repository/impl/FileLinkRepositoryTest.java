package alina.repository.impl;

import alina.entity.Link;
import org.junit.jupiter.api.*;

import java.io.File;
import java.lang.reflect.Field;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class FileLinkRepositoryTest {

    private Path tempDir;
    private String storagePath;

    @BeforeEach
    void setUp() throws Exception {
        tempDir = Files.createTempDirectory("alina-shortener-test-");
        storagePath = tempDir.resolve("links.json").toString();
    }

    @AfterEach
    void tearDown() throws Exception {
        // по-человечески чистим временные файлы
        // (даже если не удалится — это не критично)
        try {
            Files.walk(tempDir)
                    .sorted((a, b) -> b.compareTo(a))
                    .forEach(p -> {
                        try { Files.deleteIfExists(p); } catch (Exception ignored) {}
                    });
        } catch (Exception ignored) {}
    }

    @Test
    void saveAndFindByCode_shouldReturnLink() {
        FileLinkRepository repo = new FileLinkRepository(storagePath);

        Link link = makeLink(
                UUID.randomUUID(),
                "https://example.com",
                "abc12345",
                Instant.now(),
                Instant.now().plusSeconds(3600),
                10,
                0
        );

        repo.save(link);

        Optional<Link> loaded = repo.findByCode("abc12345");
        assertTrue(loaded.isPresent(), "Ссылка должна находиться по коду");
        assertEquals("https://example.com", getStringField(loaded.get(), "originalUrl"));
    }

    @Test
    void existsCode_shouldBeTrueAfterSave() {
        FileLinkRepository repo = new FileLinkRepository(storagePath);

        Link link = makeLink(UUID.randomUUID(), "https://a.ru", "ZZZ999", Instant.now(), Instant.now().plusSeconds(10), 5, 0);
        assertFalse(repo.existsCode("ZZZ999"));

        repo.save(link);

        assertTrue(repo.existsCode("ZZZ999"));
    }

    @Test
    void deleteByCode_shouldRemoveLink() {
        FileLinkRepository repo = new FileLinkRepository(storagePath);

        Link link = makeLink(UUID.randomUUID(), "https://b.ru", "DEL111", Instant.now(), Instant.now().plusSeconds(10), 5, 0);
        repo.save(link);

        repo.deleteByCode("DEL111");

        assertTrue(repo.findByCode("DEL111").isEmpty(), "После удаления ссылка не должна находиться");
    }

    @Test
    void findByOwner_shouldReturnOnlyOwnersLinks() {
        FileLinkRepository repo = new FileLinkRepository(storagePath);

        UUID owner1 = UUID.randomUUID();
        UUID owner2 = UUID.randomUUID();

        repo.save(makeLink(owner1, "https://1.ru", "C1", Instant.now(), Instant.now().plusSeconds(100), 10, 0));
        repo.save(makeLink(owner1, "https://2.ru", "C2", Instant.now(), Instant.now().plusSeconds(100), 10, 0));
        repo.save(makeLink(owner2, "https://3.ru", "C3", Instant.now(), Instant.now().plusSeconds(100), 10, 0));

        List<Link> list = repo.findByOwner(owner1);

        assertEquals(2, list.size(), "У владельца должно быть 2 ссылки");
        assertTrue(list.stream().allMatch(l -> getUuidField(l, "ownerUuid").equals(owner1)));
    }

    @Test
    void findExpired_shouldReturnOnlyExpired() {
        FileLinkRepository repo = new FileLinkRepository(storagePath);

        Instant now = Instant.now();

        repo.save(makeLink(UUID.randomUUID(), "https://alive.ru", "ALIVE", now.minusSeconds(10), now.plusSeconds(3600), 10, 0));
        repo.save(makeLink(UUID.randomUUID(), "https://dead.ru", "DEAD", now.minusSeconds(3600), now.minusSeconds(5), 10, 0));

        List<Link> expired = repo.findExpired(now);

        assertEquals(1, expired.size(), "Должна быть ровно 1 истёкшая ссылка");
        assertEquals("DEAD", getStringField(expired.get(0), "code"));
    }

    @Test
    void shouldPersistToDisk_andLoadOnNextStart() {
        // 1) первый запуск - сохраняем
        FileLinkRepository repo1 = new FileLinkRepository(storagePath);

        UUID owner = UUID.randomUUID();
        repo1.save(makeLink(owner, "https://persist.ru", "PERSIST", Instant.now(), Instant.now().plusSeconds(1000), 10, 0));

        // 2) второй запуск - читаем из файла
        FileLinkRepository repo2 = new FileLinkRepository(storagePath);

        Optional<Link> loaded = repo2.findByCode("PERSIST");
        assertTrue(loaded.isPresent(), "Ссылка должна загрузиться из файла после перезапуска репозитория");
    }

    @Test
    void corruptedJson_shouldNotCrash_andShouldResetStorage() throws Exception {
        // записываем заведомо битый JSON
        Files.writeString(Path.of(storagePath), "{ this is broken json ");

        // репозиторий не должен падать
        FileLinkRepository repo = new FileLinkRepository(storagePath);

        // файл должен стать валидным (как минимум он читается)
        String content = Files.readString(Path.of(storagePath)).trim();
        assertTrue(content.startsWith("["), "После восстановления файл должен быть JSON-массивом");
    }

    @Test
    void unknownFieldsInJson_shouldNotCrash() throws Exception {
        // валидный JSON, но с лишним полем exhausted, как у тебя раньше было
        String json = """
                [
                  {
                    "id": "00000000-0000-0000-0000-000000000001",
                    "ownerUuid": "00000000-0000-0000-0000-000000000002",
                    "originalUrl": "https://unknown-field.ru",
                    "code": "UNK1",
                    "createdAt": "2026-01-01T00:00:00Z",
                    "expiresAt": "2027-01-01T00:00:00Z",
                    "maxClicks": 10,
                    "clicksUsed": 0,
                    "status": "ACTIVE",
                    "exhausted": false
                  }
                ]
                """;
        Files.writeString(Path.of(storagePath), json);

        FileLinkRepository repo = new FileLinkRepository(storagePath);
        assertTrue(repo.findByCode("UNK1").isPresent(), "Ссылка должна загрузиться даже с лишними полями");
    }
    @Test
    void findExpired_whenNoExpired_shouldReturnEmpty() {
        FileLinkRepository repo = new FileLinkRepository(storagePath);

        Instant now = Instant.now();
        repo.save(makeLink(UUID.randomUUID(), "https://alive1.ru", "A1", now, now.plusSeconds(1000), 10, 0));
        repo.save(makeLink(UUID.randomUUID(), "https://alive2.ru", "A2", now, now.plusSeconds(5), 10, 0));

        List<Link> expired = repo.findExpired(now);
        assertTrue(expired.isEmpty(), "Если нет истёкших ссылок, список должен быть пустым");
    }

    @Test
    void findExpired_whenMultipleExpired_shouldReturnAllExpired() {
        FileLinkRepository repo = new FileLinkRepository(storagePath);

        Instant now = Instant.now();
        repo.save(makeLink(UUID.randomUUID(), "https://dead1.ru", "D1", now.minusSeconds(100), now.minusSeconds(10), 10, 0));
        repo.save(makeLink(UUID.randomUUID(), "https://dead2.ru", "D2", now.minusSeconds(100), now.minusSeconds(1), 10, 0));
        repo.save(makeLink(UUID.randomUUID(), "https://alive.ru", "AL", now.minusSeconds(1), now.plusSeconds(1000), 10, 0));

        List<Link> expired = repo.findExpired(now);
        assertEquals(2, expired.size());
        assertTrue(expired.stream().anyMatch(l -> getStringField(l, "code").equals("D1")));
        assertTrue(expired.stream().anyMatch(l -> getStringField(l, "code").equals("D2")));
    }

    @Test
    void save_sameCode_shouldOverwrite() {
        FileLinkRepository repo = new FileLinkRepository(storagePath);

        UUID owner = UUID.randomUUID();
        Instant now = Instant.now();

        repo.save(makeLink(owner, "https://first.ru", "SAME", now, now.plusSeconds(100), 10, 0));
        repo.save(makeLink(owner, "https://second.ru", "SAME", now, now.plusSeconds(100), 10, 0));

        Link loaded = repo.findByCode("SAME").orElseThrow();
        assertEquals("https://second.ru", getStringField(loaded, "originalUrl"));
    }

    @Test
    void delete_nonExisting_shouldNotCrash() {
        FileLinkRepository repo = new FileLinkRepository(storagePath);

        assertDoesNotThrow(() -> repo.deleteByCode("NOPE"));
        assertTrue(repo.findByCode("NOPE").isEmpty());
    }

    @Test
    void load_emptyFile_shouldBecomeArray() throws Exception {
        Files.writeString(Path.of(storagePath), "");
        FileLinkRepository repo = new FileLinkRepository(storagePath);

        // репозиторий жив
        assertTrue(repo.findByCode("anything").isEmpty());

        // файл стал валидным
        String content = Files.readString(Path.of(storagePath)).trim();
        assertEquals("[]", content, "Пустой файл должен быть заменён на []");
    }

    @Test
    void shouldPersistMultipleLinks() {
        FileLinkRepository repo1 = new FileLinkRepository(storagePath);

        UUID owner = UUID.randomUUID();
        Instant now = Instant.now();

        repo1.save(makeLink(owner, "https://1.ru", "M1", now, now.plusSeconds(1000), 10, 0));
        repo1.save(makeLink(owner, "https://2.ru", "M2", now, now.plusSeconds(1000), 10, 0));
        repo1.save(makeLink(owner, "https://3.ru", "M3", now, now.plusSeconds(1000), 10, 0));

        FileLinkRepository repo2 = new FileLinkRepository(storagePath);

        assertTrue(repo2.findByCode("M1").isPresent());
        assertTrue(repo2.findByCode("M2").isPresent());
        assertTrue(repo2.findByCode("M3").isPresent());
    }

    @Test
    void findByOwner_whenNone_shouldReturnEmpty() {
        FileLinkRepository repo = new FileLinkRepository(storagePath);

        UUID owner = UUID.randomUUID();
        List<Link> list = repo.findByOwner(owner);

        assertNotNull(list);
        assertTrue(list.isEmpty(), "Если у пользователя нет ссылок, должен вернуться пустой список");
    }

    @Test
    void existsCode_onEmptyRepo_shouldBeFalse() {
        FileLinkRepository repo = new FileLinkRepository(storagePath);
        assertFalse(repo.existsCode("X"));
    }
    // ---------------- helpers ----------------

    private Link makeLink(UUID ownerUuid,
                          String originalUrl,
                          String code,
                          Instant createdAt,
                          Instant expiresAt,
                          int maxClicks,
                          int clicksUsed) {
        try {
            Link link = Link.class.getDeclaredConstructor().newInstance();

            setField(link, "id", UUID.randomUUID());
            setField(link, "ownerUuid", ownerUuid);
            setField(link, "originalUrl", originalUrl);
            setField(link, "code", code);
            setField(link, "createdAt", createdAt);
            setField(link, "expiresAt", expiresAt);
            setField(link, "maxClicks", maxClicks);
            setField(link, "clicksUsed", clicksUsed);

            // если есть поле status - попробуем поставить ACTIVE
            trySetEnum(link, "status", "ACTIVE");

            return link;
        } catch (Exception e) {
            throw new RuntimeException("Не смогла создать Link для теста: " + e.getMessage(), e);
        }
    }

    private void setField(Object obj, String fieldName, Object value) throws Exception {
        Field f = obj.getClass().getDeclaredField(fieldName);
        f.setAccessible(true);
        f.set(obj, value);
    }

    private void trySetEnum(Object obj, String fieldName, String enumConst) {
        try {
            Field f = obj.getClass().getDeclaredField(fieldName);
            f.setAccessible(true);
            Class<?> type = f.getType();
            if (type.isEnum()) {
                Object val = Enum.valueOf((Class<Enum>) type, enumConst);
                f.set(obj, val);
            }
        } catch (Exception ignored) {}
    }

    private String getStringField(Object obj, String fieldName) {
        try {
            Field f = obj.getClass().getDeclaredField(fieldName);
            f.setAccessible(true);
            Object v = f.get(obj);
            return v == null ? null : v.toString();
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }

    private UUID getUuidField(Object obj, String fieldName) {
        try {
            Field f = obj.getClass().getDeclaredField(fieldName);
            f.setAccessible(true);
            return (UUID) f.get(obj);
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }
}
