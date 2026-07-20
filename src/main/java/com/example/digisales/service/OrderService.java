package com.example.digisales.service;

import com.example.digisales.model.LicenseKey;
import com.example.digisales.model.Product;
import com.example.digisales.repository.LicenseKeyRepository;
import com.example.digisales.repository.ProductRepository;
import com.stripe.Stripe;
import com.stripe.model.PaymentIntent;
import com.stripe.param.PaymentIntentCreateParams;
import jakarta.annotation.PostConstruct;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

@Service
public class OrderService {

    private final ProductRepository productRepository;
    private final LicenseKeyRepository licenseKeyRepository;

    @Autowired(required = false)
    private JavaMailSender mailSender;

    @Value("${stripe.api.key:}")
    private String stripeApiKey;

    public OrderService(ProductRepository productRepository, LicenseKeyRepository licenseKeyRepository) {
        this.productRepository = productRepository;
        this.licenseKeyRepository = licenseKeyRepository;
    }

    @PostConstruct
    public void init() {
        if (stripeApiKey != null && !stripeApiKey.trim().isEmpty()) {
            Stripe.apiKey = stripeApiKey;
            System.out.println(" [STRIPE] Configured successfully with API Key: " + stripeApiKey.substring(0, Math.min(stripeApiKey.length(), 10)) + "...");
        } else {
            System.out.println(" [STRIPE] No API Key provided. Stripe API calls will be simulated.");
        }
    }

    /**
     * Creates a Stripe PaymentIntent or returns a simulated one.
     */
    public String createPaymentIntent(Long productId) throws Exception {
        Product product = productRepository.findById(productId)
                .orElseThrow(() -> new IllegalArgumentException("Product not found with id: " + productId));

        if (stripeApiKey != null && !stripeApiKey.trim().isEmpty()) {
            try {
                PaymentIntentCreateParams params = PaymentIntentCreateParams.builder()
                        .setAmount(product.getPrice().multiply(new BigDecimal(100)).longValue()) // In cents
                        .setCurrency("usd")
                        .build();
                PaymentIntent intent = PaymentIntent.create(params);
                return intent.getClientSecret();
            } catch (Exception e) {
                System.err.println(" [STRIPE ERROR] Failed to create PaymentIntent, falling back to simulated secret: " + e.getMessage());
            }
        }

        // Return a mock client secret if keys are not set or if Stripe API call fails
        return "mock_secret_" + UUID.randomUUID().toString().replace("-", "") + "_secret_12345";
    }

    /**
     * Completes checkout: generates a license key and triggers customer notifications.
     */
    public LicenseKey completeOrder(Long productId, String email, String paymentIntentId) throws Exception {
        Product product = productRepository.findById(productId)
                .orElseThrow(() -> new IllegalArgumentException("Product not found with id: " + productId));

        // Generate license key: LIC-XXXX-XXXX-XXXX
        String part1 = UUID.randomUUID().toString().substring(0, 4).toUpperCase();
        String part2 = UUID.randomUUID().toString().substring(9, 13).toUpperCase();
        String part3 = UUID.randomUUID().toString().substring(14, 18).toUpperCase();
        String keyString = "LIC-" + part1 + "-" + part2 + "-" + part3;

        LicenseKey licenseKey = new LicenseKey();
        licenseKey.setKeyString(keyString);
        licenseKey.setCustomerEmail(email);
        licenseKey.setPaymentIntentId(paymentIntentId);
        licenseKey.setActive(true);
        // Default to expiring in 30 days
        licenseKey.setExpiryDate(LocalDateTime.now().plusDays(30));
        licenseKey.setProduct(product);

        LicenseKey saved = licenseKeyRepository.save(licenseKey);

        // Send email notification (simulated/real)
        sendLicenseEmail(email, keyString, product.getName());

        return saved;
    }

    /**
     * Checks if a license key is valid, and auto-expires it if the date has passed.
     */
    public boolean validateLicense(String keyString) {
        Optional<LicenseKey> optionalKey = licenseKeyRepository.findByKeyString(keyString);
        if (optionalKey.isEmpty()) {
            return false;
        }

        LicenseKey key = optionalKey.get();
        if (!key.isActive()) {
            return false;
        }

        if (key.getExpiryDate() != null && key.getExpiryDate().isBefore(LocalDateTime.now())) {
            key.setActive(false);
            licenseKeyRepository.save(key);
            System.out.println(" [CRON / VALIDATION] License " + keyString + " has expired. Marked as active = false.");
            return false;
        }

        return true;
    }

    /**
     * Generates secure download URL for the license key.
     */
    public String getSecureDownloadUrl(String keyString) throws Exception {
        if (!validateLicense(keyString)) {
            throw new org.springframework.web.server.ResponseStatusException(
                    org.springframework.http.HttpStatus.FORBIDDEN, "Invalid or expired license key"
            );
        }
        return "/api/v1/orders/download-file?key=" + keyString;
    }

    /**
     * Fetches analytics details for the admin panel.
     */
    public Map<String, Object> getDashboardAnalytics() {
        long activeKeys = licenseKeyRepository.countByActiveTrue();
        long expiredKeys = licenseKeyRepository.countByActiveFalse();
        long totalSalesCount = activeKeys + expiredKeys;

        BigDecimal totalRevenue = BigDecimal.ZERO;
        List<LicenseKey> allKeys = licenseKeyRepository.findAll();
        for (LicenseKey key : allKeys) {
            if (key.getProduct() != null) {
                totalRevenue = totalRevenue.add(key.getProduct().getPrice());
            }
        }

        return Map.of(
                "activeKeysCount", activeKeys,
                "expiredKeysCount", expiredKeys,
                "totalSalesCount", totalSalesCount,
                "totalRevenue", totalRevenue,
                "licenseKeys", allKeys
        );
    }

    /**
     * Triggers simulated and real email dispatch.
     */
    private void sendLicenseEmail(String toEmail, String licenseKey, String productName) {
        System.out.println("\n==================================================");
        System.out.println("               [SIMULATED EMAIL]                  ");
        System.out.println("==================================================");
        System.out.println("To:      " + toEmail);
        System.out.println("Subject: Your Digital License for " + productName);
        System.out.println("Content: Thank you for your purchase!");
        System.out.println("         Here is your license key to unlock access:");
        System.out.println("         👉  " + licenseKey + "  👈");
        System.out.println("==================================================\n");

        if (mailSender != null) {
            try {
                SimpleMailMessage message = new SimpleMailMessage();
                message.setTo(toEmail);
                message.setSubject("Your Digital License Key for " + productName);
                message.setText("Thank you for your purchase!\n\nYour Product: " + productName 
                                + "\nYour License Key: " + licenseKey 
                                + "\n\nValidate and download your product here: http://localhost:8080/index.html");
                mailSender.send(message);
                System.out.println(" [EMAIL] SMTP mail sent successfully.");
            } catch (Exception e) {
                System.err.println(" [EMAIL WARNING] Could not send SMTP email (check mail settings in application.properties): " + e.getMessage());
            }
        }
    }
}
