package com.careerconnect.repository;

import com.careerconnect.entity.Interview;
import com.careerconnect.enums.InterviewStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public interface InterviewRepository extends JpaRepository<Interview, UUID> {
    List<Interview> findByApplicationIdOrderByRoundNumberAscScheduledAtAsc(UUID applicationId);
    List<Interview> findByRecruiterIdOrderByScheduledAtAsc(UUID recruiterId);

    @Query("SELECT i FROM Interview i WHERE i.application.student.id = :studentId ORDER BY i.scheduledAt ASC")
    List<Interview> findByStudentId(@Param("studentId") UUID studentId);

    @Query("""
            SELECT i FROM Interview i
            WHERE i.status = :status
              AND i.reminderSentAt IS NULL
              AND i.scheduledAt BETWEEN :from AND :to
            """)
    List<Interview> findDueForReminder(
            @Param("status") InterviewStatus status,
            @Param("from") Instant from,
            @Param("to") Instant to
    );

    Page<Interview> findAllByOrderByScheduledAtDesc(Pageable pageable);

    long countByStatusAndScheduledAtAfter(InterviewStatus status, Instant after);
    long countByRecruiterIdAndStatusAndScheduledAtAfter(UUID recruiterId, InterviewStatus status, Instant after);
}
