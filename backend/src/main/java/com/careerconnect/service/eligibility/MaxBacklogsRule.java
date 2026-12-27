package com.careerconnect.service.eligibility;

import com.careerconnect.entity.Job;
import com.careerconnect.entity.StudentProfile;
import com.careerconnect.entity.StudentSkill;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
@Order(2)
public class MaxBacklogsRule implements EligibilityRule {

    @Override
    public EligibilityRuleResult evaluate(StudentProfile student, List<StudentSkill> studentSkills, Job job) {
        int maxAllowed = job.getMaxBacklogs();
        int actual = student.getActiveBacklogs();
        boolean passed = actual <= maxAllowed;
        String explanation = passed
                ? "Your active backlogs (" + actual + ") are within the allowed limit (" + maxAllowed + ")."
                : "You have " + actual + " active backlog(s), which exceeds the maximum allowed (" + maxAllowed + ").";
        return new EligibilityRuleResult(
                "MAX_BACKLOGS", "Active Backlogs Limit", passed,
                "<= " + maxAllowed, String.valueOf(actual), explanation
        );
    }
}
