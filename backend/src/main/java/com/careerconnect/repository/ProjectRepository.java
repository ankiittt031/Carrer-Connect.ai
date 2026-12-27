package com.careerconnect.repository;

import com.careerconnect.entity.Project;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface ProjectRepository extends JpaRepository<Project, UUID> {
    List<Project> findByStudentIdOrderByCreatedAtDesc(UUID studentId);
    Optional<Project> findByIdAndStudentId(UUID id, UUID studentId);
}
