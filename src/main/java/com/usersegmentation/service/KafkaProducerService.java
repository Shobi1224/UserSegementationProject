package com.usersegmentation.service;

import com.usersegmentation.model.PurchaseEvent;
import com.usersegmentation.model.InteractionEvent;
import com.usersegmentation.model.UserProfile;
import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.Timer;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.support.SendResult;
import org.springframework.stereotype.Service;

import java.util.concurrent.CompletableFuture;

@Service
@Slf4j
public class KafkaProducerService {

    private final KafkaTemplate<String, PurchaseEvent> purchaseKafkaTemplate;
    private final KafkaTemplate<String, InteractionEvent> interactionKafkaTemplate;
    private final KafkaTemplate<String, UserProfile> userProfileKafkaTemplate;
    
    // Metrics
    private final Counter purchaseEventsSentCounter;
    private final Counter purchaseEventsFailedCounter;
    private final Counter interactionEventsSentCounter;
    private final Counter interactionEventsFailedCounter;
    private final Counter userProfilesSentCounter;
    private final Counter userProfilesFailedCounter;
    private final Timer purchaseEventTimer;
    private final Timer interactionEventTimer;

    @Value("${app.kafka.topic.purchase-events}")
    private String purchaseEventsTopic;
    
    @Value("${app.kafka.topic.interaction-events}")
    private String interactionEventsTopic;
    
    @Value("${app.kafka.topic.user-profiles}")
    private String userProfilesTopic;

    public KafkaProducerService(
            KafkaTemplate<String, PurchaseEvent> purchaseKafkaTemplate,
            KafkaTemplate<String, InteractionEvent> interactionKafkaTemplate,
            KafkaTemplate<String, UserProfile> userProfileKafkaTemplate,
            MeterRegistry meterRegistry) {
        
        this.purchaseKafkaTemplate = purchaseKafkaTemplate;
        this.interactionKafkaTemplate = interactionKafkaTemplate;
        this.userProfileKafkaTemplate = userProfileKafkaTemplate;
        
        // Initialize metrics
        this.purchaseEventsSentCounter = Counter.builder("kafka.producer.purchase.events.sent")
                .description("Total number of purchase events sent to Kafka")
                .tag("topic", "purchase-events")
                .register(meterRegistry);
                
        this.purchaseEventsFailedCounter = Counter.builder("kafka.producer.purchase.events.failed")
                .description("Total number of failed purchase events")
                .tag("topic", "purchase-events")
                .register(meterRegistry);
                
        this.interactionEventsSentCounter = Counter.builder("kafka.producer.interaction.events.sent")
                .description("Total number of interaction events sent to Kafka")
                .tag("topic", "interaction-events")
                .register(meterRegistry);
                
        this.interactionEventsFailedCounter = Counter.builder("kafka.producer.interaction.events.failed")
                .description("Total number of failed interaction events")
                .tag("topic", "interaction-events")
                .register(meterRegistry);
                
        this.userProfilesSentCounter = Counter.builder("kafka.producer.user.profiles.sent")
                .description("Total number of user profiles sent to Kafka")
                .tag("topic", "user-profiles")
                .register(meterRegistry);
                
        this.userProfilesFailedCounter = Counter.builder("kafka.producer.user.profiles.failed")
                .description("Total number of failed user profiles")
                .tag("topic", "user-profiles")
                .register(meterRegistry);
                
        this.purchaseEventTimer = Timer.builder("kafka.producer.purchase.events.duration")
                .description("Time taken to send purchase events")
                .register(meterRegistry);
                
        this.interactionEventTimer = Timer.builder("kafka.producer.interaction.events.duration")
                .description("Time taken to send interaction events")
                .register(meterRegistry);
    }

    public void sendPurchaseEvent(PurchaseEvent event) {
        log.debug("Sending purchase event: {}", event);
        
        purchaseEventTimer.record(() -> {
            CompletableFuture<SendResult<String, PurchaseEvent>> future = 
                    purchaseKafkaTemplate.send(purchaseEventsTopic, event.getUserId(), event);
            
            future.whenComplete((result, ex) -> {
                if (ex == null) {
                    purchaseEventsSentCounter.increment();
                    log.info("Purchase event sent - EventID: {}, UserID: {}, Category: {}, Amount: {}",
                            event.getEventId(), 
                            event.getUserId(),
                            event.getCategory(),
                            event.getAmount());
                } else {
                    purchaseEventsFailedCounter.increment();
                    log.error("Failed to send purchase event - EventID: {}, UserID: {}, Error: {}",
                            event.getEventId(), 
                            event.getUserId(),
                            ex.getMessage());
                }
            });
        });
    }
    
    public void sendInteractionEvent(InteractionEvent event) {
        log.debug("Sending interaction event: {}", event);
        
        interactionEventTimer.record(() -> {
            CompletableFuture<SendResult<String, InteractionEvent>> future = 
                    interactionKafkaTemplate.send(interactionEventsTopic, event.getUserId(), event);
            
            future.whenComplete((result, ex) -> {
                if (ex == null) {
                    interactionEventsSentCounter.increment();
                    log.info("Interaction event sent - Type: {}, UserID: {}, Category: {}",
                            event.getEventType(), 
                            event.getUserId(),
                            event.getCategory());
                } else {
                    interactionEventsFailedCounter.increment();
                    log.error("Failed to send interaction event - EventID: {}, Error: {}",
                            event.getEventId(), 
                            ex.getMessage());
                }
            });
        });
    }
    
    public void sendUserProfile(UserProfile profile) {
        log.debug("Sending user profile: {}", profile);
        
        CompletableFuture<SendResult<String, UserProfile>> future = 
                userProfileKafkaTemplate.send(userProfilesTopic, profile.getUserId(), profile);
        
        future.whenComplete((result, ex) -> {
            if (ex == null) {
                userProfilesSentCounter.increment();
                log.info("User profile sent - UserID: {}, City: {}, Income: {}",
                        profile.getUserId(), 
                        profile.getCity(),
                        profile.getIncomeBand());
            } else {
                userProfilesFailedCounter.increment();
                log.error("Failed to send user profile - UserID: {}, Error: {}",
                        profile.getUserId(), 
                        ex.getMessage());
            }
        });
    }
}
