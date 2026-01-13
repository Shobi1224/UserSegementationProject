package com.usersegmentation.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class InteractionEvent {
    private String eventId;
    private String userId;
    private String productId;
    private String category;
    private EventType eventType;
    private LocalDateTime eventTime;
    
    public enum EventType {
        VIEW,
        ADD_TO_CART
    }
}
