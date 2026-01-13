package com.usersegmentation.service;

import com.usersegmentation.model.PurchaseEvent;
import com.usersegmentation.model.InteractionEvent;
import com.usersegmentation.model.UserProfile;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.support.SendResult;
import org.springframework.stereotype.Service;

import java.util.concurrent.CompletableFuture;

@Service
@RequiredArgsConstructor
@Slf4j
public class KafkaProducerService {

    private final KafkaTemplate<String, PurchaseEvent> purchaseKafkaTemplate;
    private final KafkaTemplate<String, InteractionEvent> interactionKafkaTemplate;
    private final KafkaTemplate<String, UserProfile> userProfileKafkaTemplate;

    @Value("${app.kafka.topic.purchase-events}")
    private String purchaseEventsTopic;
    
    @Value("${app.kafka.topic.interaction-events}")
    private String interactionEventsTopic;
    
    @Value("${app.kafka.topic.user-profiles}")
    private String userProfilesTopic;

    public void sendPurchaseEvent(PurchaseEvent event) {
        log.debug("Sending purchase event: {}", event);
        
        CompletableFuture<SendResult<String, PurchaseEvent>> future = 
                purchaseKafkaTemplate.send(purchaseEventsTopic, event.getUserId(), event);
        
        future.whenComplete((result, ex) -> {
            if (ex == null) {
                log.info("Purchase event sent - EventID: {}, UserID: {}, Category: {}, Amount: {}",
                        event.getEventId(), 
                        event.getUserId(),
                        event.getCategory(),
                        event.getAmount());
            } else {
                log.error("Failed to send purchase event - EventID: {}, UserID: {}, Error: {}",
                        event.getEventId(), 
                        event.getUserId(),
                        ex.getMessage());
            }
        });
    }
    
    public void sendInteractionEvent(InteractionEvent event) {
        log.debug("Sending interaction event: {}", event);
        
        CompletableFuture<SendResult<String, InteractionEvent>> future = 
                interactionKafkaTemplate.send(interactionEventsTopic, event.getUserId(), event);
        
        future.whenComplete((result, ex) -> {
            if (ex == null) {
                log.info("Interaction event sent - Type: {}, UserID: {}, Category: {}",
                        event.getEventType(), 
                        event.getUserId(),
                        event.getCategory());
            } else {
                log.error("Failed to send interaction event - EventID: {}, Error: {}",
                        event.getEventId(), 
                        ex.getMessage());
            }
        });
    }
    
    public void sendUserProfile(UserProfile profile) {
        log.debug("Sending user profile: {}", profile);
        
        CompletableFuture<SendResult<String, UserProfile>> future = 
                userProfileKafkaTemplate.send(userProfilesTopic, profile.getUserId(), profile);
        
        future.whenComplete((result, ex) -> {
            if (ex == null) {
                log.info("User profile sent - UserID: {}, City: {}, Income: {}",
                        profile.getUserId(), 
                        profile.getCity(),
                        profile.getIncomeBand());
            } else {
                log.error("Failed to send user profile - UserID: {}, Error: {}",
                        profile.getUserId(), 
                        ex.getMessage());
            }
        });
    }
}
