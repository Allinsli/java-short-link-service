package alina.config;

import java.io.InputStream;
import java.time.Duration;
import java.util.Properties;

public record AppConfig(
        String domain,
        int codeLength,
        Duration ttl,
        Duration cleanupInterval,
        int defaultMaxClicks,
        String storageFile
) {
    public static AppConfig load() {
        try (InputStream is = AppConfig.class.getClassLoader().getResourceAsStream("application.properties")) {
            if (is == null) throw new IllegalStateException("application.properties not found");
            Properties p = new Properties();
            p.load(is);

            String domain = p.getProperty("app.domain", "clck.ru").trim();
            int codeLength = Integer.parseInt(p.getProperty("app.codeLength", "8").trim());
            Duration ttl = Duration.parse(p.getProperty("app.ttl", "PT24H").trim());
            Duration cleanupInterval = Duration.parse(p.getProperty("app.cleanupInterval", "PT30S").trim());
            int defaultMaxClicks = Integer.parseInt(p.getProperty("app.defaultMaxClicks", "10").trim());
            String storageFile = p.getProperty("app.storageFile", "./data/links.json").trim();

            return new AppConfig(domain, codeLength, ttl, cleanupInterval, defaultMaxClicks, storageFile);
        } catch (Exception e) {
            throw new RuntimeException("Failed to load config: " + e.getMessage(), e);
        }
    }
}
