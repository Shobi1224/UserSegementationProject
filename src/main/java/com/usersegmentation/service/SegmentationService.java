package com.usersegmentation.service;

import com.usersegmentation.repository.StarRocksRepository;
import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.Timer;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

@Service
@Slf4j
public class SegmentationService {

    private final StarRocksRepository repository;
    private final Counter segmentationSuccessCounter;
    private final Counter segmentationFailureCounter;
    private final Timer segmentationTimer;
    private final Timer activitySegmentationTimer;
    private final Timer rfmSegmentationTimer;
    private final Timer demographicSegmentationTimer;

    @Value("${app.segmentation.lookback-days}")
    private int lookbackDays;

    @Value("${app.segmentation.rules.highly-active.min-purchases}")
    private int highlyActiveMinPurchases;

    @Value("${app.segmentation.rules.active.min-purchases}")
    private int activeMinPurchases;

    public SegmentationService(StarRocksRepository repository, MeterRegistry meterRegistry) {
        this.repository = repository;
        
        // Initialize metrics
        this.segmentationSuccessCounter = Counter.builder("segmentation.runs.success")
                .description("Total number of successful segmentation runs")
                .register(meterRegistry);
                
        this.segmentationFailureCounter = Counter.builder("segmentation.runs.failure")
                .description("Total number of failed segmentation runs")
                .register(meterRegistry);
                
        this.segmentationTimer = Timer.builder("segmentation.duration")
                .description("Total time taken for complete segmentation")
                .register(meterRegistry);
                
        this.activitySegmentationTimer = Timer.builder("segmentation.activity.duration")
                .description("Time taken for activity segmentation")
                .register(meterRegistry);
                
        this.rfmSegmentationTimer = Timer.builder("segmentation.rfm.duration")
                .description("Time taken for RFM segmentation")
                .register(meterRegistry);
                
        this.demographicSegmentationTimer = Timer.builder("segmentation.demographic.duration")
                .description("Time taken for demographic segmentation")
                .register(meterRegistry);
    }

    @Scheduled(cron = "${app.segmentation.cron}")
    public void performSegmentation() {
        log.info("Starting comprehensive user segmentation (StarRocks aggregate tables)...");
        
        segmentationTimer.record(() -> {
            try {
                // Activity Segmentation
                activitySegmentationTimer.record(() -> {
                    repository.performActivitySegmentation(
                            highlyActiveMinPurchases, 
                            activeMinPurchases
                    );
                });
                
                // RFM Segmentation
                rfmSegmentationTimer.record(() -> {
                    repository.performRFMSegmentation();
                });
                
                // Demographic Segmentation
                demographicSegmentationTimer.record(() -> {
                    repository.performDemographicSegmentation();
                });
                
                segmentationSuccessCounter.increment();
                log.info("All segmentations completed successfully (Activity + RFM + Demographic)");
                log.info("Category interest scores are maintained in real-time via aggregate table");
                
            } catch (Exception e) {
                segmentationFailureCounter.increment();
                log.error("Error during segmentation process", e);
            }
        });
    }

   
    public void triggerSegmentation() {
        log.info("Manual segmentation trigger received");
        performSegmentation();
    }
}
