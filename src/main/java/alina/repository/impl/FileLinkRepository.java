package alina.repository.impl;

import alina.entity.Link;
import alina.repository.LinkRepository;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;

import java.io.File;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;
import java.time.Instant;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

public class FileLinkRepository implements LinkRepository {

    private final File file;

    private final ObjectMapper mapper = new ObjectMapper()
            .registerModule(new JavaTimeModule())
            // ВАЖНО: чтобы Instant писался строкой, а не числом
            .disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS)
            // Если вдруг в json есть лишние поля — не падать
            .configure(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES, false);

    private final Map<String, Link> byCode = new ConcurrentHashMap<>();

    public FileLinkRepository(String storageFilePath) {
        this.file = new File(storageFilePath);
        loadFromDisk();
    }

    @Override
    public synchronized void save(Link link) {
        byCode.put(link.code, link);
        persist();
    }

    @Override
    public Optional<Link> findByCode(String code) {
        return Optional.ofNullable(byCode.get(code));
    }

    @Override
    public List<Link> findByOwner(UUID ownerUuid) {
        ArrayList<Link> result = new ArrayList<>();
        for (Link l : byCode.values()) {
            if (l.ownerUuid != null && l.ownerUuid.equals(ownerUuid)) {
                result.add(l);
            }
        }
        result.sort(Comparator.comparing((Link l) -> l.createdAt).reversed());
        return result;
    }

    @Override
    public boolean existsCode(String code) {
        return byCode.containsKey(code);
    }

    @Override
    public synchronized void deleteByCode(String code) {
        byCode.remove(code);
        persist();
    }

    @Override
    public List<Link> findExpired(Instant now) {
        ArrayList<Link> result = new ArrayList<>();
        for (Link l : byCode.values()) {
            if (l.expiresAt != null && now.isAfter(l.expiresAt)) {
                result.add(l);
            }
        }
        return result;
    }

    // ===================== disk =====================

    private void loadFromDisk() {
        try {
            if (!file.exists()) {
                File parent = file.getParentFile();
                if (parent != null) parent.mkdirs();
                // создаём корректный пустой файл
                Files.writeString(file.toPath(), "[]");
                return;
            }

            byte[] bytes = Files.readAllBytes(file.toPath());
            if (bytes.length == 0) {
                Files.writeString(file.toPath(), "[]");
                return;
            }

            try {
                List<Link> list = mapper.readValue(bytes, new TypeReference<List<Link>>() {});
                byCode.clear();
                for (Link l : list) {
                    if (l != null && l.code != null && !l.code.isBlank()) {
                        byCode.put(l.code, l);
                    }
                }
            } catch (Exception brokenJson) {
                System.out.println("NOTIFY: storage file is corrupted, resetting to empty. File: " + file.getPath());

                // сохраняем битую копию
                File backup = new File(file.getPath() + ".broken");
                Files.copy(file.toPath(), backup.toPath(), StandardCopyOption.REPLACE_EXISTING);

                byCode.clear();
                Files.writeString(file.toPath(), "[]");
            }

        } catch (Exception e) {
            throw new RuntimeException("Failed to load storage file: " + e.getMessage(), e);
        }
    }

    private synchronized void persist() {
        try {
            File parent = file.getParentFile();
            if (parent != null) parent.mkdirs();

            // атомарная запись: сначала tmp, потом move
            File tmp = new File(file.getPath() + ".tmp");
            mapper.writerWithDefaultPrettyPrinter().writeValue(tmp, new ArrayList<>(byCode.values()));
            Files.move(tmp.toPath(), file.toPath(), StandardCopyOption.REPLACE_EXISTING);
        } catch (Exception e) {
            throw new RuntimeException("Failed to save storage file: " + e.getMessage(), e);
        }
    }
}
