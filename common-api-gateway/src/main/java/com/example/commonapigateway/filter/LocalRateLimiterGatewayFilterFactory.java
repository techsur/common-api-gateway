package com.example.commonapigateway.filter;

import com.example.commonapigateway.exception.ErrorResponseWriter;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;
import org.springframework.cloud.gateway.filter.GatewayFilter;
import org.springframework.cloud.gateway.filter.factory.AbstractGatewayFilterFactory;
import org.springframework.cloud.gateway.route.Route;
import org.springframework.cloud.gateway.support.ServerWebExchangeUtils;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

@Component
public class LocalRateLimiterGatewayFilterFactory
        extends AbstractGatewayFilterFactory<LocalRateLimiterGatewayFilterFactory.Config> {

    private final ObjectMapper objectMapper;
    private final Map<String, TokenBucket> buckets = new ConcurrentHashMap<>();

    public LocalRateLimiterGatewayFilterFactory(ObjectMapper objectMapper) {
        super(Config.class);
        this.objectMapper = objectMapper;
    }

    @Override
    public List<String> shortcutFieldOrder() {
        return List.of("capacity", "refillTokens", "refillPeriodSeconds", "keyStrategy", "requestedTokens");
    }

    @Override
    public GatewayFilter apply(Config config) {
        return (exchange, chain) -> resolveKey(exchange, config)
                .flatMap(key -> {
                    Route route = exchange.getAttribute(ServerWebExchangeUtils.GATEWAY_ROUTE_ATTR);
                    String routeId = route != null ? route.getId() : "unknown-route";
                    TokenBucket tokenBucket = buckets.computeIfAbsent(
                            routeId + ":" + key,
                            bucketKey -> new TokenBucket(
                                    config.getCapacity(),
                                    config.getRefillTokens(),
                                    Duration.ofSeconds(config.getRefillPeriodSeconds())));

                    if (tokenBucket.tryConsume(config.getRequestedTokens())) {
                        exchange.getResponse()
                                .getHeaders()
                                .set("X-RateLimit-Remaining", String.valueOf(tokenBucket.availableTokens()));
                        return chain.filter(exchange);
                    }

                    exchange.getResponse().getHeaders().set("Retry-After", String.valueOf(config.getRefillPeriodSeconds()));
                    return ErrorResponseWriter.write(
                            objectMapper,
                            exchange.getResponse(),
                            HttpStatus.TOO_MANY_REQUESTS,
                            "Rate limit exceeded for this route. Please retry later.",
                            exchange.getRequest().getPath().value(),
                            exchange.getResponse()
                                    .getHeaders()
                                    .getFirst(CorrelationIdGlobalFilter.CORRELATION_ID_HEADER));
                });
    }

    private Mono<String> resolveKey(ServerWebExchange exchange, Config config) {
        String keyStrategy = Optional.ofNullable(config.getKeyStrategy())
                .map(String::trim)
                .map(String::toUpperCase)
                .orElse("IP");

        if ("PRINCIPAL".equals(keyStrategy)) {
            return exchange.getPrincipal()
                    .map(principal -> "principal:" + principal.getName())
                    .switchIfEmpty(Mono.just("principal:" + resolveIp(exchange)));
        }
        if ("PRINCIPAL_OR_IP".equals(keyStrategy)) {
            return exchange.getPrincipal()
                    .map(principal -> "principal:" + principal.getName())
                    .switchIfEmpty(Mono.just("ip:" + resolveIp(exchange)));
        }
        return Mono.just("ip:" + resolveIp(exchange));
    }

    private String resolveIp(ServerWebExchange exchange) {
        String forwardedFor = exchange.getRequest().getHeaders().getFirst("X-Forwarded-For");
        if (StringUtils.hasText(forwardedFor)) {
            return forwardedFor.split(",")[0].trim();
        }
        return Optional.ofNullable(exchange.getRequest().getRemoteAddress())
                .map(address -> address.getAddress().getHostAddress())
                .orElse("unknown");
    }

    public static class Config {
        private int capacity = 10;
        private int refillTokens = 10;
        private int refillPeriodSeconds = 60;
        private String keyStrategy = "IP";
        private int requestedTokens = 1;

        public int getCapacity() {
            return capacity;
        }

        public void setCapacity(int capacity) {
            this.capacity = capacity;
        }

        public int getRefillTokens() {
            return refillTokens;
        }

        public void setRefillTokens(int refillTokens) {
            this.refillTokens = refillTokens;
        }

        public int getRefillPeriodSeconds() {
            return refillPeriodSeconds;
        }

        public void setRefillPeriodSeconds(int refillPeriodSeconds) {
            this.refillPeriodSeconds = refillPeriodSeconds;
        }

        public String getKeyStrategy() {
            return keyStrategy;
        }

        public void setKeyStrategy(String keyStrategy) {
            this.keyStrategy = keyStrategy;
        }

        public int getRequestedTokens() {
            return requestedTokens;
        }

        public void setRequestedTokens(int requestedTokens) {
            this.requestedTokens = requestedTokens;
        }
    }

    private static final class TokenBucket {
        private final long capacity;
        private final long refillTokens;
        private final long refillPeriodMillis;
        private final AtomicLong availableTokens;
        private final AtomicLong lastRefillTimestamp;

        private TokenBucket(long capacity, long refillTokens, Duration refillPeriod) {
            this.capacity = capacity;
            this.refillTokens = refillTokens;
            this.refillPeriodMillis = refillPeriod.toMillis();
            this.availableTokens = new AtomicLong(capacity);
            this.lastRefillTimestamp = new AtomicLong(System.currentTimeMillis());
        }

        synchronized boolean tryConsume(long requestedTokens) {
            refill();
            if (availableTokens.get() < requestedTokens) {
                return false;
            }
            availableTokens.addAndGet(-requestedTokens);
            return true;
        }

        synchronized long availableTokens() {
            refill();
            return availableTokens.get();
        }

        private void refill() {
            long now = System.currentTimeMillis();
            long lastRefill = lastRefillTimestamp.get();
            if (now <= lastRefill) {
                return;
            }

            long elapsedPeriods = (now - lastRefill) / refillPeriodMillis;
            if (elapsedPeriods <= 0) {
                return;
            }

            long tokensToAdd = elapsedPeriods * refillTokens;
            long newTokenCount = Math.min(capacity, availableTokens.get() + tokensToAdd);
            availableTokens.set(newTokenCount);
            lastRefillTimestamp.set(lastRefill + (elapsedPeriods * refillPeriodMillis));
        }
    }
}
