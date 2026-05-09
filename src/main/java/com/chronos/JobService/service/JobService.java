package com.chronos.JobService.service;

import com.chronos.JobService.entity.Job;
import com.chronos.JobService.entity.UserDomain;
import com.chronos.JobService.repository.JobRepository;
import com.chronos.JobService.repository.UserRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;

@Service
@Transactional
public class JobService {

    private static final Logger log = LoggerFactory.getLogger(JobService.class);

    @Autowired
    private JobRepository jobRepository;

    @Autowired
    private UserRepository userRepository;

    /**
     * Create a new job and automatically create or retrieve the user if not present
     */
    public Job createJob(Job job, Long userId, String userEmail) {
        // Find or create the user
        UserDomain user = userRepository.findById(userId)
                .orElseGet(() -> {
                    UserDomain newUser = new UserDomain();
                    newUser.setUserId(userId);
                    newUser.setEmail(userEmail);
                    log.info("Creating new user with ID: {} and email: {}", userId, userEmail);
                    return userRepository.save(newUser);
                });

        job.setCreatedBy(user);
        Job savedJob = jobRepository.save(job);
        log.info("Job created with ID: {} by user: {}", savedJob.getId(), user.getUserId());
        return savedJob;
    }

    /**
     * Get a job by ID
     */
    public Optional<Job> getJobById(Long jobId) {
        return jobRepository.findById(jobId);
    }

    /**
     * Get all jobs created by a specific user
     */
    public List<Job> getJobsByUserId(Long userId) {
        return jobRepository.findAllByCreatedBy_UserId(userId);
    }

    /**
     * Update a job
     */
    public Job updateJob(Job job) {
        return jobRepository.save(job);
    }

    /**
     * Delete a job by ID
     * If this is the last job for a user, the user will be automatically deleted due to orphanRemoval
     */
    public void deleteJobById(Long jobId) {
        jobRepository.deleteById(jobId);
        log.info("Job with ID: {} deleted", jobId);
    }

    /**
     * Delete all jobs created by a specific user
     * The user will be automatically deleted due to orphanRemoval
     */
    public void deleteAllJobsByUserId(Long userId) {
        long jobCount = jobRepository.countByCreatedBy_UserId(userId);
        jobRepository.deleteAllByCreatedBy_UserId(userId);
        log.info("Deleted {} jobs for user: {}", jobCount, userId);
    }

    /**
     * Get user by ID
     */
    public Optional<UserDomain> getUserById(Long userId) {
        return userRepository.findById(userId);
    }

    /**
     * Get or create a user
     */
    public UserDomain getOrCreateUser(Long userId, String email) {
        return userRepository.findById(userId)
                .orElseGet(() -> {
                    UserDomain newUser = new UserDomain();
                    newUser.setUserId(userId);
                    newUser.setEmail(email);
                    log.info("Creating new user with ID: {} and email: {}", userId, email);
                    return userRepository.save(newUser);
                });
    }
}

