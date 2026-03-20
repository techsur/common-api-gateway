package com.example.commonapigateway.exception;

import com.example.commonapigateway.filter.CorrelationIdGlobalFilter;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.net.ConnectException;
import java.util.concurrent.TimeoutException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpStatus;
import org.springframework.http.server.reactive.ServerHttpRequest;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.server.ServerWebExchange;
import org.springframework.web.server.WebExceptionHandler;
import reactor.core.publisher.Mono;

@Component
@Order(Ordered.HIGHEST_PRECEDENCE)
public class GatewayGlobalErrorHandler implements WebExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(GatewayGlobalErrorHandler.class);

    private final ObjectMapper objectMapper;

    public GatewayGlobalErrorHandler(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
    }

    @Override
    public Mono<Void> handle(ServerWebExchange exchange, Throwable ex) {
        if (exchange.getResponse().isCommitted()) {
            return Mono.error(ex);
        }

        HttpStatus status = resolveStatus(ex);
        String message = resolveMessage(ex, status);
        ServerHttpRequest request = exchange.getRequest();
        String correlationId = exchange.getResponse()
                .getHeaders()
                .getFirst(CorrelationIdGlobalFilter.CORRELATION_ID_HEADER);

        log.error(
                "Gateway request failed. method={} path={} status={} correlationId={} message={}",
                request.getMethod(),
                request.getPath(),
                status.value(),
                correlationId,
                ex.getMessage(),
                ex);

        return ErrorResponseWriter.write(
                objectMapper,
                exchange.getResponse(),
                status,
                message,
                request.getPath().value(),
                correlationId);
    }

    private HttpStatus resolveStatus(Throwable ex) {
        if (ex instanceof ResponseStatusException responseStatusException
                && responseStatusException.getStatusCode() instanceof HttpStatus httpStatus) {
            return httpStatus;
        }
        if (ex instanceof TimeoutException) {
            return HttpStatus.GATEWAY_TIMEOUT;
        }
        if (ex instanceof ConnectException) {
            return HttpStatus.SERVICE_UNAVAILABLE;
        }
        return HttpStatus.INTERNAL_SERVER_ERROR;
    }

    private String resolveMessage(Throwable ex, HttpStatus status) {
        return switch (status) {
            case GATEWAY_TIMEOUT -> "Upstream service timed out while processing the request.";
            case SERVICE_UNAVAILABLE -> "Upstream service is currently unavailable.";
            default -> ex.getMessage() != null ? ex.getMessage() : "Unexpected gateway error.";
        };
    }
}
