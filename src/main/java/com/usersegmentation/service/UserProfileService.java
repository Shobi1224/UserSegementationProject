package com.usersegmentation.service;

import com.usersegmentation.model.UserProfile;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.List;
import java.util.Random;

@Service
@RequiredArgsConstructor
@Slf4j
public class UserProfileService {

    private final KafkaTemplate<String, UserProfile> userProfileKafkaTemplate;
    
    @Value("${app.kafka.topic.user-profiles}")
    private String userProfileTopic;
    
    private static final List<String> CITIES = Arrays.asList("New York", "Los Angeles", "Chicago", "Houston", "Phoenix");
    private static final List<String> INCOME_BANDS = Arrays.asList("Low", "Medium", "High");
    private static final List<String> GENDERS = Arrays.asList("M", "F");
    private static final Random random = new Random();
    
    
    @EventListener(ApplicationReadyEvent.class)
    public void initializeUserProfiles() {
        log.info("Initializing user profiles for 10 test users...");
        
        for (int i = 1; i <= 10; i++) {
            String userId = String.format("user_%03d", i);
            
            UserProfile profile = UserProfile.builder()
                    .userId(userId)
                    .age(25 + random.nextInt(31)) // Age between 25-55
                    .gender(GENDERS.get(random.nextInt(GENDERS.size())))
                    .city(CITIES.get(random.nextInt(CITIES.size())))
                    .incomeBand(INCOME_BANDS.get(random.nextInt(INCOME_BANDS.size())))
                    .updatedAt(LocalDateTime.now())
                    .build();
            
            userProfileKafkaTemplate.send(userProfileTopic, userId, profile);
            log.info("Sent profile for {}: Age={}, Gender={}, City={}, Income={}", 
                    userId, profile.getAge(), profile.getGender(), profile.getCity(), profile.getIncomeBand());
        }
        
        log.info("User profile initialization complete!");
    }
}
