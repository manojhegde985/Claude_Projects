package com.example.ask;

import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class DataSeeder implements CommandLineRunner {

    private final OrderRepository repo;

    public DataSeeder(OrderRepository repo) {
        this.repo = repo;
    }

    @Override
    public void run(String... args) {
        repo.saveAll(List.of(
                new Order("1001", "SHIPPED"),
                new Order("1002", "PROCESSING"),
                new Order("1003", "DELIVERED")
        ));
    }
}
