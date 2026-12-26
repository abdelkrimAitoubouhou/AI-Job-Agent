package com.jobagent.jobcollection.service;

import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatusCode;
import org.springframework.stereotype.Component;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClientResponseException;

import java.io.IOException;
import java.io.InputStream;
import java.net.InetAddress;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.HashSet;
import java.util.Set;

@Component
public class JobSourceHttpClient {

    private static final int MAX_REDIRECTS = 5;
    private final HttpClient client = HttpClient.newBuilder()
        .connectTimeout(Duration.ofSeconds(5))
        .followRedirects(HttpClient.Redirect.NEVER)
        .build();

    public String getText(String url, String accept, int maxBytes) {
        String currentUrl = url;
        Set<String> visited = new HashSet<>();
        for (int redirect = 0; redirect <= MAX_REDIRECTS; redirect++) {
            URI uri = validatePublicUrl(currentUrl);
            currentUrl = uri.toString();
            if (!visited.add(currentUrl)) {
                throw new IllegalArgumentException("Job source URL contains a redirect loop.");
            }

            HttpRequest request = HttpRequest.newBuilder(uri)
                .timeout(Duration.ofSeconds(20))
                .header("User-Agent", "AI-Job-Agent/1.0")
                .header("Accept", accept)
                .GET()
                .build();

            HttpResponse<InputStream> response;
            try {
                response = client.send(request, HttpResponse.BodyHandlers.ofInputStream());
            } catch (InterruptedException ex) {
                Thread.currentThread().interrupt();
                throw new ResourceAccessException(
                    "Job source request was interrupted.", new IOException(ex)
                );
            } catch (IOException ex) {
                throw new ResourceAccessException("Unable to reach job source.", ex);
            }

            int status = response.statusCode();
            if (status >= 300 && status < 400) {
                closeQuietly(response.body());
                String location = response.headers().firstValue("Location").orElse(null);
                if (location == null) {
                    throw new IllegalArgumentException("Job source redirected without a destination.");
                }
                if (redirect == MAX_REDIRECTS) {
                    throw new IllegalArgumentException("Job source redirected too many times.");
                }
                currentUrl = uri.resolve(location).toString();
                continue;
            }

            try (InputStream body = response.body()) {
                byte[] content = readBounded(body, maxBytes);
                if (status < 200 || status >= 300) {
                    HttpHeaders headers = new HttpHeaders();
                    response.headers().map().forEach(headers::put);
                    throw new RestClientResponseException(
                        "Job source returned HTTP " + status,
                        HttpStatusCode.valueOf(status),
                        Integer.toString(status),
                        headers,
                        content,
                        response.headers().firstValue("Content-Type")
                            .map(JobSourceHttpClient::charset)
                            .orElse(StandardCharsets.UTF_8)
                    );
                }
                return new String(content, response.headers().firstValue("Content-Type")
                    .map(JobSourceHttpClient::charset)
                    .orElse(StandardCharsets.UTF_8));
            } catch (IOException ex) {
                throw new ResourceAccessException("Unable to read job source response.", ex);
            }
        }
        throw new IllegalArgumentException("Job source redirected too many times.");
    }

    private URI validatePublicUrl(String rawUrl) {
        URI uri = URI.create(JobUrlNormalizer.normalize(rawUrl));
        try {
            for (InetAddress address : InetAddress.getAllByName(uri.getHost())) {
                if (address.isLoopbackAddress() || address.isSiteLocalAddress()
                    || address.isLinkLocalAddress() || address.isAnyLocalAddress()
                    || address.isMulticastAddress()) {
                    throw new IllegalArgumentException("Private or local job source URLs are not allowed.");
                }
            }
        } catch (IOException ex) {
            throw new ResourceAccessException("Unable to resolve job source host.", ex);
        }
        return uri;
    }

    private byte[] readBounded(InputStream body, int maxBytes) throws IOException {
        byte[] content = body.readNBytes(maxBytes + 1);
        if (content.length > maxBytes) {
            throw new IllegalArgumentException("Job source response exceeds the configured size limit.");
        }
        return content;
    }

    private void closeQuietly(InputStream body) {
        try {
            body.close();
        } catch (IOException ignored) {
            // Closing a redirect body is best-effort; the next request is independent.
        }
    }

    private static Charset charset(String contentType) {
        for (String parameter : contentType.split(";")) {
            String value = parameter.trim();
            if (value.toLowerCase().startsWith("charset=")) {
                try {
                    return Charset.forName(value.substring("charset=".length()).replace("\"", ""));
                } catch (Exception ignored) {
                    return StandardCharsets.UTF_8;
                }
            }
        }
        return StandardCharsets.UTF_8;
    }
}
