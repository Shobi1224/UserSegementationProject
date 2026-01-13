package com.usersegmentation.controller;

import com.usersegmentation.dto.PurchaseEventRequest;
import com.usersegmentation.model.PurchaseEvent;
import com.usersegmentation.service.KafkaProducerService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/api/events")
@RequiredArgsConstructor
@Slf4j
public class EventController {

    private final KafkaProducerService kafkaProducerService;

    @PostMapping("/purchase")
    public ResponseEntity<Map<String, Object>> submitPurchaseEvent(
            @Valid @RequestBody PurchaseEventRequest request) {
        
        log.info("Received purchase event request - UserId: {}, ProductId: {}, Category: {}, Amount: {}",
                request.getUserId(), request.getProductId(), request.getCategory(), request.getAmount());
    
        PurchaseEvent event = PurchaseEvent.builder()
                .eventId("evt_" + UUID.randomUUID().toString())
                .userId(request.getUserId())
                .productId(request.getProductId())
                .category(request.getCategory())
                .amount(request.getAmount())
                .timestamp(LocalDateTime.now())
                .build();
        
        kafkaProducerService.sendPurchaseEvent(event);
        
        Map<String, Object> response = new HashMap<>();
        response.put("status", "success");
        response.put("message", "Purchase event submitted successfully");
        response.put("eventId", event.getEventId());
        response.put("timestamp", event.getTimestamp());
        
        return ResponseEntity.status(HttpStatus.ACCEPTED).body(response);
    }

    
}
