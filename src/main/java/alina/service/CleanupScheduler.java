package alina.service;

import java.time.Duration;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

public class CleanupScheduler {
    private final LinkService service;
    private final Duration interval;
    private ScheduledExecutorService executor;

    public CleanupScheduler(LinkService service, Duration interval) {
        this.service = service;
        this.interval = (interval == null || interval.isZero() || interval.isNegative())
                ? Duration.ofSeconds(30)
                : interval;
    }

    public void start() {
        executor = Executors.newSingleThreadScheduledExecutor(r -> {
            Thread t = new Thread(r, "ttl-cleanup");
            t.setDaemon(true);
            return t;
        });

        long ms = interval.toMillis();
        executor.scheduleAtFixedRate(service::cleanupExpired, ms, ms, TimeUnit.MILLISECONDS);
    }

    public void stop() {
        if (executor != null) executor.shutdownNow();
    }
}
