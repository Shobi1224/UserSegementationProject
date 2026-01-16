package com.usersegmentation.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class UserSegment {
    
    private String userId;
    private Segment segment;  
    private String rfmSegment;  
    private String demographicSegment;  
    private Integer totalPurchases;
    private BigDecimal totalAmount;
    private LocalDateTime lastPurchaseDate;
    private LocalDateTime updatedAt;
    
    public enum Segment {
        HIGHLY_ACTIVE,
        ACTIVE,
        INACTIVE,
        NEW
    }
}
