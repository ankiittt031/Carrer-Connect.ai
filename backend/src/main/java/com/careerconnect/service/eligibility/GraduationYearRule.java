package com.careerconnect.service.eligibility;

import com.careerconnect.entity.Job;
import com.careerconnect.entity.StudentProfile;
import com.careerconnect.entity.StudentSkill;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

import java.util.Arrays;
import java.util.List;

@Component
@Order(4)
public class GraduationYearRule implements EligibilityRule {

    @Override
    public EligibilityRuleResult evaluate(StudentProfile student, List<StudentSkill> studentSkills, Job job) {
        String rawYears = job.getGraduationYears();
        String studentYear = student.getGraduationYear() != null ? String.valueOf(student.getGraduationYear()) : null;

        if (rawYears == null || rawYears.isBlank()) {
            return new EligibilityRuleResult(
                    "GRADUATION_YEAR", "Graduation Year", true,
                    "Any batch", studentYear != null ? studentYear : "Not provided",
                    "This role accepts candidates from any graduation batch."
            );
        }

        List<String> allowed = Arrays.stream(rawYears.split(","))
                .map(String::trim)
                .filter(s -> !s.isEmpty())
                .toList();
        String requiredDisplay = String.join(", ", allowed);

        if (studentYear == null) {
            return new EligibilityRuleResult(
                    "GRADUATION_YEAR", "Graduation Year", false,
                    requiredDisplay, "Not provided",
                    "Add your graduation year to your profile. Eligible batches: " + requiredDisplay + "."
            );
        }

        boolean passed = allowed.contains(studentYear);
        String explanation = passed
                ? "Your graduation batch (" + studentYear + ") is eligible for this role."
                : "Your graduation batch (" + studentYear + ") is not among the eligible batches (" + requiredDisplay + ").";
        return new EligibilityRuleResult(
                "GRADUATION_YEAR", "Graduation Year", passed,
                requiredDisplay, studentYear, explanation
        );
    }
}
