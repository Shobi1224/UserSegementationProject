package com.usersegmentation.dto;

import com.usersegmentation.model.UserSegment;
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
public class UserSegmentResponse {
    
    private String userId;
    private String activitySegment;
    private String rfmSegment;
    private String demographicSegment;
    private Integer totalPurchases;
    private BigDecimal totalAmount;
    private LocalDateTime lastPurchaseDate;
    private LocalDateTime updatedAt;
    
    public static UserSegmentResponse from(UserSegment userSegment) {
        return UserSegmentResponse.builder()
                .userId(userSegment.getUserId())
                .activitySegment(userSegment.getSegment() != null ? userSegment.getSegment().name() : null)
                .rfmSegment(userSegment.getRfmSegment())
                .demographicSegment(userSegment.getDemographicSegment())
                .totalPurchases(userSegment.getTotalPurchases())
                .totalAmount(userSegment.getTotalAmount())
                .lastPurchaseDate(userSegment.getLastPurchaseDate())
                .updatedAt(userSegment.getUpdatedAt())
                .build();
    }
}
