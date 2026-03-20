package com.example.commonapigateway.exception;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.nio.charset.StandardCharsets;
import java.time.OffsetDateTime;
import org.springframework.core.io.buffer.DataBuffer;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.server.reactive.ServerHttpResponse;
import reactor.core.publisher.Mono;

public final class ErrorResponseWriter {

    private ErrorResponseWriter() {
    }

    public static Mono<Void> write(
            ObjectMapper objectMapper,
            ServerHttpResponse response,
            HttpStatus status,
            String message,
            String path,
            String correlationId) {
        response.setStatusCode(status);
        response.getHeaders().setContentType(MediaType.APPLICATION_JSON);

        ApiErrorResponse payload = new ApiErrorResponse(
                OffsetDateTime.now(),
                status.value(),
                status.getReasonPhrase(),
                message,
                path,
                correlationId);

        try {
            DataBuffer buffer = response.bufferFactory()
                    .wrap(objectMapper.writeValueAsString(payload).getBytes(StandardCharsets.UTF_8));
            return response.writeWith(Mono.just(buffer));
        } catch (JsonProcessingException ex) {
            String fallbackJson = """
                    {"status":%d,"error":"%s","message":"%s","path":"%s","correlationId":"%s"}
                    """
                    .formatted(status.value(), status.getReasonPhrase(), message, path, correlationId == null ? "" : correlationId)
                    .replace("\n", "");
            DataBuffer fallback = response.bufferFactory().wrap(fallbackJson.getBytes(StandardCharsets.UTF_8));
            return response.writeWith(Mono.just(fallback));
        }
    }
}
