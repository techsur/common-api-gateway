package com.example.commonapigateway.controller;

import com.example.commonapigateway.exception.ApiErrorResponse;
import com.example.commonapigateway.filter.CorrelationIdGlobalFilter;
import java.time.OffsetDateTime;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.server.reactive.ServerHttpRequest;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class FallbackController {

    @RequestMapping("/internal/fallback/orders")
    public ResponseEntity<ApiErrorResponse> orderServiceFallback(ServerHttpRequest request) {
        String correlationId = request.getHeaders().getFirst(CorrelationIdGlobalFilter.CORRELATION_ID_HEADER);
        ApiErrorResponse response = new ApiErrorResponse(
                OffsetDateTime.now(),
                HttpStatus.SERVICE_UNAVAILABLE.value(),
                HttpStatus.SERVICE_UNAVAILABLE.getReasonPhrase(),
                "Order service is temporarily unavailable. Fallback response returned by the gateway.",
                request.getPath().value(),
                correlationId);
        return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE).body(response);
    }
}
