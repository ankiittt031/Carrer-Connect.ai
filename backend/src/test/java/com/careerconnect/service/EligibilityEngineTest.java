package com.careerconnect.service;

import com.careerconnect.entity.Job;
import com.careerconnect.entity.JobRequiredSkill;
import com.careerconnect.entity.Skill;
import com.careerconnect.entity.StudentProfile;
import com.careerconnect.entity.StudentSkill;
import com.careerconnect.enums.Proficiency;
import com.careerconnect.service.eligibility.DegreeRequirementRule;
import com.careerconnect.service.eligibility.EligibilityEngine;
import com.careerconnect.service.eligibility.EligibilityEvaluation;
import com.careerconnect.service.eligibility.ExperienceRequirementRule;
import com.careerconnect.service.eligibility.GraduationYearRule;
import com.careerconnect.service.eligibility.MaxBacklogsRule;
import com.careerconnect.service.eligibility.MinCgpaRule;
import com.careerconnect.service.eligibility.RequiredSkillsRule;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class EligibilityEngineTest {

    private EligibilityEngine engine;
    private Skill javaSkill;
    private Skill sqlSkill;

    @BeforeEach
    void setUp() {
        engine = new EligibilityEngine(List.of(
                new MinCgpaRule(),
                new MaxBacklogsRule(),
                new DegreeRequirementRule(),
                new GraduationYearRule(),
                new RequiredSkillsRule(),
                new ExperienceRequirementRule()
        ));
        javaSkill = new Skill("Java", "java", "BACKEND");
        javaSkill.setId(1L);
        sqlSkill = new Skill("SQL", "sql", "DATABASE");
        sqlSkill.setId(2L);
    }

    @Test
    void returnsEligibleWhenAllCriteriaAreMet() {
        StudentProfile student = baseStudent(new BigDecimal("8.80"), 0, "B.Tech", 2026, new BigDecimal("1.0"));
        Job job = baseJob(new BigDecimal("7.50"), 0, "B.Tech,M.Tech", "2026", new BigDecimal("0.5"));
        job.getRequiredSkills().add(new JobRequiredSkill(job, javaSkill, true, Proficiency.INTERMEDIATE));
        job.getRequiredSkills().add(new JobRequiredSkill(job, sqlSkill, true, Proficiency.BEGINNER));

        List<StudentSkill> skills = List.of(
                new StudentSkill(student, javaSkill, Proficiency.ADVANCED, BigDecimal.ONE),
                new StudentSkill(student, sqlSkill, Proficiency.INTERMEDIATE, BigDecimal.ONE)
        );

        EligibilityEvaluation eval = engine.evaluate(student, skills, job);

        assertThat(eval.eligible()).isTrue();
        assertThat(eval.score()).isEqualByComparingTo("100.00");
        assertThat(eval.ruleResults()).hasSize(6).allMatch(r -> r.passed());
    }

    @Test
    void explainsIneligibilityAcrossMultipleFailedRules() {
        StudentProfile student = baseStudent(new BigDecimal("6.80"), 2, "BCA", 2027, BigDecimal.ZERO);
        Job job = baseJob(new BigDecimal("7.50"), 0, "B.Tech,M.Tech", "2026", BigDecimal.ONE);
        job.getRequiredSkills().add(new JobRequiredSkill(job, javaSkill, true, Proficiency.INTERMEDIATE));

        List<StudentSkill> skills = List.of(
                new StudentSkill(student, javaSkill, Proficiency.BEGINNER, BigDecimal.ZERO)
        );

        EligibilityEvaluation eval = engine.evaluate(student, skills, job);

        assertThat(eval.eligible()).isFalse();
        assertThat(eval.score()).isEqualByComparingTo("0.00");
        assertThat(eval.summary())
                .contains("CGPA")
                .contains("backlog")
                .contains("degree")
                .contains("graduation batch")
                .contains("Java");
    }

    private StudentProfile baseStudent(BigDecimal cgpa, int backlogs, String degree, int year, BigDecimal exp) {
        StudentProfile sp = new StudentProfile();
        sp.setCgpa(cgpa);
        sp.setActiveBacklogs(backlogs);
        sp.setDegree(degree);
        sp.setGraduationYear(year);
        sp.setYearsOfExperience(exp);
        return sp;
    }

    private Job baseJob(BigDecimal minCgpa, int maxBacklogs, String degrees, String years, BigDecimal minExp) {
        Job job = new Job();
        job.setMinCgpa(minCgpa);
        job.setMaxBacklogs(maxBacklogs);
        job.setAllowedDegrees(degrees);
        job.setGraduationYears(years);
        job.setMinExperienceYears(minExp);
        return job;
    }
}
