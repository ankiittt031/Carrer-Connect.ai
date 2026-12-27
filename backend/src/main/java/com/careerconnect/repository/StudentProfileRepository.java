package com.careerconnect.repository;

import com.careerconnect.entity.StudentProfile;
import com.careerconnect.enums.PlacementStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

import java.util.Optional;
import java.util.UUID;

public interface StudentProfileRepository extends JpaRepository<StudentProfile, UUID>, JpaSpecificationExecutor<StudentProfile> {
    Optional<StudentProfile> findByUserId(UUID userId);
    boolean existsByRollNumberIgnoreCase(String rollNumber);
    long countByPlacementStatus(PlacementStatus status);
}
