package com.example.listviewapp.controller;

import com.example.listviewapp.batch.BatchJobService;
import org.springframework.batch.core.JobExecution;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/batch")
@CrossOrigin(origins = "*", maxAge = 3600)
public class BatchController {
    
    @Autowired
    private BatchJobService batchJobService;
    
    @PostMapping("/jobs/start")
    public ResponseEntity<Map<String, Object>> startBatchJob() {
        try {
            JobExecution jobExecution = batchJobService.startJob();
            Map<String, Object> response = batchJobService.getJobStatus(jobExecution);
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            return ResponseEntity.badRequest()
                    .body(Map.of("error", "Failed to start batch job: " + e.getMessage()));
        }
    }
    
    @GetMapping("/jobs/{jobId}/status")
    public ResponseEntity<Map<String, Object>> getJobStatus(@PathVariable Long jobId) {
        // Note: In a real application, you would fetch JobExecution by ID from JobRepository
        // This is a simplified version for demonstration
        return ResponseEntity.ok(Map.of(
                "jobId", jobId,
                "message", "Job status endpoint - integrate with JobExplorer for full implementation"
        ));
    }
}