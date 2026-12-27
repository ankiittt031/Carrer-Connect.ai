package com.careerconnect.service.eligibility;

import java.math.BigDecimal;
import java.util.List;

public record EligibilityEvaluation(
        boolean eligible,
        BigDecimal score,
        String summary,
        List<EligibilityRuleResult> ruleResults
) {}
