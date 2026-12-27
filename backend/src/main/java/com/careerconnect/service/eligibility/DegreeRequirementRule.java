package com.careerconnect.service.eligibility;

import com.careerconnect.entity.Job;
import com.careerconnect.entity.StudentProfile;
import com.careerconnect.entity.StudentSkill;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

import java.util.Arrays;
import java.util.List;

@Component
@Order(3)
public class DegreeRequirementRule implements EligibilityRule {

    @Override
    public EligibilityRuleResult evaluate(StudentProfile student, List<StudentSkill> studentSkills, Job job) {
        String rawDegrees = job.getAllowedDegrees();
        String studentDegree = student.getDegree() != null ? student.getDegree().trim() : null;

        if (rawDegrees == null || rawDegrees.isBlank()) {
            return new EligibilityRuleResult(
                    "DEGREE", "Degree Requirement", true,
                    "Any degree", studentDegree != null ? studentDegree : "Not provided",
                    "This role is open to all degree programs."
            );
        }

        List<String> allowed = Arrays.stream(rawDegrees.split(","))
                .map(String::trim)
                .filter(s -> !s.isEmpty())
                .toList();

        if (allowed.isEmpty()) {
            return new EligibilityRuleResult(
                    "DEGREE", "Degree Requirement", true,
                    "Any degree", studentDegree != null ? studentDegree : "Not provided",
                    "This role is open to all degree programs."
            );
        }

        String requiredDisplay = String.join(", ", allowed);
        if (studentDegree == null || studentDegree.isBlank()) {
            return new EligibilityRuleResult(
                    "DEGREE", "Degree Requirement", false,
                    requiredDisplay, "Not provided",
                    "Add your degree to your profile. Eligible degrees: " + requiredDisplay + "."
            );
        }

        String normalizedStudent = normalize(studentDegree);
        boolean passed = allowed.stream().anyMatch(d -> normalize(d).equals(normalizedStudent));
        String explanation = passed
                ? "Your degree (" + studentDegree + ") matches the eligible degree requirements."
                : "Your degree (" + studentDegree + ") is not in the eligible list (" + requiredDisplay + ").";
        return new EligibilityRuleResult(
                "DEGREE", "Degree Requirement", passed,
                requiredDisplay, studentDegree, explanation
        );
    }

    private String normalize(String degree) {
        return degree.toLowerCase().replaceAll("[^a-z0-9]", "");
    }
}
