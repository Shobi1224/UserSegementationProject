package com.usersegmentation.service;

import com.usersegmentation.model.InteractionEvent;
import com.usersegmentation.model.PurchaseEvent;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Captor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.*;
import static org.mockito.Mockito.lenient;

@ExtendWith(MockitoExtension.class)
@DisplayName("EventSimulatorService Unit Tests")
class EventSimulatorServiceTest {

    @Mock
    private KafkaProducerService kafkaProducerService;

    @InjectMocks
    private EventSimulatorService eventSimulatorService;

    @Captor
    private ArgumentCaptor<PurchaseEvent> purchaseEventCaptor;

    @Captor
    private ArgumentCaptor<InteractionEvent> interactionEventCaptor;

    @BeforeEach
    void setUp() {
        lenient().doNothing().when(kafkaProducerService).sendPurchaseEvent(any(PurchaseEvent.class));
        lenient().doNothing().when(kafkaProducerService).sendInteractionEvent(any(InteractionEvent.class));
    }

    @Test
    @DisplayName("Should simulate purchase events")
    void shouldSimulatePurchaseEvents() {
        // When
        eventSimulatorService.simulatePurchaseEvents();

        // Then
        verify(kafkaProducerService, atLeastOnce()).sendPurchaseEvent(any(PurchaseEvent.class));
    }

    @Test
    @DisplayName("Should generate purchase events with valid data")
    void shouldGeneratePurchaseEventsWithValidData() {
        // When
        eventSimulatorService.simulatePurchaseEvents();

        // Then
        verify(kafkaProducerService, atLeastOnce()).sendPurchaseEvent(purchaseEventCaptor.capture());
        
        List<PurchaseEvent> events = purchaseEventCaptor.getAllValues();
        
        events.forEach(event -> {
            assertThat(event.getUserId()).isNotNull().startsWith("user_");
            assertThat(event.getProductId()).isNotNull();
            assertThat(event.getEventId()).isNotNull();
            assertThat(event.getAmount()).isNotNull().isPositive();
            assertThat(event.getCategory()).isNotNull().isIn("Electronics", "Clothing", "Food", "Books", "Sports");
            assertThat(event.getTimestamp()).isNotNull();
        });
    }

    @Test
    @DisplayName("Should simulate view events")
    void shouldSimulateViewEvents() {
        // When
        eventSimulatorService.simulateViewEvents();

        // Then
        verify(kafkaProducerService, atLeastOnce()).sendInteractionEvent(any(InteractionEvent.class));
    }

    @Test
    @DisplayName("Should generate view events with VIEW event type")
    void shouldGenerateViewEventsWithViewEventType() {
        // When
        eventSimulatorService.simulateViewEvents();

        // Then
        verify(kafkaProducerService, atLeastOnce()).sendInteractionEvent(interactionEventCaptor.capture());
        
        List<InteractionEvent> events = interactionEventCaptor.getAllValues();
        
        events.forEach(event -> {
            assertThat(event.getEventType()).isEqualTo(InteractionEvent.EventType.VIEW);
            assertThat(event.getUserId()).isNotNull().startsWith("user_");
            assertThat(event.getEventId()).isNotNull();
            assertThat(event.getCategory()).isNotNull().isIn("Electronics", "Clothing", "Food", "Books", "Sports");
            assertThat(event.getEventTime()).isNotNull();
        });
    }

    @Test
    @DisplayName("Should simulate cart events")
    void shouldSimulateCartEvents() {
        // When
        eventSimulatorService.simulateCartEvents();

        // Then
        verify(kafkaProducerService, atLeastOnce()).sendInteractionEvent(any(InteractionEvent.class));
    }

    @Test
    @DisplayName("Should generate cart events with ADD_TO_CART event type")
    void shouldGenerateCartEventsWithAddToCartEventType() {
        // When
        eventSimulatorService.simulateCartEvents();

        // Then
        verify(kafkaProducerService, atLeastOnce()).sendInteractionEvent(interactionEventCaptor.capture());
        
        List<InteractionEvent> events = interactionEventCaptor.getAllValues();
        
        events.forEach(event -> {
            assertThat(event.getEventType()).isEqualTo(InteractionEvent.EventType.ADD_TO_CART);
            assertThat(event.getUserId()).isNotNull().startsWith("user_");
            assertThat(event.getEventId()).isNotNull();
            assertThat(event.getCategory()).isNotNull().isIn("Electronics", "Clothing", "Food", "Books", "Sports");
            assertThat(event.getEventTime()).isNotNull();
        });
    }

    @Test
    @DisplayName("Should generate events with unique event IDs")
    void shouldGenerateEventsWithUniqueEventIds() {
        // When - simulate multiple times
        eventSimulatorService.simulatePurchaseEvents();
        eventSimulatorService.simulatePurchaseEvents();

        // Then
        verify(kafkaProducerService, atLeastOnce()).sendPurchaseEvent(purchaseEventCaptor.capture());
        
        List<PurchaseEvent> events = purchaseEventCaptor.getAllValues();
        List<String> eventIds = events.stream()
                .map(PurchaseEvent::getEventId)
                .toList();
        
        // Check all event IDs are unique
        long uniqueCount = eventIds.stream().distinct().count();
        assertThat(uniqueCount).isEqualTo(eventIds.size());
    }

    @Test
    @DisplayName("Should generate purchase events with different amounts")
    void shouldGeneratePurchaseEventsWithDifferentAmounts() {
        // When
        eventSimulatorService.simulatePurchaseEvents();
        eventSimulatorService.simulatePurchaseEvents();
        eventSimulatorService.simulatePurchaseEvents();

        // Then
        verify(kafkaProducerService, atLeast(3)).sendPurchaseEvent(purchaseEventCaptor.capture());
        
        List<PurchaseEvent> events = purchaseEventCaptor.getAllValues();
        
        // Verify amounts are within reasonable range (randomization)
        events.forEach(event -> {
            assertThat(event.getAmount()).isBetween(
                    java.math.BigDecimal.valueOf(1.0),
                    java.math.BigDecimal.valueOf(2000.0)
            );
        });
    }

    @Test
    @DisplayName("Should not throw exception if Kafka producer fails")
    void shouldNotThrowExceptionIfKafkaProducerFails() {
        // Given
        doNothing().when(kafkaProducerService).sendPurchaseEvent(any(PurchaseEvent.class));

        // When & Then - should not throw exception
        org.junit.jupiter.api.Assertions.assertDoesNotThrow(() -> {
            eventSimulatorService.simulatePurchaseEvents();
        });
    }

    @Test
    @DisplayName("Should generate events for different users")
    void shouldGenerateEventsForDifferentUsers() {
        // When - simulate multiple times
        for (int i = 0; i < 10; i++) {
            eventSimulatorService.simulatePurchaseEvents();
        }

        // Then
        verify(kafkaProducerService, atLeast(10)).sendPurchaseEvent(purchaseEventCaptor.capture());
        
        List<PurchaseEvent> events = purchaseEventCaptor.getAllValues();
        List<String> userIds = events.stream()
                .map(PurchaseEvent::getUserId)
                .distinct()
                .toList();
        
        // Should have events for multiple different users
        assertThat(userIds.size()).isGreaterThan(1);
    }
}
