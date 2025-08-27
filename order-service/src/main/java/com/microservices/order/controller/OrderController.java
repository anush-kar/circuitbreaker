package com.microservices.order.controller;

import io.github.resilience4j.circuitbreaker.annotation.CircuitBreaker;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.client.RestTemplate;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Map;

@RestController
public class OrderController {
    
    private static final Logger logger = LoggerFactory.getLogger(OrderController.class);
    
    @Autowired
    private RestTemplate restTemplate;
    
    private static final String PAYMENT_SERVICE_URL = "http://localhost:8081/payment";
    private static final String SHIPPING_SERVICE_URL = "http://localhost:8082/shipping";
    
    @GetMapping("/place-order")
    public Map<String, Object> placeOrder() {
        logger.info("Processing order request");
        
        Map<String, Object> orderResponse = new HashMap<>();
        orderResponse.put("orderId", "ORDER-" + System.currentTimeMillis());
        orderResponse.put("timestamp", LocalDateTime.now());
        
        // Call payment service with circuit breaker
        Map<String, Object> paymentDetails = callPaymentService();
        orderResponse.put("payment", paymentDetails);
        
        // Call shipping service with circuit breaker
        Map<String, Object> shippingDetails = callShippingService();
        orderResponse.put("shipping", shippingDetails);
        
        // Determine overall order status
        boolean paymentSuccess = "SUCCESS".equals(paymentDetails.get("status"));
        boolean shippingSuccess = "CONFIRMED".equals(shippingDetails.get("status"));
        
        if (paymentSuccess && shippingSuccess) {
            orderResponse.put("orderStatus", "COMPLETED");
            orderResponse.put("message", "Order placed successfully with both payment and shipping confirmed");
        } else if (paymentSuccess) {
            orderResponse.put("orderStatus", "PARTIAL");
            orderResponse.put("message", "Order placed with payment confirmed, but shipping service unavailable");
        } else if (shippingSuccess) {
            orderResponse.put("orderStatus", "PARTIAL");
            orderResponse.put("message", "Order placed with shipping confirmed, but payment service unavailable");
        } else {
            orderResponse.put("orderStatus", "FALLBACK");
            orderResponse.put("message", "Order placed but both payment and shipping services are unavailable");
        }
        
        return orderResponse;
    }
    
    @CircuitBreaker(name = "paymentServiceCircuitBreaker", fallbackMethod = "paymentServiceFallback")
    public Map<String, Object> callPaymentService() {
        logger.info("Calling PaymentService at: {}", PAYMENT_SERVICE_URL);
        
        try {
            @SuppressWarnings("unchecked")
            Map<String, Object> response = restTemplate.getForObject(PAYMENT_SERVICE_URL, Map.class);
            logger.info("PaymentService responded successfully");
            return response;
        } catch (Exception e) {
            logger.error("Error calling PaymentService: {}", e.getMessage());
            throw e;
        }
    }
    
    @CircuitBreaker(name = "shippingServiceCircuitBreaker", fallbackMethod = "shippingServiceFallback")
    public Map<String, Object> callShippingService() {
        logger.info("Calling ShippingService at: {}", SHIPPING_SERVICE_URL);
        
        try {
            @SuppressWarnings("unchecked")
            Map<String, Object> response = restTemplate.getForObject(SHIPPING_SERVICE_URL, Map.class);
            logger.info("ShippingService responded successfully");
            return response;
        } catch (Exception e) {
            logger.error("Error calling ShippingService: {}", e.getMessage());
            throw e;
        }
    }
    
    // Fallback method for PaymentService - MUST match exact signature
    public Map<String, Object> paymentServiceFallback(Exception ex) {
        logger.warn("PaymentService fallback triggered: {}", ex.getMessage());
        
        return Map.of(
            "status", "FALLBACK",
            "transactionId", "FALLBACK-" + System.currentTimeMillis(),
            "amount", 0.0,
            "currency", "USD",
            "timestamp", LocalDateTime.now(),
            "message", "Payment service is temporarily unavailable. Please try again later.",
            "fallbackReason", "Circuit breaker activated for PaymentService"
        );
    }
    
    // Fallback method for ShippingService - MUST match exact signature
    public Map<String, Object> shippingServiceFallback(Exception ex) {
        logger.warn("ShippingService fallback triggered: {}", ex.getMessage());
        
        return Map.of(
            "status", "FALLBACK",
            "trackingNumber", "FALLBACK-" + System.currentTimeMillis(),
            "estimatedDelivery", "Unknown",
            "shippingMethod", "Service Unavailable",
            "timestamp", LocalDateTime.now(),
            "message", "Shipping service is temporarily unavailable. We'll update you once available.",
            "fallbackReason", "Circuit breaker activated for ShippingService"
        );
    }
    
    @GetMapping("/health")
    public Map<String, String> health() {
        return Map.of("status", "UP", "service", "OrderService");
    }
}