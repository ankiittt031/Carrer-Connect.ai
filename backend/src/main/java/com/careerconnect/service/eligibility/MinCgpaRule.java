package com.careerconnect.service.eligibility;

import com.careerconnect.entity.Job;
import com.careerconnect.entity.StudentProfile;
import com.careerconnect.entity.StudentSkill;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.List;

@Component
@Order(1)
public class MinCgpaRule implements EligibilityRule {

    @Override
    public EligibilityRuleResult evaluate(StudentProfile student, List<StudentSkill> studentSkills, Job job) {
        BigDecimal minCgpa = job.getMinCgpa() != null ? job.getMinCgpa() : BigDecimal.ZERO;
        if (minCgpa.compareTo(BigDecimal.ZERO) <= 0) {
            return new EligibilityRuleResult(
                    "MIN_CGPA", "Minimum CGPA", true,
                    "No minimum", student.getCgpa() != null ? student.getCgpa().toPlainString() : "Not provided",
                    "This role has no minimum CGPA requirement."
            );
        }
        if (student.getCgpa() == null) {
            return new EligibilityRuleResult(
                    "MIN_CGPA", "Minimum CGPA", false,
                    ">= " + minCgpa.toPlainString(), "Not provided",
                    "Add your CGPA to your profile. This role requires at least " + minCgpa.toPlainString() + " CGPA."
            );
        }
        boolean passed = student.getCgpa().compareTo(minCgpa) >= 0;
        String explanation = passed
                ? "Your CGPA (" + student.getCgpa() + ") meets the minimum requirement (" + minCgpa + ")."
                : "Your CGPA (" + student.getCgpa() + ") is below the required minimum (" + minCgpa + ").";
        return new EligibilityRuleResult(
                "MIN_CGPA", "Minimum CGPA", passed,
                ">= " + minCgpa.toPlainString(), student.getCgpa().toPlainString(), explanation
        );
    }
}
