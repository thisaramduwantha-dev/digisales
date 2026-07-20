package com.example.digisales.repository;

import com.example.digisales.model.LicenseKey;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Repository
public interface LicenseKeyRepository extends JpaRepository<LicenseKey, Long> {
    Optional<LicenseKey> findByKeyString(String keyString);

    // Expire වෙච්ච නමුත් තවමත් Active කියලා තියෙන Keys සෙවීමට (For Cron Job)
    List<LicenseKey> findAllByExpiryDateBeforeAndActiveTrue(LocalDateTime now);

    // Analytics සඳහා මුළු ගණන් සෙවීමට
    long countByActiveTrue();
    long countByActiveFalse();
}