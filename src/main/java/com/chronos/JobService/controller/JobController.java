package com.chronos.JobService.controller;

import com.chronos.JobService.dto.ApiResponse;
import com.chronos.JobService.dto.CreateJobRequest;
import com.chronos.JobService.dto.UpdateJobRequest;
import com.chronos.JobService.entity.Job;
import com.chronos.JobService.entity.Status;
import com.chronos.JobService.service.JobService;
import com.chronos.JobService.util.SecurityUtil;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

@RestController
@RequestMapping("/api/jobs")
@CrossOrigin(origins = "*", maxAge = 3600)
public class JobController {

    private static final Logger log = LoggerFactory.getLogger(JobController.class);

    @Autowired
    private JobService jobService;

    @Autowired
    private SecurityUtil securityUtil;

    /**
     * Create a new job
     * POST /api/v1/jobs
     * User info is fetched from Spring Security context
     */
    @PostMapping
    public ResponseEntity<?> createJob(@RequestBody CreateJobRequest request) {
        try {
            // Get current user from security context
            Long userId = securityUtil.getCurrentUserId();
            String userEmail = securityUtil.getCurrentUserEmail();

            if (userId == null || userEmail == null) {
                log.warn("Unauthorized access attempt: Missing user information in security context");
                return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                        .body(new ApiResponse("error", "Unauthorized: User information not found in security context"));
            }

            log.info("Creating new job for user: {} with email: {}", userId, userEmail);

            // Create job entity
            Job job = new Job();
            job.setJobType(request.getJobType());
            job.setPayload(request.getPayload());
            job.setCronExpression(request.getCronExpression());
            job.setNextExecutionTime(request.getNextExecutionTime());
            job.setStatus(request.getStatus() != null ? request.getStatus() : Status.SCHEDULED);
            job.setRetryInterval(request.getRetryInterval());
            job.setMaxRetries(request.getMaxRetries());

            // Create/retrieve user and set job
            Job savedJob = jobService.createJob(job, userId, userEmail);

            log.info("Job created successfully with ID: {} by user: {}", savedJob.getId(), userId);
            return ResponseEntity.status(HttpStatus.CREATED)
                    .body(new ApiResponse("success", "Job created successfully", savedJob));
        } catch (Exception e) {
            log.error("Error creating job: {}", e.getMessage(), e);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(new ApiResponse("error", "Failed to create job: " + e.getMessage()));
        }
    }

    /**
     * Get a job by ID
     * GET /api/v1/jobs/{jobId}
     * Only the job owner can retrieve their job
     */
    @GetMapping("/{jobId}")
    public ResponseEntity<?> getJobById(@PathVariable Long jobId) {
        try {
            Long userId = securityUtil.getCurrentUserId();
            if (userId == null) {
                return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                        .body(new ApiResponse("error", "Unauthorized: User information not found"));
            }

            log.info("Fetching job with ID: {} for user: {}", jobId, userId);

            Optional<Job> job = jobService.getJobById(jobId);

            if (job.isEmpty()) {
                return ResponseEntity.status(HttpStatus.NOT_FOUND)
                        .body(new ApiResponse("error", "Job not found with ID: " + jobId));
            }

            // Check if user owns this job
            if (!securityUtil.isResourceOwner(job.get().getCreatedBy().getUserId())) {
                log.warn("Unauthorized access attempt: User {} tried to access job {} owned by user {}",
                        userId, jobId, job.get().getCreatedBy().getUserId());
                return ResponseEntity.status(HttpStatus.FORBIDDEN)
                        .body(new ApiResponse("error", "Forbidden: You do not have permission to access this job"));
            }

            return ResponseEntity.ok(new ApiResponse("success", "Job retrieved successfully", job.get()));
        } catch (Exception e) {
            log.error("Error fetching job: {}", e.getMessage(), e);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(new ApiResponse("error", "Failed to fetch job: " + e.getMessage()));
        }
    }

