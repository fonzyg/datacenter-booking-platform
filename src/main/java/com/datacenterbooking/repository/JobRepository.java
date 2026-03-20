package com.datacenterbooking.repository;

import com.datacenterbooking.entity.Job;
import com.datacenterbooking.entity.JobStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

/**
 * JobRepository - JPA Data Access Object for Job entity
 * Provides database query methods for CRUD operations and custom queries on Jobs
 * Spring-Data-JPA automatically implements standard CRUD methods
 */
@Repository
public interface JobRepository extends JpaRepository<Job, Long> {

    /**
     * Find all jobs belonging to a specific client
     * Used to retrieve client's job history and current bookings
     * 
     * @param clientId the ID of the client
     * @return list of all jobs for that client
     */
    List<Job> findByClientId(Long clientId);

    /**
     * Find all jobs with a specific status
     * Useful for filtering jobs by their current state (e.g., all SCHEDULED jobs)
     * 
     * @param jobStatus the status to filter by
     * @return list of jobs with that status
     */
    List<Job> findByJobStatus(JobStatus jobStatus);

    /**
     * Custom query to find all upcoming/active jobs that are scheduled or in progress
     * Excludes completed, cancelled, and pending jobs
     * Orders by scheduled date to show earliest jobs first
     * 
     * @return list of upcoming jobs sorted by scheduled date ascending
     */
    @Query("SELECT j FROM Job j WHERE j.jobStatus IN ('SCHEDULED', 'IN_PROGRESS') " +
           "ORDER BY j.scheduledDateTime ASC")
    List<Job> findAllUpcomingJobs();

    /**
     * Custom query to find jobs for a specific client that are scheduled or in progress
     * Combines client filter with status filter for client-specific upcoming jobs
     * 
     * @param clientId the ID of the client
     * @return list of client's upcoming jobs
     */
    @Query("SELECT j FROM Job j WHERE j.client.id = :clientId " +
           "AND j.jobStatus IN ('SCHEDULED', 'IN_PROGRESS') " +
           "ORDER BY j.scheduledDateTime ASC")
    List<Job> findUpcomingJobsByClientId(@Param("clientId") Long clientId);

    /**
     * Find all jobs that need reminders (scheduled within next 24 hours but not yet reminded)
     * Used by the scheduler to send 24-hour before notifications
     * 
     * @param now current time
     * @param tomorrow time 24 hours from now
     * @return list of jobs scheduled within next 24 hours
     */
    @Query("SELECT j FROM Job j WHERE j.jobStatus = 'SCHEDULED' " +
           "AND j.scheduledDateTime > :now " +
           "AND j.scheduledDateTime <= :tomorrow")
    List<Job> findJobsNeedingReminders(@Param("now") LocalDateTime now, @Param("tomorrow") LocalDateTime tomorrow);

}
