package com.microservices.shipping.controller;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDateTime;
import java.util.Map;

@RestController
public class ShippingController {
    
    @GetMapping("/shipping")
    public Map<String, Object> getShippingDetails() {
        // Simulate some processing time
        try {
            Thread.sleep(80);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
        
        return Map.of(
            "status", "CONFIRMED",
            "trackingNumber", "SHIP-" + System.currentTimeMillis(),
            "estimatedDelivery", "3-5 business days",
            "shippingMethod", "Standard Shipping",
            "timestamp", LocalDateTime.now(),
            "message", "Shipping arranged successfully"
        );
    }
    
    @GetMapping("/health")
    public Map<String, String> health() {
        return Map.of("status", "UP", "service", "ShippingService");
    }
}