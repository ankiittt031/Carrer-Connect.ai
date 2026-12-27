package com.careerconnect.repository;

import com.careerconnect.entity.Application;
import com.careerconnect.enums.ApplicationStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface ApplicationRepository extends JpaRepository<Application, UUID> {
    boolean existsByJobIdAndStudentId(UUID jobId, UUID studentId);
    Optional<Application> findByJobIdAndStudentId(UUID jobId, UUID studentId);
    Page<Application> findByStudentIdOrderByAppliedAtDesc(UUID studentId, Pageable pageable);
    Page<Application> findByJobIdOrderByAppliedAtDesc(UUID jobId, Pageable pageable);
    Page<Application> findByJobIdAndStatusOrderByAppliedAtDesc(UUID jobId, ApplicationStatus status, Pageable pageable);
    long countByJobId(UUID jobId);
    long countByStatus(ApplicationStatus status);
    long countByStudentId(UUID studentId);
    long countByStudentIdAndStatus(UUID studentId, ApplicationStatus status);
    long countByJobRecruiterId(UUID recruiterId);
    long countByJobRecruiterIdAndStatus(UUID recruiterId, ApplicationStatus status);
    List<Application> findByStudentId(UUID studentId);

    @Query("SELECT a FROM Application a WHERE a.job.recruiter.id = :recruiterId ORDER BY a.appliedAt DESC")
    Page<Application> findByRecruiterId(@Param("recruiterId") UUID recruiterId, Pageable pageable);

    @Query("""
            SELECT COUNT(a) > 0 FROM Application a
            WHERE a.student.id = :studentId AND a.job.recruiter.id = :recruiterId
            """)
    boolean hasStudentAppliedToRecruiter(@Param("studentId") UUID studentId, @Param("recruiterId") UUID recruiterId);

    @Query("""
            SELECT COUNT(a) > 0 FROM Application a
            WHERE a.resume.id = :resumeId AND a.job.recruiter.id = :recruiterId
            """)
    boolean isResumeAccessibleByRecruiter(@Param("resumeId") UUID resumeId, @Param("recruiterId") UUID recruiterId);

    @Query("SELECT a.job.id, COUNT(a) FROM Application a WHERE a.job.id IN :jobIds GROUP BY a.job.id")
    List<Object[]> countByJobIds(@Param("jobIds") Collection<UUID> jobIds);

    @Query("SELECT a.appliedAt, a.status FROM Application a WHERE a.appliedAt >= :since")
    List<Object[]> findTrendRowsSince(@Param("since") Instant since);

    @Query("SELECT a.status, COUNT(a) FROM Application a GROUP BY a.status")
    List<Object[]> countGroupedByStatus();

    @Query("SELECT a.status, COUNT(a) FROM Application a WHERE a.job.recruiter.id = :recruiterId GROUP BY a.status")
    List<Object[]> countByRecruiterGroupedByStatus(@Param("recruiterId") UUID recruiterId);

    @Query("""
            SELECT a FROM Application a
            WHERE (:status IS NULL OR a.status = :status)
              AND (:query IS NULL OR :query = ''
                   OR LOWER(a.job.title) LIKE LOWER(CONCAT('%', :query, '%'))
                   OR LOWER(a.student.user.fullName) LIKE LOWER(CONCAT('%', :query, '%'))
                   OR LOWER(a.job.company.name) LIKE LOWER(CONCAT('%', :query, '%')))
            ORDER BY a.appliedAt DESC
            """)
    Page<Application> searchApplications(@Param("status") ApplicationStatus status, @Param("query") String query, Pageable pageable);
}
