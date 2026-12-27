package com.careerconnect.repository;

import com.careerconnect.entity.StudentSkill;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface StudentSkillRepository extends JpaRepository<StudentSkill, UUID> {
    List<StudentSkill> findByStudentId(UUID studentId);
    List<StudentSkill> findByStudentIdIn(Collection<UUID> studentIds);
    Optional<StudentSkill> findByStudentIdAndSkillId(UUID studentId, Long skillId);
    void deleteByIdAndStudentId(UUID id, UUID studentId);
}
