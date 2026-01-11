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
        
        log.info("Received purchase event request - UserId: {}, PurchaseId: {}, Amount: {}",
                request.getUserId(), request.getPurchaseId(), request.getAmount());
        
        // Create event with generated eventId and timestamp
        PurchaseEvent event = PurchaseEvent.builder()
                .eventId("evt_" + UUID.randomUUID().toString())
                .userId(request.getUserId())
                .purchaseId(request.getPurchaseId())
                .amount(request.getAmount())
                .timestamp(LocalDateTime.now())
                .build();
        
        // Send to Kafka
        kafkaProducerService.sendPurchaseEvent(event);
        
        Map<String, Object> response = new HashMap<>();
        response.put("status", "success");
        response.put("message", "Purchase event submitted successfully");
        response.put("eventId", event.getEventId());
        response.put("timestamp", event.getTimestamp());
        
        return ResponseEntity.status(HttpStatus.ACCEPTED).body(response);
    }

    @GetMapping("/health")
    public ResponseEntity<Map<String, String>> health() {
        Map<String, String> response = new HashMap<>();
        response.put("status", "UP");
        response.put("service", "Event API");
        return ResponseEntity.ok(response);
    }
}
