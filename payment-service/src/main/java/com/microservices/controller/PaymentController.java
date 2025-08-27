package com.microservices.controller;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDateTime;
import java.util.Map;

@RestController
public class PaymentController {
    
    @GetMapping("/payment")
    public Map<String, Object> processPayment() {
        // Simulate some processing time
        try {
            Thread.sleep(100);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
        
        return Map.of(
            "status", "SUCCESS",
            "transactionId", "TXN-" + System.currentTimeMillis(),
            "amount", 299.99,
            "currency", "USD",
            "timestamp", LocalDateTime.now(),
            "message", "Payment processed successfully"
        );
    }
    
    @GetMapping("/health")
    public Map<String, String> health() {
        return Map.of("status", "UP", "service", "PaymentService");
    }
}