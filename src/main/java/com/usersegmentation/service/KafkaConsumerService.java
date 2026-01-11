package com.usersegmentation.service;

import com.usersegmentation.model.PurchaseEvent;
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
            log.info("Received purchase event - EventID: {}, UserID: {}, Amount: {}",
                    event.getEventId(), event.getUserId(), event.getAmount());
            
            // Store event in StarRocks
            starRocksRepository.insertPurchaseEvent(event);
            
            log.debug("Successfully stored event in StarRocks - EventID: {}", event.getEventId());
            
        } catch (Exception e) {
            log.error("Error processing purchase event - EventID: {}, Error: {}",
                    event.getEventId(), e.getMessage(), e);
            // In production: implement retry logic or dead letter queue
        }
    }
}
