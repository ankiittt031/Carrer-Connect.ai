package com.careerconnect.service.eligibility;

import com.careerconnect.entity.Job;
import com.careerconnect.entity.JobRequiredSkill;
import com.careerconnect.entity.StudentProfile;
import com.careerconnect.entity.StudentSkill;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Component
@Order(5)
public class RequiredSkillsRule implements EligibilityRule {

    @Override
    public EligibilityRuleResult evaluate(StudentProfile student, List<StudentSkill> studentSkills, Job job) {
        List<JobRequiredSkill> mandatory = job.getRequiredSkills().stream()
                .filter(JobRequiredSkill::isMandatory)
                .toList();

        if (mandatory.isEmpty()) {
            return new EligibilityRuleResult(
                    "REQUIRED_SKILLS", "Mandatory Technical Skills", true,
                    "No mandatory skills", studentSkills.size() + " skill(s) listed",
                    "This role has no strictly mandatory technical skill prerequisites."
            );
        }

        Map<Long, StudentSkill> ownedBySkillId = studentSkills.stream()
                .collect(Collectors.toMap(ss -> ss.getSkill().getId(), ss -> ss, (a, b) -> a));

        List<String> matched = new ArrayList<>();
        List<String> missing = new ArrayList<>();

        for (JobRequiredSkill req : mandatory) {
            StudentSkill owned = ownedBySkillId.get(req.getSkill().getId());
            if (owned != null && owned.getProficiency().meetsRequirement(req.getMinProficiency())) {
                matched.add(req.getSkill().getName());
            } else if (owned != null) {
                missing.add(req.getSkill().getName() + " (need " + req.getMinProficiency().name() + ")");
            } else {
                missing.add(req.getSkill().getName());
            }
        }

        String requiredDisplay = mandatory.stream().map(r -> r.getSkill().getName()).collect(Collectors.joining(", "));
        String actualDisplay = matched.isEmpty()
                ? "None matched"
                : matched.size() + "/" + mandatory.size() + " matched (" + String.join(", ", matched) + ")";

        boolean passed = missing.isEmpty();
        String explanation = passed
                ? "You possess all " + mandatory.size() + " mandatory technical skills required for this role."
                : "Missing required skill(s): " + String.join(", ", missing) + ".";

        return new EligibilityRuleResult(
                "REQUIRED_SKILLS", "Mandatory Technical Skills", passed,
                requiredDisplay, actualDisplay, explanation
        );
    }
}
