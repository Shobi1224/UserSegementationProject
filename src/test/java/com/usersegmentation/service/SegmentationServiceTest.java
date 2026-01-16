package com.usersegmentation.service;

import com.usersegmentation.repository.StarRocksRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("SegmentationService Unit Tests")
class SegmentationServiceTest {

    @Mock
    private StarRocksRepository repository;

    private SegmentationService segmentationService;

    @BeforeEach
    void setUp() {
      
        io.micrometer.core.instrument.simple.SimpleMeterRegistry meterRegistry = 
                new io.micrometer.core.instrument.simple.SimpleMeterRegistry();
        
     
        segmentationService = new SegmentationService(repository, meterRegistry);
        
        ReflectionTestUtils.setField(segmentationService, "lookbackDays", 30);
        ReflectionTestUtils.setField(segmentationService, "highlyActiveMinPurchases", 10);
        ReflectionTestUtils.setField(segmentationService, "activeMinPurchases", 3);
    }

    @Test
    @DisplayName("Should perform comprehensive segmentation successfully")
    void shouldPerformComprehensiveSegmentationSuccessfully() {
        // Given
        doNothing().when(repository).performActivitySegmentation(anyInt(), anyInt());
        doNothing().when(repository).performRFMSegmentation();
        doNothing().when(repository).performDemographicSegmentation();

        // When
        segmentationService.performSegmentation();

        // Then
        verify(repository, times(1)).performActivitySegmentation(10, 3);
        verify(repository, times(1)).performRFMSegmentation();
        verify(repository, times(1)).performDemographicSegmentation();
    }

    @Test
    @DisplayName("Should handle errors during activity segmentation")
    void shouldHandleErrorsDuringActivitySegmentation() {
        // Given
        doThrow(new RuntimeException("Database connection failed"))
                .when(repository).performActivitySegmentation(anyInt(), anyInt());

        // When
        segmentationService.performSegmentation();

        // Then - should not throw exception, error is logged
        verify(repository, times(1)).performActivitySegmentation(10, 3);
        verify(repository, never()).performRFMSegmentation();
        verify(repository, never()).performDemographicSegmentation();
    }

    @Test
    @DisplayName("Should handle errors during RFM segmentation")
    void shouldHandleErrorsDuringRFMSegmentation() {
        // Given
        doNothing().when(repository).performActivitySegmentation(anyInt(), anyInt());
        doThrow(new RuntimeException("RFM calculation failed"))
                .when(repository).performRFMSegmentation();

        // When
        segmentationService.performSegmentation();

        // Then - should not throw exception, error is logged
        verify(repository, times(1)).performActivitySegmentation(10, 3);
        verify(repository, times(1)).performRFMSegmentation();
        verify(repository, never()).performDemographicSegmentation();
    }

    @Test
    @DisplayName("Should handle errors during demographic segmentation")
    void shouldHandleErrorsDuringDemographicSegmentation() {
        // Given
        doNothing().when(repository).performActivitySegmentation(anyInt(), anyInt());
        doNothing().when(repository).performRFMSegmentation();
        doThrow(new RuntimeException("Demographic query failed"))
                .when(repository).performDemographicSegmentation();

        // When
        segmentationService.performSegmentation();

        // Then - should not throw exception, error is logged
        verify(repository, times(1)).performActivitySegmentation(10, 3);
        verify(repository, times(1)).performRFMSegmentation();
        verify(repository, times(1)).performDemographicSegmentation();
    }

    @Test
    @DisplayName("Should trigger manual segmentation")
    void shouldTriggerManualSegmentation() {
        // Given
        doNothing().when(repository).performActivitySegmentation(anyInt(), anyInt());
        doNothing().when(repository).performRFMSegmentation();
        doNothing().when(repository).performDemographicSegmentation();

        // When
        segmentationService.triggerSegmentation();

        // Then
        verify(repository, times(1)).performActivitySegmentation(10, 3);
        verify(repository, times(1)).performRFMSegmentation();
        verify(repository, times(1)).performDemographicSegmentation();
    }

    @Test
    @DisplayName("Should use correct configuration values for segmentation")
    void shouldUseCorrectConfigurationValuesForSegmentation() {
        // Given
        ReflectionTestUtils.setField(segmentationService, "highlyActiveMinPurchases", 15);
        ReflectionTestUtils.setField(segmentationService, "activeMinPurchases", 5);
        
        doNothing().when(repository).performActivitySegmentation(anyInt(), anyInt());
        doNothing().when(repository).performRFMSegmentation();
        doNothing().when(repository).performDemographicSegmentation();

        // When
        segmentationService.performSegmentation();

        // Then
        verify(repository, times(1)).performActivitySegmentation(15, 5);
    }

    @Test
    @DisplayName("Should complete all segmentation steps in sequence")
    void shouldCompleteAllSegmentationStepsInSequence() {
        // Given
        doNothing().when(repository).performActivitySegmentation(anyInt(), anyInt());
        doNothing().when(repository).performRFMSegmentation();
        doNothing().when(repository).performDemographicSegmentation();

        // When
        segmentationService.performSegmentation();

        // Then - verify order of execution
        var inOrder = inOrder(repository);
        inOrder.verify(repository).performActivitySegmentation(10, 3);
        inOrder.verify(repository).performRFMSegmentation();
        inOrder.verify(repository).performDemographicSegmentation();
    }
}
