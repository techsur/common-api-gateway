package com.example.commonapigateway;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.util.concurrent.TimeUnit;
import okhttp3.mockwebserver.MockResponse;
import okhttp3.mockwebserver.MockWebServer;
import okhttp3.mockwebserver.RecordedRequest;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.reactive.AutoConfigureWebTestClient;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.reactive.server.WebTestClient;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@AutoConfigureWebTestClient
class GatewayRouteTest {

    private static MockWebServer mockWebServer;

    @Autowired
    private WebTestClient webTestClient;

    @BeforeAll
    static void setup() throws IOException {
        mockWebServer = new MockWebServer();
        mockWebServer.start();
    }

    @AfterAll
    static void teardown() throws IOException {
        mockWebServer.shutdown();
    }

    @DynamicPropertySource
    static void registerProperties(DynamicPropertyRegistry registry) {
        registry.add("USER_SERVICE_URL", () -> mockWebServer.url("/").toString());
        registry.add("ORDER_SERVICE_URL", () -> mockWebServer.url("/").toString());
        registry.add("INVENTORY_SERVICE_URL", () -> mockWebServer.url("/").toString());
        registry.add("AUTH_SERVICE_URL", () -> mockWebServer.url("/").toString());
    }

    @Test
    void shouldRouteInventoryRequestAndPropagateCorrelationId() throws InterruptedException {
        mockWebServer.enqueue(new MockResponse()
                .setResponseCode(200)
                .setHeader("Content-Type", "application/json")
                .setBody("""
                        {"sku":"SKU-100","name":"Mechanical Keyboard","availableQuantity":12}
                        """));

        String correlationId = "cid-test-123";

        webTestClient.get()
                .uri("/api/v1/inventory/SKU-100")
                .header("X-Correlation-Id", correlationId)
                .exchange()
                .expectStatus().isOk()
                .expectHeader().valueEquals("X-Correlation-Id", correlationId)
                .expectHeader().valueEquals("X-Gateway-Name", "common-api-gateway")
                .expectHeader().valueEquals("X-Gateway-Version", "1.0.0")
                .expectHeader().exists("X-Response-Time-Ms")
                .expectHeader().valueEquals("X-Content-Type-Options", "nosniff")
                .expectBody()
                .jsonPath("$.sku").isEqualTo("SKU-100")
                .jsonPath("$.availableQuantity").isEqualTo(12);

        RecordedRequest recordedRequest = mockWebServer.takeRequest(5, TimeUnit.SECONDS);
        assertThat(recordedRequest).isNotNull();
        assertThat(recordedRequest.getPath()).isEqualTo("/inventory/SKU-100");
        assertThat(recordedRequest.getHeader("X-Correlation-Id")).isEqualTo(correlationId);
        assertThat(recordedRequest.getHeader("X-Gateway-Name")).isEqualTo("common-api-gateway");
    }
}
