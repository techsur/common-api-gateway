package com.example.orderservice.service;

import com.example.orderservice.exception.NotFoundException;
import com.example.orderservice.exception.ServiceUnavailableException;
import com.example.orderservice.model.CreateOrderRequest;
import com.example.orderservice.model.Order;
import jakarta.annotation.PostConstruct;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;
import org.springframework.stereotype.Service;

@Service
public class OrderService {

    private final Map<Long, Order> orders = new ConcurrentHashMap<>();
    private final AtomicLong idSequence = new AtomicLong(200);

    @PostConstruct
    void loadSeedData() {
        orders.put(1L, new Order(1L, "1", "SKU-100", 2, "CREATED"));
        orders.put(2L, new Order(2L, "2", "SKU-200", 1, "PROCESSING"));
    }

    public List<Order> findAll(String failMode) {
        maybeSimulateFailure(failMode);
        return orders.values().stream()
                .sorted(Comparator.comparing(Order::id))
                .toList();
    }

    public Order findById(Long id, String failMode) {
        maybeSimulateFailure(failMode);
        Order order = orders.get(id);
        if (order == null) {
            throw new NotFoundException("Order with id %d was not found.".formatted(id));
        }
        return order;
    }

    public Order create(CreateOrderRequest request) {
        long id = idSequence.incrementAndGet();
        Order order = new Order(id, request.userId(), request.productCode(), request.quantity(), "CREATED");
        orders.put(id, order);
        return order;
    }

    private void maybeSimulateFailure(String failMode) {
        if (failMode == null || failMode.isBlank()) {
            return;
        }
        if ("error".equalsIgnoreCase(failMode)) {
            throw new ServiceUnavailableException("Simulated order service failure.");
        }
        if ("timeout".equalsIgnoreCase(failMode)) {
            try {
                Thread.sleep(4_000);
            } catch (InterruptedException ex) {
                Thread.currentThread().interrupt();
                throw new IllegalStateException("Timeout simulation interrupted.", ex);
            }
        }
    }
}
