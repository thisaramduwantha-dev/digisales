package com.example.digisales.service;

import com.example.digisales.model.LicenseKey;
import com.example.digisales.repository.LicenseKeyRepository;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.util.List;

@Component
public class LicenseExpiryScheduler {

    private final LicenseKeyRepository licenseKeyRepository;

    public LicenseExpiryScheduler(LicenseKeyRepository licenseKeyRepository) {
        this.licenseKeyRepository = licenseKeyRepository;
    }

    /**
     * Periodically checks and expires license keys that have passed their expiration date.
     * Runs every minute: "0 * * * * ?"
     */
    @Scheduled(cron = "0 * * * * ?")
    public void checkExpiredLicenses() {
        System.out.println(" [CRON] Running automatic license key expiry check...");
        LocalDateTime now = LocalDateTime.now();
        List<LicenseKey> expiredKeys = licenseKeyRepository.findAllByExpiryDateBeforeAndActiveTrue(now);

        if (expiredKeys.isEmpty()) {
            System.out.println(" [CRON] No expired license keys found.");
            return;
        }

        System.out.println(" [CRON] Found " + expiredKeys.size() + " expired keys. Updating status...");
        for (LicenseKey key : expiredKeys) {
            key.setActive(false);
            System.out.println(" [CRON] Expired: Key=" + key.getKeyString() + ", Email=" + key.getCustomerEmail());
        }

        licenseKeyRepository.saveAll(expiredKeys);
        System.out.println(" [CRON] Expiry updates saved successfully.");
    }
}