    /**
     * Get all jobs created by the current user
     * GET /api/v1/jobs
     */
    @GetMapping
    public ResponseEntity<?> getMyJobs() {
        try {
            Long userId = securityUtil.getCurrentUserId();
            if (userId == null) {
                return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                        .body(new ApiResponse("error", "Unauthorized: User information not found"));
            }

            log.info("Fetching all jobs for user: {}", userId);

            List<Job> jobs = jobService.getJobsByUserId(userId);

            return ResponseEntity.ok(new ApiResponse("success", "Jobs retrieved successfully", jobs));
        } catch (Exception e) {
            log.error("Error fetching jobs: {}", e.getMessage(), e);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(new ApiResponse("error", "Failed to fetch jobs: " + e.getMessage()));
        }
    }

    /**
     * Get all jobs created by a specific user (Admin endpoint)
     * GET /api/v1/jobs/user/{userId}
     */
    @GetMapping("/user/{userId}")
    public ResponseEntity<?> getJobsByUserId(@PathVariable Long userId) {
        try {
            Long currentUserId = securityUtil.getCurrentUserId();
            if (currentUserId == null) {
                return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                        .body(new ApiResponse("error", "Unauthorized: User information not found"));
            }

            // Only users can access their own jobs, or admins can access any user's jobs
            if (!currentUserId.equals(userId)) {
                String userRole = securityUtil.getCurrentUserRole();
                if (!"ADMIN".equals(userRole)) {
                    log.warn("Unauthorized access attempt: User {} tried to access jobs of user {}", currentUserId, userId);
                    return ResponseEntity.status(HttpStatus.FORBIDDEN)
                            .body(new ApiResponse("error", "Forbidden: You do not have permission to access other users' jobs"));
                }
            }

            log.info("Fetching all jobs for user: {}", userId);

            List<Job> jobs = jobService.getJobsByUserId(userId);

            return ResponseEntity.ok(new ApiResponse("success", "Jobs retrieved successfully", jobs));
        } catch (Exception e) {
            log.error("Error fetching jobs for user: {}", e.getMessage(), e);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(new ApiResponse("error", "Failed to fetch jobs: " + e.getMessage()));
        }
    }

    /**
     * Update a job
     * PUT /api/v1/jobs/{jobId}
     * Only the job owner can update their job
     */
    @PutMapping("/{jobId}")
    public ResponseEntity<?> updateJob(@PathVariable Long jobId, @RequestBody UpdateJobRequest request) {
        try {
            Long userId = securityUtil.getCurrentUserId();
            if (userId == null) {
                return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                        .body(new ApiResponse("error", "Unauthorized: User information not found"));
            }

            log.info("Updating job with ID: {} by user: {}", jobId, userId);

            Optional<Job> existingJob = jobService.getJobById(jobId);

            if (existingJob.isEmpty()) {
                return ResponseEntity.status(HttpStatus.NOT_FOUND)
                        .body(new ApiResponse("error", "Job not found with ID: " + jobId));
            }

            Job job = existingJob.get();

            // Check if user owns this job
            if (!securityUtil.isResourceOwner(job.getCreatedBy().getUserId())) {
                log.warn("Unauthorized update attempt: User {} tried to update job {} owned by user {}",
                        userId, jobId, job.getCreatedBy().getUserId());
                return ResponseEntity.status(HttpStatus.FORBIDDEN)
                        .body(new ApiResponse("error", "Forbidden: You do not have permission to update this job"));
            }

            // Update fields if provided
            if (request.getJobType() != null) {
                job.setJobType(request.getJobType());
            }
            if (request.getPayload() != null) {
                job.setPayload(request.getPayload());
            }
            if (request.getCronExpression() != null) {
                job.setCronExpression(request.getCronExpression());
            }
            if (request.getNextExecutionTime() != null) {
                job.setNextExecutionTime(request.getNextExecutionTime());
            }
            if (request.getStatus() != null) {
                job.setStatus(request.getStatus());
            }
            if (request.getRetryInterval() != null) {
                job.setRetryInterval(request.getRetryInterval());
            }
            if (request.getMaxRetries() != null) {
                job.setMaxRetries(request.getMaxRetries());
            }

            Job updatedJob = jobService.updateJob(job);

            log.info("Job updated successfully with ID: {} by user: {}", updatedJob.getId(), userId);
            return ResponseEntity.ok(new ApiResponse("success", "Job updated successfully", updatedJob));
        } catch (Exception e) {
            log.error("Error updating job: {}", e.getMessage(), e);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(new ApiResponse("error", "Failed to update job: " + e.getMessage()));
        }
    }

