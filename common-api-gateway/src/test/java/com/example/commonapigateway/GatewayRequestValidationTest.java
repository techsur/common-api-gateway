package com.example.commonapigateway;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.reactive.AutoConfigureWebTestClient;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.reactive.server.WebTestClient;

@SpringBootTest(
        webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
        properties = {
            "USER_SERVICE_URL=http://localhost:65535",
            "ORDER_SERVICE_URL=http://localhost:65535",
            "INVENTORY_SERVICE_URL=http://localhost:65535",
            "AUTH_SERVICE_URL=http://localhost:65535",
            "GATEWAY_MAX_REQUEST_SIZE_BYTES=32"
        })
@AutoConfigureWebTestClient
class GatewayRequestValidationTest {

    @Autowired
    private WebTestClient webTestClient;

    @Test
    void shouldRejectWriteRequestsWithoutJsonContentType() {
        webTestClient.post()
                .uri("/api/v1/auth/login")
                .contentType(MediaType.TEXT_PLAIN)
                .bodyValue("username=admin")
                .exchange()
                .expectStatus().isEqualTo(415)
                .expectBody()
                .jsonPath("$.message").isEqualTo("Write requests must use Content-Type application/json.");
    }

    @Test
    void shouldRejectWriteRequestsThatExceedConfiguredPayloadLimit() {
        webTestClient.post()
                .uri("/api/v1/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue("""
                        {
                          "username": "admin",
                          "password": "admin123!"
                        }
                        """)
                .exchange()
                .expectStatus().isEqualTo(413)
                .expectBody()
                .jsonPath("$.message").value(message -> ((String) message).contains("32 bytes"));
    }
}
