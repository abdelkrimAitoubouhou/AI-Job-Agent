package com.jobagent.jobcollection.service;

import java.net.URI;
import java.net.URISyntaxException;
import java.util.List;
import java.util.Locale;

public final class JobUrlNormalizer {

    private static final List<String> TRACKING_PARAMETERS = List.of(
        "utm_source", "utm_medium", "utm_campaign", "utm_term", "utm_content",
        "fbclid", "gclid"
    );

    private JobUrlNormalizer() {}

    public static String normalize(String rawUrl) {
        if (rawUrl == null || rawUrl.isBlank()) return null;
        try {
            URI uri = new URI(rawUrl.trim());
            if (!"http".equalsIgnoreCase(uri.getScheme())
                && !"https".equalsIgnoreCase(uri.getScheme())) {
                throw new IllegalArgumentException("Source URL must use HTTP or HTTPS.");
            }
            if (uri.getHost() == null || uri.getHost().isBlank()) {
                throw new IllegalArgumentException("Source URL must contain a valid host.");
            }

            String scheme = uri.getScheme().toLowerCase(Locale.ROOT);
            String host = uri.getHost().toLowerCase(Locale.ROOT);
            int port = uri.getPort();
            if ((scheme.equals("https") && port == 443) || (scheme.equals("http") && port == 80)) {
                port = -1;
            }
            String authority = port > 0
                ? host + ":" + port
                : host;
            String path = uri.getRawPath();
            if (path == null || path.isBlank()) path = "/";
            if (path.length() > 1 && path.endsWith("/")) path = path.substring(0, path.length() - 1);

            String query = removeTrackingParameters(uri.getRawQuery());
            return scheme + "://" + authority + path
                + (query == null || query.isBlank() ? "" : "?" + query);
        } catch (URISyntaxException ex) {
            throw new IllegalArgumentException("Source URL is invalid.");
        }
    }

    private static String removeTrackingParameters(String rawQuery) {
        if (rawQuery == null || rawQuery.isBlank()) return null;
        List<String> kept = new java.util.ArrayList<>();
        for (String parameter : rawQuery.split("&")) {
            String key = parameter.split("=", 2)[0].toLowerCase(Locale.ROOT);
            if (!TRACKING_PARAMETERS.contains(key)) kept.add(parameter);
        }
        return kept.isEmpty() ? null : String.join("&", kept);
    }
}
