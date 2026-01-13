package com.usersegmentation.service;

import com.usersegmentation.repository.StarRocksRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
@Slf4j
public class SegmentationService {

    private final StarRocksRepository repository;

    @Value("${app.segmentation.lookback-days}")
    private int lookbackDays;

    @Value("${app.segmentation.rules.highly-active.min-purchases}")
    private int highlyActiveMinPurchases;

    @Value("${app.segmentation.rules.active.min-purchases}")
    private int activeMinPurchases;

    @Scheduled(cron = "${app.segmentation.cron}")
    public void performSegmentation() {
        log.info("Starting comprehensive user segmentation (StarRocks aggregate tables)...");
        
        try {
            long startTime = System.currentTimeMillis();
            
           
            repository.performActivitySegmentation(
                    highlyActiveMinPurchases, 
                    activeMinPurchases
            );
            
           
            repository.performRFMSegmentation();
            
           
            repository.performDemographicSegmentation();
            
            
            
            long duration = System.currentTimeMillis() - startTime;
            log.info("All segmentations completed in {} ms (Activity + RFM + Demographic)", duration);
            log.info("Category interest scores are maintained in real-time via aggregate table");
            
        } catch (Exception e) {
            log.error("Error during segmentation process", e);
        }
    }

   
    public void triggerSegmentation() {
        log.info("Manual segmentation trigger received");
        performSegmentation();
    }
}
