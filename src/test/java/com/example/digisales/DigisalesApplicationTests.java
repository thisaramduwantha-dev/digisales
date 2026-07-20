package com.example.digisales;

import com.example.digisales.model.LicenseKey;
import com.example.digisales.model.Product;
import com.example.digisales.repository.ProductRepository;
import com.example.digisales.service.OrderService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.math.BigDecimal;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
class DigisalesApplicationTests {

    @Autowired
    private OrderService orderService;

    @Autowired
    private ProductRepository productRepository;

    @Test
    void contextLoads() {
        assertNotNull(orderService);
    }

    @Test
    void testCreateMockPaymentIntent() throws Exception {
        // Find one of the seeded products
        Product product = productRepository.findAll().get(0);
        assertNotNull(product);

        String clientSecret = orderService.createPaymentIntent(product.getId());
        assertNotNull(clientSecret);
        assertTrue(clientSecret.startsWith("mock_secret_") || !clientSecret.isEmpty());
    }

    @Test
    void testCompleteOrderAndValidate() throws Exception {
        Product product = new Product();
        product.setName("Test License Course");
        product.setPrice(new BigDecimal("19.99"));
        product = productRepository.save(product);

        // Complete purchase
        LicenseKey key = orderService.completeOrder(product.getId(), "tester@example.com", "pi_test_12345");
        assertNotNull(key);
        assertNotNull(key.getKeyString());
        assertEquals("tester@example.com", key.getCustomerEmail());
        assertTrue(key.isActive());

        // Validate key
        boolean isValid = orderService.validateLicense(key.getKeyString());
        assertTrue(isValid);

        // Fetch secure URL
        String url = orderService.getSecureDownloadUrl(key.getKeyString());
        assertNotNull(url);
        assertTrue(url.contains(key.getKeyString()));

        // Check analytics
        Map<String, Object> analytics = orderService.getDashboardAnalytics();
        assertTrue((Long) analytics.get("totalSalesCount") > 0);
        assertTrue((Long) analytics.get("activeKeysCount") > 0);
    }
}
