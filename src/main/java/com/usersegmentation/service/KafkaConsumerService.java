package com.usersegmentation.service;

import com.usersegmentation.model.PurchaseEvent;
import com.usersegmentation.model.InteractionEvent;
import com.usersegmentation.model.UserProfile;
import com.usersegmentation.repository.StarRocksRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
@Slf4j
public class KafkaConsumerService {

    private final StarRocksRepository starRocksRepository;

    @KafkaListener(
            topics = "${app.kafka.topic.purchase-events}",
            groupId = "${spring.kafka.consumer.group-id}",
            containerFactory = "kafkaListenerContainerFactory"
    )
    public void consumePurchaseEvent(PurchaseEvent event) {
        try {
            log.info("Received purchase event - EventID: {}, UserID: {}, Category: {}, Amount: {}",
                    event.getEventId(), event.getUserId(), event.getCategory(), event.getAmount());
    
            starRocksRepository.insertPurchaseEvent(event);
            starRocksRepository.updatePurchaseMetrics(event);
            starRocksRepository.updateCategoryInterest(event.getUserId(), event.getCategory(), 10, 0, 0);
            
            log.debug("Successfully stored purchase event and updated metrics - EventID: {}", event.getEventId());
            
        } catch (Exception e) {
            log.error("Error processing purchase event - EventID: {}, Error: {}",
                    event.getEventId(), e.getMessage(), e);
        }
    }
    
    @KafkaListener(
            topics = "${app.kafka.topic.interaction-events}",
            groupId = "${spring.kafka.consumer.group-id}",
            containerFactory = "kafkaListenerContainerFactory"
    )
    public void consumeInteractionEvent(InteractionEvent event) {
        try {
            log.info("Received interaction event - Type: {}, UserID: {}, Category: {}",
                    event.getEventType(), event.getUserId(), event.getCategory());
    
            starRocksRepository.insertInteractionEvent(event);
            
       
            int viewScore = event.getEventType() == InteractionEvent.EventType.VIEW ? 1 : 0;
            int cartScore = event.getEventType() == InteractionEvent.EventType.ADD_TO_CART ? 3 : 0;
            starRocksRepository.updateCategoryInterest(event.getUserId(), event.getCategory(), 0, viewScore, cartScore);
            
            log.debug("Successfully stored interaction event and updated category interest - EventID: {}", event.getEventId());
            
        } catch (Exception e) {
            log.error("Error processing interaction event - EventID: {}, Error: {}",
                    event.getEventId(), e.getMessage(), e);
        }
    }
    
    @KafkaListener(
            topics = "${app.kafka.topic.user-profiles}",
            groupId = "${spring.kafka.consumer.group-id}",
            containerFactory = "kafkaListenerContainerFactory"
    )
    public void consumeUserProfile(UserProfile profile) {
        try {
            log.info("Received user profile - UserID: {}, Age: {}, Gender: {}, City: {}, Income: {}",
                    profile.getUserId(), profile.getAge(), profile.getGender(), 
                    profile.getCity(), profile.getIncomeBand());
    
            starRocksRepository.insertUserProfile(profile);
            
            log.debug("Successfully stored user profile - UserID: {}", profile.getUserId());
            
        } catch (Exception e) {
            log.error("Error processing user profile - UserID: {}, Error: {}",
                    profile.getUserId(), e.getMessage(), e);
        }
    }
}