    /**
     * Delete a job by ID
     * DELETE /api/v1/jobs/{jobId}
     * Only the job owner can delete their job
     */
    @DeleteMapping("/{jobId}")
    public ResponseEntity<?> deleteJobById(@PathVariable Long jobId) {
        try {
            Long userId = securityUtil.getCurrentUserId();
            if (userId == null) {
                return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                        .body(new ApiResponse("error", "Unauthorized: User information not found"));
            }

            log.info("Deleting job with ID: {} by user: {}", jobId, userId);

            Optional<Job> job = jobService.getJobById(jobId);

            if (job.isEmpty()) {
                return ResponseEntity.status(HttpStatus.NOT_FOUND)
                        .body(new ApiResponse("error", "Job not found with ID: " + jobId));
            }

            // Check if user owns this job
            if (!securityUtil.isResourceOwner(job.get().getCreatedBy().getUserId())) {
                log.warn("Unauthorized delete attempt: User {} tried to delete job {} owned by user {}",
                        userId, jobId, job.get().getCreatedBy().getUserId());
                return ResponseEntity.status(HttpStatus.FORBIDDEN)
                        .body(new ApiResponse("error", "Forbidden: You do not have permission to delete this job"));
            }

            jobService.deleteJobById(jobId);

            log.info("Job deleted successfully with ID: {} by user: {}", jobId, userId);
            return ResponseEntity.ok(new ApiResponse("success", "Job deleted successfully"));
        } catch (Exception e) {
            log.error("Error deleting job: {}", e.getMessage(), e);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(new ApiResponse("error", "Failed to delete job: " + e.getMessage()));
        }
    }

    /**
     * Delete all jobs created by the current user
     * DELETE /api/v1/jobs/all
     */
    @DeleteMapping("/all")
    public ResponseEntity<?> deleteAllMyJobs() {
        try {
            Long userId = securityUtil.getCurrentUserId();
            if (userId == null) {
                return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                        .body(new ApiResponse("error", "Unauthorized: User information not found"));
            }

            log.info("Deleting all jobs for user: {}", userId);

            List<Job> jobs = jobService.getJobsByUserId(userId);

            if (jobs.isEmpty()) {
                return ResponseEntity.status(HttpStatus.NOT_FOUND)
                        .body(new ApiResponse("error", "No jobs found for user: " + userId));
            }

            jobService.deleteAllJobsByUserId(userId);

            log.info("All jobs deleted successfully for user: {}", userId);
            return ResponseEntity.ok(new ApiResponse("success", "All jobs deleted successfully"));
        } catch (Exception e) {
            log.error("Error deleting all jobs: {}", e.getMessage(), e);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(new ApiResponse("error", "Failed to delete jobs: " + e.getMessage()));
        }
    }

    /**
     * Get job count for the current user
     * GET /api/v1/jobs/count
     */
    @GetMapping("/count")
    public ResponseEntity<?> getMyJobCount() {
        try {
            Long userId = securityUtil.getCurrentUserId();
            if (userId == null) {
                return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                        .body(new ApiResponse("error", "Unauthorized: User information not found"));
            }

            log.info("Fetching job count for user: {}", userId);

            List<Job> jobs = jobService.getJobsByUserId(userId);
            Map<String, Object> response = new HashMap<>();
            response.put("userId", userId);
            response.put("jobCount", jobs.size());

            return ResponseEntity.ok(new ApiResponse("success", "Job count retrieved successfully", response));
        } catch (Exception e) {
            log.error("Error fetching job count: {}", e.getMessage(), e);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(new ApiResponse("error", "Failed to fetch job count: " + e.getMessage()));
        }
    }
}
