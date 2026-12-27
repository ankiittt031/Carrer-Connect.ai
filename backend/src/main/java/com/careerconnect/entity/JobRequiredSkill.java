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
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

import java.util.UUID;

@Entity
@Table(name = "job_required_skills", uniqueConstraints = @UniqueConstraint(columnNames = {"job_id", "skill_id"}))
public class JobRequiredSkill {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "job_id", nullable = false)
    private Job job;

    @ManyToOne(fetch = FetchType.EAGER, optional = false)
    @JoinColumn(name = "skill_id", nullable = false)
    private Skill skill;

    @Column(nullable = false)
    private boolean mandatory = true;

    @Enumerated(EnumType.STRING)
    @Column(name = "min_proficiency", length = 20)
    private Proficiency minProficiency = Proficiency.BEGINNER;

    public JobRequiredSkill() {}

    public JobRequiredSkill(Job job, Skill skill, boolean mandatory, Proficiency minProficiency) {
        this.job = job;
        this.skill = skill;
        this.mandatory = mandatory;
        this.minProficiency = minProficiency != null ? minProficiency : Proficiency.BEGINNER;
    }

    public UUID getId() { return id; }
    public Job getJob() { return job; }
    public void setJob(Job job) { this.job = job; }
    public Skill getSkill() { return skill; }
    public void setSkill(Skill skill) { this.skill = skill; }
    public boolean isMandatory() { return mandatory; }
    public void setMandatory(boolean mandatory) { this.mandatory = mandatory; }
    public Proficiency getMinProficiency() { return minProficiency; }
    public void setMinProficiency(Proficiency minProficiency) { this.minProficiency = minProficiency; }
}
