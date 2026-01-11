package com.usersegmentation.service;

import com.usersegmentation.model.PurchaseEvent;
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

    private final KafkaTemplate<String, PurchaseEvent> kafkaTemplate;

    @Value("${app.kafka.topic.purchase-events}")
    private String purchaseEventsTopic;

    public void sendPurchaseEvent(PurchaseEvent event) {
        log.debug("Sending purchase event: {}", event);
        
        CompletableFuture<SendResult<String, PurchaseEvent>> future = 
                kafkaTemplate.send(purchaseEventsTopic, event.getUserId(), event);
        
        future.whenComplete((result, ex) -> {
            if (ex == null) {
                log.info("Event sent successfully - EventID: {}, UserID: {}, Partition: {}, Offset: {}",
                        event.getEventId(), 
                        event.getUserId(),
                        result.getRecordMetadata().partition(),
                        result.getRecordMetadata().offset());
            } else {
                log.error("Failed to send event - EventID: {}, UserID: {}, Error: {}",
                        event.getEventId(), 
                        event.getUserId(),
                        ex.getMessage());
            }
        });
    }
}
