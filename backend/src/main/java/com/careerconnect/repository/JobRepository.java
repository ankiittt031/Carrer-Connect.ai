package com.careerconnect.repository;

import com.careerconnect.entity.Job;
import com.careerconnect.enums.JobStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public interface JobRepository extends JpaRepository<Job, UUID>, JpaSpecificationExecutor<Job> {
    Page<Job> findByRecruiterId(UUID recruiterId, Pageable pageable);
    Page<Job> findByCompanyIdAndStatus(UUID companyId, JobStatus status, Pageable pageable);
    long countByStatus(JobStatus status);
    long countByRecruiterId(UUID recruiterId);
    long countByRecruiterIdAndStatus(UUID recruiterId, JobStatus status);
    List<Job> findTop5ByStatusOrderByCreatedAtDesc(JobStatus status);

    @Query("""
            SELECT j FROM Job j
            WHERE (:status IS NULL OR j.status = :status)
              AND (:query IS NULL OR :query = ''
                   OR LOWER(j.title) LIKE LOWER(CONCAT('%', :query, '%'))
                   OR LOWER(j.company.name) LIKE LOWER(CONCAT('%', :query, '%')))
            ORDER BY j.createdAt DESC
            """)
    Page<Job> searchForAdmin(@Param("status") JobStatus status, @Param("query") String query, Pageable pageable);

    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("UPDATE Job j SET j.status = :expired WHERE j.status = :active AND j.applicationDeadline IS NOT NULL AND j.applicationDeadline < :now")
    int expirePastDeadlineJobs(
            @Param("active") JobStatus active,
            @Param("expired") JobStatus expired,
            @Param("now") Instant now
    );
}
