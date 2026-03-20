package com.example.commonapigateway;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.reactive.AutoConfigureWebTestClient;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.web.reactive.server.WebTestClient;

@SpringBootTest(
        webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
        properties = {
            "GATEWAY_MAINTENANCE_MODE=true",
            "USER_SERVICE_URL=http://localhost:65535",
            "ORDER_SERVICE_URL=http://localhost:65535",
            "INVENTORY_SERVICE_URL=http://localhost:65535",
            "AUTH_SERVICE_URL=http://localhost:65535"
        })
@AutoConfigureWebTestClient
class GatewayMaintenanceModeTest {

    @Autowired
    private WebTestClient webTestClient;

    @Test
    void shouldRejectApiRequestsWhenMaintenanceModeEnabled() {
        webTestClient.get()
                .uri("/api/v1/inventory")
                .exchange()
                .expectStatus().isEqualTo(503)
                .expectBody()
                .jsonPath("$.message").isEqualTo("Gateway maintenance mode is enabled. Please retry later.");
    }

    @Test
    void shouldStillExposeActuatorHealthWhenMaintenanceModeEnabled() {
        webTestClient.get()
                .uri("/actuator/health")
                .exchange()
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.status").isEqualTo("UP");
    }
}
