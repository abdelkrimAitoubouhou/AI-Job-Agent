package com.jobagent.jobcollection.service;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class JobUrlNormalizerTest {

    @Test
    void shouldRemoveTrackingParametersFragmentAndTrailingSlash() {
        String result = JobUrlNormalizer.normalize(
            "HTTPS://Example.COM/jobs/123/?utm_source=linkedin&gclid=abc#apply"
        );

        assertEquals("https://example.com/jobs/123", result);
    }

    @Test
    void shouldKeepNonTrackingQueryParameters() {
        String result = JobUrlNormalizer.normalize(
            "https://example.com/jobs?id=123&sort=recent"
        );

        assertEquals("https://example.com/jobs?id=123&sort=recent", result);
    }

    @Test
    void shouldRejectInvalidProtocol() {
        assertThrows(
            IllegalArgumentException.class,
            () -> JobUrlNormalizer.normalize("ftp://example.com/jobs/123")
        );
    }
}
