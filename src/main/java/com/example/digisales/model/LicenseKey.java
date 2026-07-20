package com.example.digisales.model;

import jakarta.persistence.*;
import lombok.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "license_keys")
@Getter @Setter
@NoArgsConstructor
@AllArgsConstructor
public class LicenseKey {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String keyString;
    private String customerEmail;
    private boolean active;
    private LocalDateTime expiryDate;
    private String paymentIntentId; // අලුතින් එකතු කළා (For Tracking)

    @ManyToOne
    @JoinColumn(name = "product_id")
    private Product product;
}