package com.careerconnect.repository;

import com.careerconnect.entity.Experience;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface ExperienceRepository extends JpaRepository<Experience, UUID> {
    List<Experience> findByStudentIdOrderByStartDateDesc(UUID studentId);
    Optional<Experience> findByIdAndStudentId(UUID id, UUID studentId);
}
