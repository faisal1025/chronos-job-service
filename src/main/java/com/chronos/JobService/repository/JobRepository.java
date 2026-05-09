package com.chronos.JobService.repository;

import com.chronos.JobService.entity.Job;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface JobRepository extends JpaRepository<Job, Long> {

    /**
     * Find all jobs created by a specific user
     */
    List<Job> findAllByCreatedBy_UserId(Long userId);

    /**
     * Find a job by ID with its creator details
     */
    Optional<Job> findByIdAndCreatedBy_UserId(Long jobId, Long userId);

    /**
     * Delete all jobs created by a specific user (will trigger orphanRemoval on User)
     */
    void deleteAllByCreatedBy_UserId(Long userId);

    /**
     * Count jobs created by a specific user
     */
    long countByCreatedBy_UserId(Long userId);
}

