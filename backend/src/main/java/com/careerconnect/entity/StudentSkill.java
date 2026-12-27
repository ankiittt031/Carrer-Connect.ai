package com.careerconnect.entity;

import com.careerconnect.enums.Proficiency;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "student_skills", uniqueConstraints = @UniqueConstraint(columnNames = {"student_id", "skill_id"}))
public class StudentSkill {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "student_id", nullable = false)
    private StudentProfile student;

    @ManyToOne(fetch = FetchType.EAGER, optional = false)
    @JoinColumn(name = "skill_id", nullable = false)
    private Skill skill;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private Proficiency proficiency = Proficiency.INTERMEDIATE;

    @Column(name = "years_used", nullable = false, precision = 4, scale = 1)
    private BigDecimal yearsUsed = BigDecimal.ZERO;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @PrePersist
    void onCreate() {
        if (this.createdAt == null) {
            this.createdAt = Instant.now();
        }
    }

    public StudentSkill() {}

    public StudentSkill(StudentProfile student, Skill skill, Proficiency proficiency, BigDecimal yearsUsed) {
        this.student = student;
        this.skill = skill;
        this.proficiency = proficiency != null ? proficiency : Proficiency.INTERMEDIATE;
        this.yearsUsed = yearsUsed != null ? yearsUsed : BigDecimal.ZERO;
    }

    public UUID getId() { return id; }
    public StudentProfile getStudent() { return student; }
    public void setStudent(StudentProfile student) { this.student = student; }
    public Skill getSkill() { return skill; }
    public void setSkill(Skill skill) { this.skill = skill; }
    public Proficiency getProficiency() { return proficiency; }
    public void setProficiency(Proficiency proficiency) { this.proficiency = proficiency; }
    public BigDecimal getYearsUsed() { return yearsUsed; }
    public void setYearsUsed(BigDecimal yearsUsed) { this.yearsUsed = yearsUsed; }
    public Instant getCreatedAt() { return createdAt; }
}
