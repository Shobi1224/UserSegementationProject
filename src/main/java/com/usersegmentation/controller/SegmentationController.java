package com.usersegmentation.controller;

import com.usersegmentation.dto.UserSegmentResponse;
import com.usersegmentation.model.UserSegment;
import com.usersegmentation.repository.StarRocksRepository;
import com.usersegmentation.service.SegmentationService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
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
@Tag(name = "Segmentation", description = "APIs for querying and managing user segmentation")
public class SegmentationController {

    private final SegmentationService segmentationService;
    private final StarRocksRepository starRocksRepository;

    @PostMapping("/trigger")
    @Operation(summary = "Trigger manual segmentation",
            description = "Manually triggers the comprehensive user segmentation process. This is an asynchronous operation.",
            responses = {
                    @ApiResponse(responseCode = "200", description = "Segmentation process triggered successfully")
            })
    public ResponseEntity<Map<String, String>> triggerSegmentation() {
        log.info("Manual segmentation trigger requested");
        
        segmentationService.triggerSegmentation();
        
        Map<String, String> response = new HashMap<>();
        response.put("status", "success");
        response.put("message", "Segmentation process triggered");
        
        return ResponseEntity.ok(response);
    }

    @GetMapping("/user/{userId}")
    @Operation(summary = "Get user segment by ID",
            description = "Retrieves segmentation data for a specific user. Uses StarRocks UNIQUE KEY table for fast point queries.",
            responses = {
                    @ApiResponse(responseCode = "200", description = "User segment retrieved successfully"),
                    @ApiResponse(responseCode = "404", description = "User segment not found")
            })
    public ResponseEntity<UserSegmentResponse> getUserSegment(
            @Parameter(description = "User ID", example = "user_001")
            @PathVariable String userId) {
        
        log.info("Fetching segment for user: {}", userId);
        
        UserSegment segment = starRocksRepository.getUserSegment(userId);
        
        if (segment == null) {
            return ResponseEntity.notFound().build();
        }
        
        return ResponseEntity.ok(UserSegmentResponse.from(segment));
    }

    @GetMapping
    @Operation(summary = "Get all user segments with filtering",
            description = "Retrieves all user segments with optional filters. Leverages StarRocks UNIQUE KEY table for efficient queries.",
            responses = {
                    @ApiResponse(responseCode = "200", description = "Segments retrieved successfully")
            })
    public ResponseEntity<List<UserSegmentResponse>> getAllSegments(
            @Parameter(description = "Filter by activity segment", example = "HIGHLY_ACTIVE")
            @RequestParam(required = false) String activitySegment,
            
            @Parameter(description = "Filter by RFM segment (partial match)", example = "R_High")
            @RequestParam(required = false) String rfmSegment,
            
            @Parameter(description = "Minimum number of purchases", example = "5")
            @RequestParam(required = false) Integer minPurchases,
            
            @Parameter(description = "Maximum number of results to return", example = "100")
            @RequestParam(required = false, defaultValue = "100") Integer limit) {
        
        log.info("Fetching segments with filters - activity: {}, rfm: {}, minPurchases: {}, limit: {}", 
                activitySegment, rfmSegment, minPurchases, limit);
        
        List<UserSegment> segments = starRocksRepository.getAllUserSegments(
                activitySegment, rfmSegment, minPurchases, limit);
        
        List<UserSegmentResponse> response = segments.stream()
                .map(UserSegmentResponse::from)
                .collect(Collectors.toList());
        
        return ResponseEntity.ok(response);
    }

    @GetMapping("/top-spenders")
    @Operation(summary = "Get top users by spending",
            description = "Retrieves top users ranked by total spending. Uses StarRocks aggregate table for fast analytical queries.",
            responses = {
                    @ApiResponse(responseCode = "200", description = "Top spenders retrieved successfully")
            })
    public ResponseEntity<List<UserSegmentResponse>> getTopSpenders(
            @Parameter(description = "Number of top spenders to return", example = "10")
            @RequestParam(defaultValue = "10") int limit) {
        
        log.info("Fetching top {} spenders", limit);
        
        List<UserSegment> segments = starRocksRepository.getTopUsersBySpending(limit);
        
        List<UserSegmentResponse> response = segments.stream()
                .map(UserSegmentResponse::from)
                .collect(Collectors.toList());
        
        return ResponseEntity.ok(response);
    }

    @GetMapping("/stats")
    @Operation(summary = "Get segment distribution statistics",
            description = "Returns aggregated statistics for each segment. Demonstrates StarRocks' fast aggregation capabilities.",
            responses = {
                    @ApiResponse(responseCode = "200", description = "Statistics retrieved successfully")
            })
    public ResponseEntity<List<StarRocksRepository.SegmentStats>> getSegmentStats() {
        log.info("Fetching segment distribution statistics");
        
        List<StarRocksRepository.SegmentStats> stats = starRocksRepository.getSegmentDistribution();
        
        return ResponseEntity.ok(stats);
    }

}
