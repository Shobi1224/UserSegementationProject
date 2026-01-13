package com.usersegmentation.controller;

import com.usersegmentation.service.SegmentationService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.Map;

@RestController
@RequestMapping("/api/segments")
@RequiredArgsConstructor
@Slf4j
public class SegmentationController {

    private final SegmentationService segmentationService;

    @PostMapping("/trigger")
    public ResponseEntity<Map<String, String>> triggerSegmentation() {
        log.info("Manual segmentation trigger requested");
        
        segmentationService.triggerSegmentation();
        
        Map<String, String> response = new HashMap<>();
        response.put("status", "success");
        response.put("message", "Segmentation process triggered");
        
        return ResponseEntity.ok(response);
    }

}
