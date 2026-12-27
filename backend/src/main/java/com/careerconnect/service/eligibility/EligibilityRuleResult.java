package com.careerconnect.service.eligibility;

public record EligibilityRuleResult(
        String ruleCode,
        String ruleLabel,
        boolean passed,
        String requiredValue,
        String actualValue,
        String explanation
) {}
