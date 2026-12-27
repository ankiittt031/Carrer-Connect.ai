package com.careerconnect.service;

import com.careerconnect.enums.ApplicationStatus;
import com.careerconnect.exception.ConflictException;
import org.springframework.stereotype.Component;

import java.util.EnumMap;
import java.util.EnumSet;
import java.util.Map;
import java.util.Set;

@Component
public class ApplicationStateMachine {

    private static final Map<ApplicationStatus, Set<ApplicationStatus>> ALLOWED_TRANSITIONS =
            new EnumMap<>(ApplicationStatus.class);

    static {
        ALLOWED_TRANSITIONS.put(ApplicationStatus.APPLIED, EnumSet.of(
                ApplicationStatus.UNDER_REVIEW,
                ApplicationStatus.SHORTLISTED,
                ApplicationStatus.REJECTED,
                ApplicationStatus.WITHDRAWN
        ));
        ALLOWED_TRANSITIONS.put(ApplicationStatus.UNDER_REVIEW, EnumSet.of(
                ApplicationStatus.SHORTLISTED,
                ApplicationStatus.INTERVIEW_SCHEDULED,
                ApplicationStatus.REJECTED,
                ApplicationStatus.WITHDRAWN
        ));
        ALLOWED_TRANSITIONS.put(ApplicationStatus.SHORTLISTED, EnumSet.of(
                ApplicationStatus.INTERVIEW_SCHEDULED,
                ApplicationStatus.SELECTED,
                ApplicationStatus.REJECTED,
                ApplicationStatus.WITHDRAWN
        ));
        ALLOWED_TRANSITIONS.put(ApplicationStatus.INTERVIEW_SCHEDULED, EnumSet.of(
                ApplicationStatus.INTERVIEW_SCHEDULED,
                ApplicationStatus.SELECTED,
                ApplicationStatus.REJECTED,
                ApplicationStatus.WITHDRAWN
        ));
        ALLOWED_TRANSITIONS.put(ApplicationStatus.SELECTED, EnumSet.noneOf(ApplicationStatus.class));
        ALLOWED_TRANSITIONS.put(ApplicationStatus.REJECTED, EnumSet.noneOf(ApplicationStatus.class));
        ALLOWED_TRANSITIONS.put(ApplicationStatus.WITHDRAWN, EnumSet.noneOf(ApplicationStatus.class));
    }

    public boolean canTransition(ApplicationStatus from, ApplicationStatus to) {
        if (from == null || to == null) {
            return false;
        }
        return ALLOWED_TRANSITIONS.getOrDefault(from, Set.of()).contains(to);
    }

    public void validateTransition(ApplicationStatus from, ApplicationStatus to) {
        if (!canTransition(from, to)) {
            throw new ConflictException(
                    "Invalid application status transition from " + from + " to " + to);
        }
    }

    public Set<ApplicationStatus> allowedNext(ApplicationStatus current) {
        return Set.copyOf(ALLOWED_TRANSITIONS.getOrDefault(current, Set.of()));
    }
}
