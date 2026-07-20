package com.example.digisales;

import com.example.digisales.model.Product;
import com.example.digisales.repository.ProductRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;
import java.math.BigDecimal;
import java.util.List;

@Component
public class DataInitializer implements CommandLineRunner {

    private final ProductRepository productRepository;

    public DataInitializer(ProductRepository productRepository) {
        this.productRepository = productRepository;
    }

    @Override
    public void run(String... args) throws Exception {
        // template.setId(1L); <- මේක අයින් කරන්න
        Product template = new Product();
        template.setName("Premium HTML Portfolio Template");
        template.setPrice(new BigDecimal("29.99"));

        // ebook.setId(2L); <- මේකත් අයින් කරන්න
        Product ebook = new Product();
        ebook.setName("Freelancing 101 Mastery Ebook Bundle");
        ebook.setPrice(new BigDecimal("14.99"));

        productRepository.saveAll(List.of(template, ebook));
        System.out.println(" [DATABASE] Mock products initialized successfully.");

    }
}