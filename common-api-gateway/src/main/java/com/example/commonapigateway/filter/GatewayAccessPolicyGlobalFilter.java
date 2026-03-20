package com.example.commonapigateway.filter;

import com.example.commonapigateway.exception.ErrorResponseWriter;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.Optional;
import java.util.Set;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.cloud.gateway.filter.GlobalFilter;
import org.springframework.core.Ordered;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

@Component
public class GatewayAccessPolicyGlobalFilter implements GlobalFilter, Ordered {

    private static final Set<HttpMethod> WRITE_METHODS = Set.of(HttpMethod.POST, HttpMethod.PUT, HttpMethod.PATCH);

    private final ObjectMapper objectMapper;
    private final boolean maintenanceEnabled;
    private final long maxRequestSizeBytes;
    private final boolean requireJsonContentType;

    public GatewayAccessPolicyGlobalFilter(
            ObjectMapper objectMapper,
            @Value("${gateway.maintenance.enabled:${GATEWAY_MAINTENANCE_MODE:false}}") boolean maintenanceEnabled,
            @Value("${gateway.validation.max-request-size-bytes:${GATEWAY_MAX_REQUEST_SIZE_BYTES:1048576}}")
                    long maxRequestSizeBytes,
            @Value("${gateway.validation.require-json-content-type:${GATEWAY_REQUIRE_JSON_CONTENT_TYPE:true}}")
                    boolean requireJsonContentType) {
        this.objectMapper = objectMapper;
        this.maintenanceEnabled = maintenanceEnabled;
        this.maxRequestSizeBytes = maxRequestSizeBytes;
        this.requireJsonContentType = requireJsonContentType;
    }

    @Override
    public Mono<Void> filter(ServerWebExchange exchange, GatewayFilterChain chain) {
        String path = exchange.getRequest().getPath().value();

        if (maintenanceEnabled && !isMaintenanceExempt(path)) {
            return ErrorResponseWriter.write(
                    objectMapper,
                    exchange.getResponse(),
                    HttpStatus.SERVICE_UNAVAILABLE,
                    "Gateway maintenance mode is enabled. Please retry later.",
                    path,
                    exchange.getResponse().getHeaders().getFirst(CorrelationIdGlobalFilter.CORRELATION_ID_HEADER));
        }

        HttpMethod method = exchange.getRequest().getMethod();
        if (method != null && WRITE_METHODS.contains(method) && path.startsWith("/api/")) {
            if (requireJsonContentType && !hasJsonContentType(exchange)) {
                return ErrorResponseWriter.write(
                        objectMapper,
                        exchange.getResponse(),
                        HttpStatus.UNSUPPORTED_MEDIA_TYPE,
                        "Write requests must use Content-Type application/json.",
                        path,
                        exchange.getResponse().getHeaders().getFirst(CorrelationIdGlobalFilter.CORRELATION_ID_HEADER));
            }

            long contentLength = exchange.getRequest().getHeaders().getContentLength();
            if (contentLength > maxRequestSizeBytes) {
                return ErrorResponseWriter.write(
                        objectMapper,
                        exchange.getResponse(),
                        HttpStatus.PAYLOAD_TOO_LARGE,
                        "Request payload exceeds the configured gateway limit of %d bytes."
                                .formatted(maxRequestSizeBytes),
                        path,
                        exchange.getResponse().getHeaders().getFirst(CorrelationIdGlobalFilter.CORRELATION_ID_HEADER));
            }
        }

        return chain.filter(exchange);
    }

    @Override
    public int getOrder() {
        return Ordered.HIGHEST_PRECEDENCE + 5;
    }

    private boolean isMaintenanceExempt(String path) {
        return path.startsWith("/actuator") || path.startsWith("/internal/fallback");
    }

    private boolean hasJsonContentType(ServerWebExchange exchange) {
        String contentType = exchange.getRequest().getHeaders().getFirst("Content-Type");
        if (!StringUtils.hasText(contentType)) {
            return false;
        }

        try {
            MediaType mediaType = MediaType.parseMediaType(contentType);
            return MediaType.APPLICATION_JSON.isCompatibleWith(mediaType)
                    || Optional.ofNullable(mediaType.getSubtype())
                            .filter(subtype -> subtype.endsWith("+json"))
                            .isPresent();
        } catch (IllegalArgumentException ex) {
            return false;
        }
    }
}
