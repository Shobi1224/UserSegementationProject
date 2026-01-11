package com.usersegmentation.service;

import com.usersegmentation.model.UserSegment;
import com.usersegmentation.repository.StarRocksRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

@Service
@RequiredArgsConstructor
@Slf4j
public class SegmentationService {

    private final StarRocksRepository repository;

    @Value("${app.segmentation.lookback-days}")
    private int lookbackDays;

    @Value("${app.segmentation.rules.highly-active.min-purchases}")
    private int highlyActiveMinPurchases;

    @Value("${app.segmentation.rules.highly-active.min-amount}")
    private double highlyActiveMinAmount;

    @Value("${app.segmentation.rules.active.min-purchases}")
    private int activeMinPurchases;

    @Value("${app.segmentation.rules.active.min-amount}")
    private double activeMinAmount;

    @Scheduled(cron = "${app.segmentation.cron}")
    public void performSegmentation() {
        log.info("Starting user segmentation process...");
        
        try {
            long startTime = System.currentTimeMillis();
            
            // Get user statistics from last N days
            List<StarRocksRepository.UserStatistics> userStatistics = 
                    repository.getUserStatistics(lookbackDays);
            
            log.info("Retrieved statistics for {} users", userStatistics.size());
            
            // Calculate segments for each user
            int processedCount = 0;
            for (StarRocksRepository.UserStatistics stats : userStatistics) {
                UserSegment segment = calculateSegment(stats);
                repository.upsertUserSegment(segment);
                processedCount++;
            }
            
            long duration = System.currentTimeMillis() - startTime;
            log.info("Segmentation completed: {} users processed in {} ms", 
                    processedCount, duration);
            
        } catch (Exception e) {
            log.error("Error during segmentation process", e);
        }
    }

    public UserSegment calculateSegment(StarRocksRepository.UserStatistics stats) {
        UserSegment.SegmentType segmentType = determineSegmentType(
                stats.getTotalPurchases(),
                stats.getTotalAmount()
        );
        
        return UserSegment.builder()
                .userId(stats.getUserId())
                .segment(segmentType)
                .totalPurchases(stats.getTotalPurchases())
                .totalAmount(stats.getTotalAmount())
                .lastPurchaseDate(stats.getLastPurchaseDate())
                .updatedAt(LocalDateTime.now())
                .build();
    }

    private UserSegment.SegmentType determineSegmentType(int totalPurchases, BigDecimal totalAmount) {
        double amount = totalAmount.doubleValue();
        
        // Highly Active: 10+ purchases OR total amount > $1000
        if (totalPurchases >= highlyActiveMinPurchases || amount >= highlyActiveMinAmount) {
            return UserSegment.SegmentType.HIGHLY_ACTIVE;
        }
        
        // Active: 3-9 purchases OR total amount $300-$1000
        if (totalPurchases >= activeMinPurchases || amount >= activeMinAmount) {
            return UserSegment.SegmentType.ACTIVE;
        }
        
        // Inactive: < 3 purchases AND total amount < $300
        return UserSegment.SegmentType.INACTIVE;
    }

    // Manual trigger for segmentation
    public void triggerSegmentation() {
        log.info("Manual segmentation trigger received");
        performSegmentation();
    }

    // Get user segment
    public UserSegment getUserSegment(String userId) {
        return repository.getUserSegment(userId)
                .orElseThrow(() -> new RuntimeException("User segment not found for userId: " + userId));
    }

    // Get all segments
    public List<UserSegment> getAllSegments() {
        return repository.getAllUserSegments();
    }

    // Get segments by type
    public List<UserSegment> getSegmentsByType(UserSegment.SegmentType segmentType) {
        return repository.getSegmentsByType(segmentType);
    }
}
