package com.example.digisales.controller;

import com.example.digisales.model.LicenseKey;
import com.example.digisales.service.OrderService;
import com.example.digisales.service.LicenseExpiryScheduler;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/v1/orders")
public class OrderController {

    private final OrderService orderService;
    private final LicenseExpiryScheduler expiryScheduler;

    public OrderController(OrderService orderService, LicenseExpiryScheduler expiryScheduler) {
        this.orderService = orderService;
        this.expiryScheduler = expiryScheduler;
    }

    @PostMapping("/create-payment-intent")
    public ResponseEntity<Map<String, String>> startPayment(@RequestBody Map<String, Object> payload) throws Exception {
        Long productId = Long.valueOf(payload.get("productId").toString());
        String clientSecret = orderService.createPaymentIntent(productId);
        return ResponseEntity.ok(Map.of("clientSecret", clientSecret));
    }

    @PostMapping("/confirm-order")
    public ResponseEntity<LicenseKey> confirmOrder(@RequestBody Map<String, Object> payload) throws Exception {
        Long productId = Long.valueOf(payload.get("productId").toString());
        String email = payload.get("email").toString();
        String paymentIntentId = payload.get("paymentIntentId").toString();

        LicenseKey license = orderService.completeOrder(productId, email, paymentIntentId);
        return ResponseEntity.ok(license);
    }

    @GetMapping("/validate")
    public ResponseEntity<Map<String, Object>> validate(@RequestParam String key) {
        boolean isValid = orderService.validateLicense(key);
        return ResponseEntity.ok(Map.of("key", key, "valid", isValid));
    }

    // Secure File Download Redirect
    @GetMapping("/download")
    public ResponseEntity<Map<String, String>> downloadAsset(@RequestParam String key) {
        try {
            String fileUrl = orderService.getSecureDownloadUrl(key);
            return ResponseEntity.ok(Map.of("downloadUrl", fileUrl));
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN).body(Map.of("error", e.getMessage()));
        }
    }

    // Actual streaming file download endpoint referenced by downloadAsset
    @GetMapping("/download-file")
    public ResponseEntity<byte[]> downloadFile(@RequestParam String key) {
        boolean isValid = orderService.validateLicense(key);
        if (!isValid) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN).build();
        }

        String content = "==================================================\n" +
                         "🎉 THANK YOU FOR YOUR PURCHASE FROM DIGISALES! 🎉\n" +
                         "==================================================\n\n" +
                         "This is your premium digital asset file.\n" +
                         "Validated License Key: " + key + "\n" +
                         "Release Date: 2026\n\n" +
                         "You have full permissions to use this asset for personal and commercial projects.";
        byte[] data = content.getBytes();

        return ResponseEntity.ok()
                .header(org.springframework.http.HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"premium-digital-asset.txt\"")
                .contentType(org.springframework.http.MediaType.TEXT_PLAIN)
                .body(data);
    }

    // Admin Dashboard Analytics
    @GetMapping("/admin/analytics")
    public ResponseEntity<Map<String, Object>> getAnalytics() {
        return ResponseEntity.ok(orderService.getDashboardAnalytics());
    }

    // Manual trigger for License Expiry Check cron job
    @PostMapping("/admin/trigger-expiry")
    public ResponseEntity<Map<String, String>> triggerExpiryCheck() {
        expiryScheduler.checkExpiredLicenses();
        return ResponseEntity.ok(Map.of("message", "License expiry check triggered successfully."));
    }
}