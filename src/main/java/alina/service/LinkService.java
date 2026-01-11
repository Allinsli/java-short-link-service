package alina.service;

import alina.config.AppConfig;
import alina.entity.Link;
import alina.entity.LinkStatus;
import alina.repository.LinkRepository;
import alina.util.Base62;
import alina.util.UrlValidator;

import java.awt.*;
import java.net.URI;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

public class LinkService {
    private final LinkRepository repo;
    private final AppConfig config;
    private final Printer printer;

    public LinkService(LinkRepository repo, AppConfig config, Printer printer) {
        this.repo = repo;
        this.config = config;
        this.printer = printer;
    }

    public record CreateResult(UUID ownerUuid, String shortUrl, String code, Instant expiresAt, int maxClicks) {}

    public CreateResult create(String url, UUID ownerUuidOrNull, Integer maxClicksOrNull) {
        UrlValidator.validate(url);

        UUID ownerUuid = (ownerUuidOrNull == null) ? UUID.randomUUID() : ownerUuidOrNull;
        int maxClicks = (maxClicksOrNull == null) ? config.defaultMaxClicks() : Math.max(0, maxClicksOrNull);

        String code = generateUniqueCode();
        Instant now = Instant.now();
        Instant expiresAt = now.plus(config.ttl());

        Link link = new Link();
        link.id = UUID.randomUUID();
        link.ownerUuid = ownerUuid;
        link.originalUrl = url;
        link.code = code;
        link.createdAt = now;
        link.expiresAt = expiresAt;
        link.maxClicks = maxClicks;
        link.clicksUsed = 0;
        link.status = LinkStatus.ACTIVE;

        repo.save(link);

        return new CreateResult(ownerUuid, buildShortUrl(code), code, expiresAt, maxClicks);
    }

    public void open(String code) {
        Link link = repo.findByCode(code).orElseThrow(() -> new IllegalArgumentException("Link not found: " + code));
        Instant now = Instant.now();

        if (link.isExpired(now)) {
            link.status = LinkStatus.EXPIRED;
            repo.deleteByCode(code);
            printer.notifyUser("Срок жизни ссылки истёк и она удалена: " + buildShortUrl(code));
            throw new IllegalStateException("Link expired");
        }

        if (link.isExhausted() || link.status == LinkStatus.EXHAUSTED) {
            printer.notifyUser("Лимит переходов исчерпан: " + buildShortUrl(code));
            throw new IllegalStateException("Click limit exhausted");
        }

        link.clicksUsed++;
        if (link.isExhausted()) link.status = LinkStatus.EXHAUSTED;
        repo.save(link);

        openInBrowser(link.originalUrl);

        if (link.status == LinkStatus.EXHAUSTED) {
            printer.notifyUser("Лимит переходов исчерпан: " + buildShortUrl(code));
        }
    }

    public List<Link> list(UUID ownerUuid) {
        return repo.findByOwner(ownerUuid);
    }

    public void editLimit(UUID ownerUuid, String code, int newLimit) {
        Link link = repo.findByCode(code).orElseThrow(() -> new IllegalArgumentException("Link not found: " + code));
        ensureOwner(ownerUuid, link);

        link.maxClicks = Math.max(0, newLimit);
        if (link.isExhausted()) link.status = LinkStatus.EXHAUSTED;
        if (link.status == LinkStatus.EXHAUSTED && !link.isExhausted()) link.status = LinkStatus.ACTIVE;

        repo.save(link);
    }

    public void delete(UUID ownerUuid, String code) {
        Link link = repo.findByCode(code).orElseThrow(() -> new IllegalArgumentException("Link not found: " + code));
        ensureOwner(ownerUuid, link);
        repo.deleteByCode(code);
    }

    public int cleanupExpired() {
        Instant now = Instant.now();
        List<Link> expired = repo.findExpired(now);
        for (Link l : expired) {
            repo.deleteByCode(l.code);
            printer.notifyUser("Ссылка удалена по TTL: " + buildShortUrl(l.code));
        }
        return expired.size();
    }

    private void ensureOwner(UUID ownerUuid, Link link) {
        if (!link.ownerUuid.equals(ownerUuid)) {
            throw new SecurityException("Нельзя управлять чужой ссылкой (UUID не совпадает)");
        }
    }

    private String generateUniqueCode() {
        for (int i = 0; i < 20; i++) {
            String code = Base62.random(config.codeLength());
            if (!repo.existsCode(code)) return code;
        }
        throw new IllegalStateException("Failed to generate unique short code");
    }

    private String buildShortUrl(String code) {
        String domain = config.domain();
        return domain.endsWith("/") ? (domain + code) : (domain + "/" + code);
    }

    private void openInBrowser(String url) {
        try {
            if (!Desktop.isDesktopSupported()) {
                throw new IllegalStateException("Desktop is not supported on this platform");
            }
            Desktop.getDesktop().browse(new URI(url));
        } catch (Exception e) {
            throw new RuntimeException("Failed to open browser: " + e.getMessage(), e);
        }
    }
}
