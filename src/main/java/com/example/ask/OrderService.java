package com.example.ask;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class OrderService {

    private final OrderRepository repo;

    public OrderService(OrderRepository repo) {
        this.repo = repo;
    }

    public String getStatus(String orderId) {
        return repo.findById(orderId)
                .map(o -> "Order " + o.getId() + " status: " + o.getStatus())
                .orElse("Order not found");
    }

    @Transactional
    public String cancel(String orderId) {
        return repo.findById(orderId).map(o -> {
            // Business rules live in YOUR code, not in the prompt
            if (!"PROCESSING".equals(o.getStatus())) {
                return "Cannot cancel. Order " + o.getId() + " is already " + o.getStatus();
            }
            o.setStatus("CANCELLED");
            return "Order " + o.getId() + " has been cancelled";
        }).orElse("Order not found");
    }
}
