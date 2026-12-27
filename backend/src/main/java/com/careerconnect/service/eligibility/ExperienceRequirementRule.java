package com.careerconnect.service.eligibility;

import com.careerconnect.entity.Job;
import com.careerconnect.entity.StudentProfile;
import com.careerconnect.entity.StudentSkill;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.List;

@Component
@Order(6)
public class ExperienceRequirementRule implements EligibilityRule {

    @Override
    public EligibilityRuleResult evaluate(StudentProfile student, List<StudentSkill> studentSkills, Job job) {
        BigDecimal required = job.getMinExperienceYears() != null ? job.getMinExperienceYears() : BigDecimal.ZERO;
        BigDecimal actual = student.getYearsOfExperience() != null ? student.getYearsOfExperience() : BigDecimal.ZERO;

        if (required.compareTo(BigDecimal.ZERO) <= 0) {
            return new EligibilityRuleResult(
                    "EXPERIENCE", "Experience Requirement", true,
                    "Freshers eligible", actual.toPlainString() + " yr(s)",
                    "Freshers are eligible to apply for this role."
            );
        }

        boolean passed = actual.compareTo(required) >= 0;
        String explanation = passed
                ? "Your experience (" + actual + " yr) meets the minimum requirement (" + required + " yr)."
                : "This role requires at least " + required + " year(s) of experience; your profile shows " + actual + " year(s).";

        return new EligibilityRuleResult(
                "EXPERIENCE", "Experience Requirement", passed,
                ">= " + required.toPlainString() + " yr(s)", actual.toPlainString() + " yr(s)", explanation
        );
    }
}
