package com.careerconnect.repository;

import com.careerconnect.entity.JobBookmark;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface JobBookmarkRepository extends JpaRepository<JobBookmark, UUID> {
    Page<JobBookmark> findByStudentIdOrderByCreatedAtDesc(UUID studentId, Pageable pageable);
    List<JobBookmark> findByStudentId(UUID studentId);
    Optional<JobBookmark> findByStudentIdAndJobId(UUID studentId, UUID jobId);
    boolean existsByStudentIdAndJobId(UUID studentId, UUID jobId);
    void deleteByStudentIdAndJobId(UUID studentId, UUID jobId);
}
