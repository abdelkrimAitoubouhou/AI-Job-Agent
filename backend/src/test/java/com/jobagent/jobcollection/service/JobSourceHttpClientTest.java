package com.jobagent.jobcollection.service;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertThrows;

class JobSourceHttpClientTest {

    @Test
    void rejectsLoopbackSourceUrlsBeforeMakingNetworkRequests() {
        JobSourceHttpClient client = new JobSourceHttpClient();

        assertThrows(
            IllegalArgumentException.class,
            () -> client.getText("http://127.0.0.1:8080/internal", "text/xml", 1024)
        );
    }

    @Test
    void rejectsLocalHostSourceUrlsBeforeMakingNetworkRequests() {
        JobSourceHttpClient client = new JobSourceHttpClient();

        assertThrows(
            IllegalArgumentException.class,
            () -> client.getText("http://localhost:8080/internal", "application/json", 1024)
        );
    }
}
