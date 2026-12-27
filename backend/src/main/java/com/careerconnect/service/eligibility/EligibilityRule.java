package com.careerconnect.service.eligibility;

import com.careerconnect.entity.Job;
import com.careerconnect.entity.StudentProfile;
import com.careerconnect.entity.StudentSkill;

import java.util.List;

public interface EligibilityRule {
    EligibilityRuleResult evaluate(StudentProfile student, List<StudentSkill> studentSkills, Job job);
}
