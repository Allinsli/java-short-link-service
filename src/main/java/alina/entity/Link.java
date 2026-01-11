package alina.entity;

import java.time.Instant;
import java.util.UUID;

public class Link {
    public UUID id;
    public UUID ownerUuid;
    public String originalUrl;
    public String code;
    public Instant createdAt;
    public Instant expiresAt;

    public int maxClicks;   // 0 = unlimited
    public int clicksUsed;
    public LinkStatus status;

    public Link() {
        // пустой конструктор нужен для Jackson (чтение/запись JSON)
    }

    public boolean isExpired(Instant now) {
        return now.isAfter(expiresAt);
    }

    public boolean isExhausted() {
        return maxClicks > 0 && clicksUsed >= maxClicks;
    }
}
