package com.usersegmentation.service;

import com.usersegmentation.model.PurchaseEvent;
import com.usersegmentation.model.InteractionEvent;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.List;
import java.util.Random;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Slf4j
public class EventSimulatorService {

    private final KafkaProducerService kafkaProducerService;
    private final Random random = new Random();
    
    private static final List<String> CATEGORIES = Arrays.asList(
        "Electronics", "Clothing", "Food", "Books", "Sports"
    );
    
   
    private final long startTime = System.currentTimeMillis();
    
    
    private static final List<String> USERS_TO_STOP = Arrays.asList("user_005", "user_007", "user_009", "user_010");
    private static final long STOP_EVENTS_AFTER_SECONDS = 120; 
    
   
    private static final int[] USER_WEIGHTS = {20, 20, 20, 10, 10, 10, 3, 3, 2, 2}; // Total = 100
   
    private boolean shouldStopUser(String userId) {
        long elapsedSeconds = (System.currentTimeMillis() - startTime) / 1000;
        return elapsedSeconds > STOP_EVENTS_AFTER_SECONDS && USERS_TO_STOP.contains(userId);
    }

    @Scheduled(fixedDelay = 5000, initialDelay = 10000)
    public void simulatePurchaseEvents() {
        int numberOfEvents = random.nextInt(2) + 1; 
        
        for (int i = 0; i < numberOfEvents; i++) {
            String userId = selectWeightedUser();
            
          
            if (shouldStopUser(userId)) {
                log.debug("Skipping purchase event for {} (demo: user stopped after 2 minutes)", userId);
                continue;
            }
            
            PurchaseEvent event = generateRandomPurchaseEvent(userId);
            kafkaProducerService.sendPurchaseEvent(event);
        }
        
        log.debug("Simulated {} purchase events", numberOfEvents);
    }
    
   
    @Scheduled(fixedDelay = 3000, initialDelay = 12000)
    public void simulateViewEvents() {
        int numberOfEvents = random.nextInt(3) + 2; 
        
        for (int i = 0; i < numberOfEvents; i++) {
            String userId = selectWeightedUser();
            
            
            if (shouldStopUser(userId)) {
                log.debug("Skipping view event for {} (demo: user stopped after 2 minutes)", userId);
                continue;
            }
            
            InteractionEvent event = generateRandomInteractionEvent(InteractionEvent.EventType.VIEW, userId);
            kafkaProducerService.sendInteractionEvent(event);
        }
        
        log.debug("Simulated {} view events", numberOfEvents);
    }
    
    
    @Scheduled(fixedDelay = 4000, initialDelay = 11000)
    public void simulateCartEvents() {
        int numberOfEvents = random.nextInt(2) + 1; // 1-2 cart events
        
        for (int i = 0; i < numberOfEvents; i++) {
            String userId = selectWeightedUser();
            
            
            if (shouldStopUser(userId)) {
                log.debug("Skipping cart event for {} (demo: user stopped after 2 minutes)", userId);
                continue;
            }
            
            InteractionEvent event = generateRandomInteractionEvent(InteractionEvent.EventType.ADD_TO_CART, userId);
            kafkaProducerService.sendInteractionEvent(event);
        }
        
        log.debug("Simulated {} add-to-cart events", numberOfEvents);
    }

    private PurchaseEvent generateRandomPurchaseEvent(String userId) {
        String category = CATEGORIES.get(random.nextInt(CATEGORIES.size()));
        
      
        double amount = 10 + (random.nextDouble() * 490);
        BigDecimal roundedAmount = BigDecimal.valueOf(amount).setScale(2, java.math.RoundingMode.HALF_UP);
        
        return PurchaseEvent.builder()
                .eventId("evt_" + UUID.randomUUID().toString())
                .userId(userId)
                .productId("prod_" + UUID.randomUUID().toString().substring(0, 8))
                .category(category)
                .amount(roundedAmount)
                .timestamp(LocalDateTime.now())
                .build();
    }
    
    private InteractionEvent generateRandomInteractionEvent(InteractionEvent.EventType eventType, String userId) {
        String category = CATEGORIES.get(random.nextInt(CATEGORIES.size()));
        
        return InteractionEvent.builder()
                .eventId("int_" + UUID.randomUUID().toString())
                .userId(userId)
                .productId("prod_" + UUID.randomUUID().toString().substring(0, 8))
                .category(category)
                .eventType(eventType)
                .eventTime(LocalDateTime.now())
                .build();
    }
    
   
    private String selectWeightedUser() {
        int totalWeight = 100;
        int randomWeight = random.nextInt(totalWeight);
        
        int cumulativeWeight = 0;
        for (int i = 0; i < USER_WEIGHTS.length; i++) {
            cumulativeWeight += USER_WEIGHTS[i];
            if (randomWeight < cumulativeWeight) {
                return String.format("user_%03d", i + 1);
            }
        }
        
        return "user_001"; 
    }
}
