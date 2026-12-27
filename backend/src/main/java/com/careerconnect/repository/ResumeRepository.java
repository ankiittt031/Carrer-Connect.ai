package com.careerconnect.repository;

import com.careerconnect.entity.Resume;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface ResumeRepository extends JpaRepository<Resume, UUID> {
    List<Resume> findByStudentIdOrderByUploadedAtDesc(UUID studentId);
    Optional<Resume> findByStudentIdAndPrimaryTrue(UUID studentId);
    Optional<Resume> findByIdAndStudentId(UUID id, UUID studentId);
    long countByStudentId(UUID studentId);
}
