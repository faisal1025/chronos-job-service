package com.chronos.JobService.dto;

import com.chronos.JobService.entity.JobType;
import com.chronos.JobService.entity.Payload;
import com.chronos.JobService.entity.Status;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class CreateJobRequest {
    private JobType jobType;
    private Payload payload;
    private String cronExpression;
    private LocalDateTime nextExecutionTime;
    private Status status;
    private Long retryInterval;
    private Byte maxRetries;
}

