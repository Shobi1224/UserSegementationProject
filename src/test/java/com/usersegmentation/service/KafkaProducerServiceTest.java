package com.usersegmentation.service;

import com.usersegmentation.model.InteractionEvent;
import com.usersegmentation.model.PurchaseEvent;
import com.usersegmentation.model.UserProfile;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.support.SendResult;
import org.springframework.test.util.ReflectionTestUtils;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.concurrent.CompletableFuture;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("KafkaProducerService Unit Tests")
class KafkaProducerServiceTest {

    @Mock
    private KafkaTemplate<String, PurchaseEvent> purchaseKafkaTemplate;

    @Mock
    private KafkaTemplate<String, InteractionEvent> interactionKafkaTemplate;

    @Mock
    private KafkaTemplate<String, UserProfile> userProfileKafkaTemplate;

    private KafkaProducerService kafkaProducerService;

    private static final String PURCHASE_TOPIC = "purchase-events";
    private static final String INTERACTION_TOPIC = "interaction-events";
    private static final String USER_PROFILE_TOPIC = "user-profiles";

    @BeforeEach
    void setUp() {
       
        io.micrometer.core.instrument.simple.SimpleMeterRegistry meterRegistry = 
                new io.micrometer.core.instrument.simple.SimpleMeterRegistry();
        
 
        kafkaProducerService = new KafkaProducerService(
                purchaseKafkaTemplate, 
                interactionKafkaTemplate, 
                userProfileKafkaTemplate, 
                meterRegistry);
        
        ReflectionTestUtils.setField(kafkaProducerService, "purchaseEventsTopic", PURCHASE_TOPIC);
        ReflectionTestUtils.setField(kafkaProducerService, "interactionEventsTopic", INTERACTION_TOPIC);
        ReflectionTestUtils.setField(kafkaProducerService, "userProfilesTopic", USER_PROFILE_TOPIC);
    }

    @Test
    @DisplayName("Should send purchase event successfully")
    void shouldSendPurchaseEventSuccessfully() {
        // Given
        PurchaseEvent event = PurchaseEvent.builder()
                .eventId("evt-123")
                .userId("user-001")
                .productId("purch-123")
                .amount(BigDecimal.valueOf(299.99))
                .category("Electronics")
                .timestamp(LocalDateTime.now())
                .build();

        CompletableFuture<SendResult<String, PurchaseEvent>> future = CompletableFuture.completedFuture(null);
        when(purchaseKafkaTemplate.send(eq(PURCHASE_TOPIC), eq(event.getUserId()), eq(event)))
                .thenReturn(future);

        // When
        kafkaProducerService.sendPurchaseEvent(event);

        // Then
        verify(purchaseKafkaTemplate, times(1)).send(PURCHASE_TOPIC, event.getUserId(), event);
    }

    @Test
    @DisplayName("Should use correct topic and key for purchase events")
    void shouldUseCorrectTopicAndKeyForPurchaseEvents() {
        // Given
        PurchaseEvent event = PurchaseEvent.builder()
                .eventId("evt-456")
                .userId("user-002")
                .productId("purch-456")
                .amount(BigDecimal.valueOf(499.99))
                .category("Clothing")
                .timestamp(LocalDateTime.now())
                .build();

        ArgumentCaptor<String> topicCaptor = ArgumentCaptor.forClass(String.class);
        ArgumentCaptor<String> keyCaptor = ArgumentCaptor.forClass(String.class);
        ArgumentCaptor<PurchaseEvent> eventCaptor = ArgumentCaptor.forClass(PurchaseEvent.class);

        CompletableFuture<SendResult<String, PurchaseEvent>> future = CompletableFuture.completedFuture(null);
        when(purchaseKafkaTemplate.send(any(), any(), any(PurchaseEvent.class)))
                .thenReturn(future);

        // When
        kafkaProducerService.sendPurchaseEvent(event);

        // Then
        verify(purchaseKafkaTemplate).send(topicCaptor.capture(), keyCaptor.capture(), eventCaptor.capture());
        assertThat(topicCaptor.getValue()).isEqualTo(PURCHASE_TOPIC);
        assertThat(keyCaptor.getValue()).isEqualTo("user-002");
        assertThat(eventCaptor.getValue()).isEqualTo(event);
    }

