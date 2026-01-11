package alina.util;

import java.net.URI;

public final class UrlValidator {
    private UrlValidator() {}

    public static void validate(String url) {
        try {
            URI u = new URI(url);
            String scheme = u.getScheme();
            if (scheme == null || (!scheme.equalsIgnoreCase("http") && !scheme.equalsIgnoreCase("https"))) {
                throw new IllegalArgumentException("URL must start with http:// or https://");
            }
            if (u.getHost() == null) throw new IllegalArgumentException("URL host is missing");
        } catch (Exception e) {
            throw new IllegalArgumentException("Invalid URL: " + e.getMessage(), e);
        }
    }
}