package com.usersegmentation.service;

import com.usersegmentation.model.PurchaseEvent;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Random;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Slf4j
public class EventSimulatorService {

    private final KafkaProducerService kafkaProducerService;
    private final Random random = new Random();

    // Simulate events every 5 seconds (configurable)
    @Scheduled(fixedDelay = 5000, initialDelay = 10000)
    public void simulatePurchaseEvents() {
        int numberOfEvents = random.nextInt(3) + 1; // 1-3 events per batch
        
        for (int i = 0; i < numberOfEvents; i++) {
            PurchaseEvent event = generateRandomPurchaseEvent();
            kafkaProducerService.sendPurchaseEvent(event);
        }
        
        log.debug("Simulated {} purchase events", numberOfEvents);
    }

    private PurchaseEvent generateRandomPurchaseEvent() {
        // Generate random user (user_001 to user_100)
        String userId = String.format("user_%03d", random.nextInt(100) + 1);
        
        // Generate random amount between $10 and $500
        double amount = 10 + (random.nextDouble() * 490);
        BigDecimal roundedAmount = BigDecimal.valueOf(amount).setScale(2, java.math.RoundingMode.HALF_UP);
        
        return PurchaseEvent.builder()
                .eventId("evt_" + UUID.randomUUID().toString())
                .userId(userId)
                .purchaseId("purch_" + UUID.randomUUID().toString())
                .amount(roundedAmount)
                .timestamp(LocalDateTime.now())
                .build();
    }
}
