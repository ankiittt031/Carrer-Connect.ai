package com.careerconnect.service.eligibility;

import com.careerconnect.entity.Job;
import com.careerconnect.entity.StudentProfile;
import com.careerconnect.entity.StudentSkill;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;
import java.util.stream.Collectors;

@Service
public class EligibilityEngine {

    private final List<EligibilityRule> rules;

    public EligibilityEngine(List<EligibilityRule> rules) {
        this.rules = rules;
    }

    public EligibilityEvaluation evaluate(StudentProfile student, List<StudentSkill> studentSkills, Job job) {
        List<EligibilityRuleResult> results = rules.stream()
                .map(rule -> rule.evaluate(student, studentSkills, job))
                .toList();

        long passedCount = results.stream().filter(EligibilityRuleResult::passed).count();
        boolean eligible = passedCount == results.size();

        BigDecimal score = results.isEmpty()
                ? BigDecimal.valueOf(100)
                : BigDecimal.valueOf(passedCount)
                        .multiply(BigDecimal.valueOf(100))
                        .divide(BigDecimal.valueOf(results.size()), 2, RoundingMode.HALF_UP);

        String summary;
        if (eligible) {
            summary = "Eligible — you satisfy all " + results.size() + " eligibility criteria for this role.";
        } else {
            String failedReasons = results.stream()
                    .filter(r -> !r.passed())
                    .map(EligibilityRuleResult::explanation)
                    .collect(Collectors.joining(" "));
            summary = "Not fully eligible (" + passedCount + "/" + results.size() + " checks passed). " + failedReasons;
        }

        return new EligibilityEvaluation(eligible, score, summary, results);
    }
}
