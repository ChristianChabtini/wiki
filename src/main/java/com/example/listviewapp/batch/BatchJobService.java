package com.example.listviewapp.batch;

import org.springframework.batch.core.*;
import org.springframework.batch.core.launch.JobLauncher;
import org.springframework.batch.core.repository.JobExecutionAlreadyRunningException;
import org.springframework.batch.core.repository.JobInstanceAlreadyCompleteException;
import org.springframework.batch.core.repository.JobRestartException;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.Date;
import java.util.HashMap;
import java.util.Map;

@Service
public class BatchJobService {
    
    @Autowired
    private JobLauncher jobLauncher;
    
    @Autowired
    private Job processItemsJob;
    
    public JobExecution startJob() throws JobExecutionAlreadyRunningException, 
            JobRestartException, JobInstanceAlreadyCompleteException, JobParametersInvalidException {
        
        JobParameters jobParameters = new JobParametersBuilder()
                .addDate("timestamp", new Date())
                .toJobParameters();
        
        return jobLauncher.run(processItemsJob, jobParameters);
    }
    
    public Map<String, Object> getJobStatus(JobExecution jobExecution) {
        Map<String, Object> status = new HashMap<>();
        status.put("jobId", jobExecution.getJobId());
        status.put("status", jobExecution.getStatus().toString());
        status.put("startTime", jobExecution.getStartTime());
        status.put("endTime", jobExecution.getEndTime());
        status.put("exitStatus", jobExecution.getExitStatus().getExitCode());
        
        return status;
    }
}