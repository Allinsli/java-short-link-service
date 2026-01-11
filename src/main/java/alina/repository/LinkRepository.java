package alina.repository;

import alina.entity.Link;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface LinkRepository {
    void save(Link link);
    Optional<Link> findByCode(String code);
    List<Link> findByOwner(UUID ownerUuid);
    boolean existsCode(String code);
    void deleteByCode(String code);
    List<Link> findExpired(Instant now);
}
