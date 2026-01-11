package com.usersegmentation.controller;

import com.usersegmentation.dto.UserSegmentResponse;
import com.usersegmentation.model.UserSegment;
import com.usersegmentation.service.SegmentationService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/segments")
@RequiredArgsConstructor
@Slf4j
public class SegmentationController {

    private final SegmentationService segmentationService;

    @GetMapping("/{userId}")
    public ResponseEntity<UserSegmentResponse> getUserSegment(@PathVariable String userId) {
        log.info("Fetching segment for user: {}", userId);
        
        UserSegment segment = segmentationService.getUserSegment(userId);
        return ResponseEntity.ok(UserSegmentResponse.from(segment));
    }

    @GetMapping
    public ResponseEntity<List<UserSegmentResponse>> getAllSegments() {
        log.info("Fetching all user segments");
        
        List<UserSegmentResponse> segments = segmentationService.getAllSegments()
                .stream()
                .map(UserSegmentResponse::from)
                .collect(Collectors.toList());
        
        return ResponseEntity.ok(segments);
    }

    @GetMapping("/type/{segmentType}")
    public ResponseEntity<List<UserSegmentResponse>> getSegmentsByType(
            @PathVariable String segmentType) {
        
        log.info("Fetching segments of type: {}", segmentType);
        
        UserSegment.SegmentType type = UserSegment.SegmentType.valueOf(segmentType.toUpperCase());
        
        List<UserSegmentResponse> segments = segmentationService.getSegmentsByType(type)
                .stream()
                .map(UserSegmentResponse::from)
                .collect(Collectors.toList());
        
        return ResponseEntity.ok(segments);
    }

    @PostMapping("/trigger")
    public ResponseEntity<Map<String, String>> triggerSegmentation() {
        log.info("Manual segmentation trigger requested");
        
        segmentationService.triggerSegmentation();
        
        Map<String, String> response = new HashMap<>();
        response.put("status", "success");
        response.put("message", "Segmentation process triggered");
        
        return ResponseEntity.ok(response);
    }

    @GetMapping("/health")
    public ResponseEntity<Map<String, String>> health() {
        Map<String, String> response = new HashMap<>();
        response.put("status", "UP");
        response.put("service", "Segmentation API");
        return ResponseEntity.ok(response);
    }
}
