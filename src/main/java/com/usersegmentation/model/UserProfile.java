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
public class UserProfile {
    private String userId;
    private Integer age;
    private String gender;
    private String city;
    private String incomeBand;
    private LocalDateTime updatedAt;
}
