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
    private SegmentType segment;
    private Integer totalPurchases;
    private BigDecimal totalAmount;
    private LocalDateTime lastPurchaseDate;
    private LocalDateTime updatedAt;
    
    public enum SegmentType {
        HIGHLY_ACTIVE,
        ACTIVE,
        INACTIVE
    }
}
