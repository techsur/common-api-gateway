package com.example.commonapigateway.filter;

import java.time.Duration;
import java.time.Instant;
import java.util.Arrays;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.cloud.gateway.filter.GlobalFilter;
import org.springframework.core.Ordered;
import org.springframework.http.server.reactive.ServerHttpRequest;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

@Component
public class GatewayResponseHeaderGlobalFilter implements GlobalFilter, Ordered {

    private static final String REQUEST_START_ATTRIBUTE = GatewayResponseHeaderGlobalFilter.class.getName() + ".start";

    private final String gatewayName;
    private final String gatewayVersion;
    private final String activeProfiles;
    private final boolean securityHeadersEnabled;

    public GatewayResponseHeaderGlobalFilter(
            @Value("${spring.application.name:common-api-gateway}") String gatewayName,
            @Value("${info.app.version:1.0.0}") String gatewayVersion,
            @Value("${spring.profiles.active:${spring.profiles.default:local}}") String activeProfiles,
            @Value("${gateway.headers.security.enabled:${GATEWAY_SECURITY_HEADERS_ENABLED:true}}")
                    boolean securityHeadersEnabled) {
        this.gatewayName = gatewayName;
        this.gatewayVersion = gatewayVersion;
        this.activeProfiles = Arrays.stream(activeProfiles.split(","))
                .map(String::trim)
                .filter(profile -> !profile.isBlank())
                .reduce((first, second) -> first + "," + second)
                .orElse("local");
        this.securityHeadersEnabled = securityHeadersEnabled;
    }

    @Override
    public Mono<Void> filter(ServerWebExchange exchange, GatewayFilterChain chain) {
        Instant start = Instant.now();
        exchange.getAttributes().put(REQUEST_START_ATTRIBUTE, start);

        ServerHttpRequest mutatedRequest = exchange.getRequest()
                .mutate()
                .header("X-Gateway-Name", gatewayName)
                .header("X-Gateway-Version", gatewayVersion)
                .header("X-Gateway-Profile", activeProfiles)
                .build();

        exchange.getResponse().beforeCommit(() -> {
            Instant requestStart = exchange.getAttributeOrDefault(REQUEST_START_ATTRIBUTE, start);
            long durationMs = Duration.between(requestStart, Instant.now()).toMillis();

            exchange.getResponse().getHeaders().set("X-Gateway-Name", gatewayName);
            exchange.getResponse().getHeaders().set("X-Gateway-Version", gatewayVersion);
            exchange.getResponse().getHeaders().set("X-Gateway-Profile", activeProfiles);
            exchange.getResponse().getHeaders().set("X-Response-Time-Ms", String.valueOf(durationMs));

            if (securityHeadersEnabled) {
                exchange.getResponse().getHeaders().set("X-Content-Type-Options", "nosniff");
                exchange.getResponse().getHeaders().set("X-Frame-Options", "DENY");
                exchange.getResponse().getHeaders().set("Referrer-Policy", "no-referrer");
                exchange.getResponse().getHeaders().set("Permissions-Policy", "camera=(), microphone=(), geolocation=()");
            }

            return Mono.empty();
        });

        return chain.filter(exchange.mutate().request(mutatedRequest).build());
    }

    @Override
    public int getOrder() {
        return Ordered.HIGHEST_PRECEDENCE + 10;
    }
}