    @Test
    @DisplayName("Should send interaction event successfully")
    void shouldSendInteractionEventSuccessfully() {
        // Given
        InteractionEvent event = InteractionEvent.builder()
                .eventId("int-123")
                .userId("user-003")
                .eventType(InteractionEvent.EventType.VIEW)
                .category("Books")
                .eventTime(LocalDateTime.now())
                .build();

        CompletableFuture<SendResult<String, InteractionEvent>> future = CompletableFuture.completedFuture(null);
        when(interactionKafkaTemplate.send(eq(INTERACTION_TOPIC), eq(event.getUserId()), eq(event)))
                .thenReturn(future);

        // When
        kafkaProducerService.sendInteractionEvent(event);

        // Then
        verify(interactionKafkaTemplate, times(1)).send(INTERACTION_TOPIC, event.getUserId(), event);
    }

    @Test
    @DisplayName("Should send user profile successfully")
    void shouldSendUserProfileSuccessfully() {
        // Given
        UserProfile profile = UserProfile.builder()
                .userId("user-004")
                .age(35)
                .gender("M")
                .city("New York")
                .incomeBand("High")
                .updatedAt(LocalDateTime.now())
                .build();

        CompletableFuture<SendResult<String, UserProfile>> future = CompletableFuture.completedFuture(null);
        when(userProfileKafkaTemplate.send(eq(USER_PROFILE_TOPIC), eq(profile.getUserId()), eq(profile)))
                .thenReturn(future);

        // When
        kafkaProducerService.sendUserProfile(profile);

        // Then
        verify(userProfileKafkaTemplate, times(1)).send(USER_PROFILE_TOPIC, profile.getUserId(), profile);
    }

    @Test
    @DisplayName("Should handle failed purchase event sending")
    void shouldHandleFailedPurchaseEventSending() {
        // Given
        PurchaseEvent event = PurchaseEvent.builder()
                .eventId("evt-789")
                .userId("user-005")
                .productId("purch-789")
                .amount(BigDecimal.valueOf(199.99))
                .category("Sports")
                .timestamp(LocalDateTime.now())
                .build();

        CompletableFuture<SendResult<String, PurchaseEvent>> future = new CompletableFuture<>();
        future.completeExceptionally(new RuntimeException("Kafka connection failed"));
        
        when(purchaseKafkaTemplate.send(any(), any(), any(PurchaseEvent.class)))
                .thenReturn(future);

        // When
        kafkaProducerService.sendPurchaseEvent(event);

        // Then 
        verify(purchaseKafkaTemplate, times(1)).send(PURCHASE_TOPIC, event.getUserId(), event);
    }

    @Test
    @DisplayName("Should send multiple events of different types")
    void shouldSendMultipleEventsOfDifferentTypes() {
        // Given
        PurchaseEvent purchaseEvent = PurchaseEvent.builder()
                .eventId("evt-111")
                .userId("user-006")
                .productId("purch-111")
                .amount(BigDecimal.valueOf(99.99))
                .category("Food")
                .timestamp(LocalDateTime.now())
                .build();

        InteractionEvent interactionEvent = InteractionEvent.builder()
                .eventId("int-222")
                .userId("user-006")
                .eventType(InteractionEvent.EventType.ADD_TO_CART)
                .category("Food")
                .eventTime(LocalDateTime.now())
                .build();

        when(purchaseKafkaTemplate.send(any(), any(), any(PurchaseEvent.class)))
                .thenReturn(CompletableFuture.completedFuture(null));
        when(interactionKafkaTemplate.send(any(), any(), any(InteractionEvent.class)))
                .thenReturn(CompletableFuture.completedFuture(null));

        // When
        kafkaProducerService.sendPurchaseEvent(purchaseEvent);
        kafkaProducerService.sendInteractionEvent(interactionEvent);

        // Then
        verify(purchaseKafkaTemplate, times(1)).send(PURCHASE_TOPIC, "user-006", purchaseEvent);
        verify(interactionKafkaTemplate, times(1)).send(INTERACTION_TOPIC, "user-006", interactionEvent);
    }
}
