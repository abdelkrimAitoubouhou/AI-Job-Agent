package com.jobagent.application.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.*;

class OllamaApplicationContentGeneratorTest {

    private HttpServer server;
    private final AtomicReference<String> generatedResponse = new AtomicReference<>();
    private final AtomicReference<String> requestBody = new AtomicReference<>();
    private final AtomicInteger responseStatus = new AtomicInteger(200);
    private final ObjectMapper objectMapper = new ObjectMapper();
    private OllamaApplicationContentGenerator generator;

    @BeforeEach
    void startLocalOllamaStub() throws IOException {
        generatedResponse.set("{\"tailoredResume\":\"Tailored CV\",\"coverLetter\":\"Cover letter\"}");
        responseStatus.set(200);
        server = HttpServer.create(new InetSocketAddress("localhost", 0), 0);
        server.createContext("/api/generate", exchange -> {
            requestBody.set(new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8));
            byte[] body = objectMapper.writeValueAsBytes(Map.of(
                "response", generatedResponse.get(),
                "done", true
            ));
            exchange.getResponseHeaders().add("Content-Type", "application/json");
            exchange.sendResponseHeaders(responseStatus.get(), body.length);
            exchange.getResponseBody().write(body);
            exchange.close();
        });
        server.start();
        generator = new OllamaApplicationContentGenerator(
            objectMapper,
            "http://localhost:" + server.getAddress().getPort(),
            "test-model",
            5000,
            5000
        );
    }

    @AfterEach
    void stopLocalOllamaStub() {
        server.stop(0);
    }

    @Test
    void callsOllamaAndParsesThePersonalizedContent() {
        var content = generator.generate(input());

        assertEquals("Tailored CV", content.tailoredResume());
        assertEquals("Cover letter", content.coverLetter());
        assertTrue(requestBody.get().contains("\"model\":\"test-model\""));
        assertTrue(requestBody.get().contains("\"stream\":false"));
        assertTrue(requestBody.get().contains("\"format\":\"json\""));
        assertTrue(requestBody.get().contains("\"temperature\":0.2"));
    }

    @Test
    void rejectsMalformedGeneratedJson() {
        generatedResponse.set("{not valid JSON");

        ResponseStatusException exception = assertThrows(
            ResponseStatusException.class, () -> generator.generate(input())
        );

        assertEquals(HttpStatus.BAD_GATEWAY, exception.getStatusCode());
    }

    @Test
    void reportsUnavailableModelsAsServiceUnavailable() {
        responseStatus.set(404);

        ResponseStatusException exception = assertThrows(
            ResponseStatusException.class, () -> generator.generate(input())
        );

        assertEquals(HttpStatus.SERVICE_UNAVAILABLE, exception.getStatusCode());
    }

    private ApplicationContentGenerator.Input input() {
        return new ApplicationContentGenerator.Input(
            "Amina Candidate", "Casablanca", List.of("Java (ADVANCED, 4 years)"),
            "CV facts", "Backend Engineer", "Example Corp", "Remote",
            "Build Java services", List.of("Java"), "fr"
        );
    }
}
