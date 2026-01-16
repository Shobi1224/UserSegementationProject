package com.usersegmentation.service;

import com.usersegmentation.model.UserProfile;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Captor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("UserProfileService Unit Tests")
class UserProfileServiceTest {

    @Mock
    private KafkaTemplate<String, UserProfile> userProfileKafkaTemplate;

    @InjectMocks
    private UserProfileService userProfileService;

    @Captor
    private ArgumentCaptor<UserProfile> profileCaptor;

    private static final String USER_PROFILE_TOPIC = "user-profiles";

    @BeforeEach
    void setUp() {
        ReflectionTestUtils.setField(userProfileService, "userProfileTopic", USER_PROFILE_TOPIC);
    }

    @Test
    @DisplayName("Should initialize 10 user profiles on application ready")
    void shouldInitialize10UserProfilesOnApplicationReady() {
        // When
        userProfileService.initializeUserProfiles();

        // Then
        verify(userProfileKafkaTemplate, times(10)).send(eq(USER_PROFILE_TOPIC), any(String.class), any(UserProfile.class));
    }

    @Test
    @DisplayName("Should create user profiles with correct user IDs")
    void shouldCreateUserProfilesWithCorrectUserIds() {
        // Given
        ArgumentCaptor<String> keyCaptor = ArgumentCaptor.forClass(String.class);
        
        // When
        userProfileService.initializeUserProfiles();

        // Then
        verify(userProfileKafkaTemplate, times(10)).send(eq(USER_PROFILE_TOPIC), keyCaptor.capture(), any(UserProfile.class));
        
        List<String> capturedKeys = keyCaptor.getAllValues();
        
        // Verify user IDs are in correct format (user_001 through user_010)
        assertThat(capturedKeys).hasSize(10);
        assertThat(capturedKeys).allMatch(key -> key.matches("user_\\d{3}"));
    }

    @Test
    @DisplayName("Should create user profiles with valid age range")
    void shouldCreateUserProfilesWithValidAgeRange() {
        // When
        userProfileService.initializeUserProfiles();

        // Then
        verify(userProfileKafkaTemplate, times(10)).send(eq(USER_PROFILE_TOPIC), any(String.class), profileCaptor.capture());
        
        List<UserProfile> profiles = profileCaptor.getAllValues();
        
        profiles.forEach(profile -> {
            assertThat(profile.getAge()).isBetween(25, 55);
        });
    }

    @Test
    @DisplayName("Should create user profiles with valid gender")
    void shouldCreateUserProfilesWithValidGender() {
        // When
        userProfileService.initializeUserProfiles();

        // Then
        verify(userProfileKafkaTemplate, times(10)).send(eq(USER_PROFILE_TOPIC), any(String.class), profileCaptor.capture());
        
        List<UserProfile> profiles = profileCaptor.getAllValues();
        
        profiles.forEach(profile -> {
            assertThat(profile.getGender()).isIn("M", "F");
        });
    }

    @Test
    @DisplayName("Should create user profiles with valid city")
    void shouldCreateUserProfilesWithValidCity() {
        // When
        userProfileService.initializeUserProfiles();

        // Then
        verify(userProfileKafkaTemplate, times(10)).send(eq(USER_PROFILE_TOPIC), any(String.class), profileCaptor.capture());
        
        List<UserProfile> profiles = profileCaptor.getAllValues();
        
        profiles.forEach(profile -> {
            assertThat(profile.getCity()).isIn("New York", "Los Angeles", "Chicago", "Houston", "Phoenix");
        });
    }

    @Test
    @DisplayName("Should create user profiles with valid income band")
    void shouldCreateUserProfilesWithValidIncomeBand() {
        // When
        userProfileService.initializeUserProfiles();

        // Then
        verify(userProfileKafkaTemplate, times(10)).send(eq(USER_PROFILE_TOPIC), any(String.class), profileCaptor.capture());
        
        List<UserProfile> profiles = profileCaptor.getAllValues();
        
        profiles.forEach(profile -> {
            assertThat(profile.getIncomeBand()).isIn("Low", "Medium", "High");
        });
    }

    @Test
    @DisplayName("Should set updatedAt timestamp for all profiles")
    void shouldSetUpdatedAtTimestampForAllProfiles() {
        // When
        userProfileService.initializeUserProfiles();

        // Then
        verify(userProfileKafkaTemplate, times(10)).send(eq(USER_PROFILE_TOPIC), any(String.class), profileCaptor.capture());
        
        List<UserProfile> profiles = profileCaptor.getAllValues();
        
        profiles.forEach(profile -> {
            assertThat(profile.getUpdatedAt()).isNotNull();
        });
    }

    @Test
    @DisplayName("Should use correct topic for user profiles")
    void shouldUseCorrectTopicForUserProfiles() {
        // When
        userProfileService.initializeUserProfiles();

        // Then
        verify(userProfileKafkaTemplate, times(10)).send(eq(USER_PROFILE_TOPIC), any(String.class), any(UserProfile.class));
    }

    @Test
    @DisplayName("Should use user ID as Kafka message key")
    void shouldUseUserIdAsKafkaMessageKey() {
        // Given
        ArgumentCaptor<String> keyCaptor = ArgumentCaptor.forClass(String.class);

        // When
        userProfileService.initializeUserProfiles();

        // Then
        verify(userProfileKafkaTemplate, times(10)).send(eq(USER_PROFILE_TOPIC), keyCaptor.capture(), profileCaptor.capture());
        
        List<String> keys = keyCaptor.getAllValues();
        List<UserProfile> profiles = profileCaptor.getAllValues();
        
        for (int i = 0; i < keys.size(); i++) {
            assertThat(keys.get(i)).isEqualTo(profiles.get(i).getUserId());
        }
    }
}
