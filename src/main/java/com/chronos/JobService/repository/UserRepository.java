package com.chronos.JobService.repository;

import com.chronos.JobService.entity.UserDomain;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface UserRepository extends JpaRepository<UserDomain, Long> {

    /**
     * Find a user by email
     */
    Optional<UserDomain> findByEmail(String email);

    /**
     * Check if a user exists by email
     */
    boolean existsByEmail(String email);
}

