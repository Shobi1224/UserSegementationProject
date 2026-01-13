package com.usersegmentation.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class InteractionEventRequest {
    private String userId;
    private String productId;
    private String category;
    private String eventType; 
}
