package com.recargapay.walletservice.controller;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.Instant;
import java.util.HashMap;
import java.util.Map;

/**
 * REST controller for health check endpoints.
 * 
 * Provides endpoints for monitoring the service health, useful for
 * container orchestration systems like Kubernetes and load balancers.
 */
@RestController
@RequestMapping("/api/v1")
public class HealthController {

    /**
     * Simple health check endpoint.
     * 
     * Returns a 200 OK response if the service is running.
     * This endpoint can be used for liveness probes.
     * 
     * @return health status
     */
    @GetMapping("/health")
    public ResponseEntity<Map<String, Object>> health() {
        Map<String, Object> response = new HashMap<>();
        response.put("status", "UP");
        response.put("timestamp", Instant.now().toString());
        response.put("service", "wallet-service");
        return ResponseEntity.ok(response);
    }

    /**
     * Readiness check endpoint.
     * 
     * Returns a 200 OK response if the service is ready to accept traffic.
     * This endpoint can be used for readiness probes.
     * 
     * @return readiness status
     */
    @GetMapping("/ready")
    public ResponseEntity<Map<String, Object>> ready() {
        Map<String, Object> response = new HashMap<>();
        response.put("status", "READY");
        response.put("timestamp", Instant.now().toString());
        return ResponseEntity.ok(response);
    }
}
