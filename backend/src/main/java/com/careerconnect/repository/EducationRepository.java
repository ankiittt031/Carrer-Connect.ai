package com.careerconnect.repository;

import com.careerconnect.entity.Education;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface EducationRepository extends JpaRepository<Education, UUID> {
    List<Education> findByStudentIdOrderByStartDateDesc(UUID studentId);
    Optional<Education> findByIdAndStudentId(UUID id, UUID studentId);
}
