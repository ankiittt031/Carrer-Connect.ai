package com.careerconnect.service;

import com.careerconnect.enums.ApplicationStatus;
import com.careerconnect.exception.ConflictException;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class ApplicationStateMachineTest {

    private final ApplicationStateMachine sm = new ApplicationStateMachine();

    @Test
    void allowsValidLifecycleProgression() {
        assertThat(sm.canTransition(ApplicationStatus.APPLIED, ApplicationStatus.UNDER_REVIEW)).isTrue();
        assertThat(sm.canTransition(ApplicationStatus.UNDER_REVIEW, ApplicationStatus.SHORTLISTED)).isTrue();
        assertThat(sm.canTransition(ApplicationStatus.SHORTLISTED, ApplicationStatus.INTERVIEW_SCHEDULED)).isTrue();
        assertThat(sm.canTransition(ApplicationStatus.INTERVIEW_SCHEDULED, ApplicationStatus.INTERVIEW_SCHEDULED)).isTrue();
        assertThat(sm.canTransition(ApplicationStatus.INTERVIEW_SCHEDULED, ApplicationStatus.SELECTED)).isTrue();
        assertThat(sm.canTransition(ApplicationStatus.APPLIED, ApplicationStatus.WITHDRAWN)).isTrue();
    }

    @Test
    void blocksIllegalTransitionsFromTerminalStates() {
        assertThatThrownBy(() -> sm.validateTransition(ApplicationStatus.SELECTED, ApplicationStatus.REJECTED))
                .isInstanceOf(ConflictException.class);
        assertThatThrownBy(() -> sm.validateTransition(ApplicationStatus.WITHDRAWN, ApplicationStatus.SHORTLISTED))
                .isInstanceOf(ConflictException.class);
        assertThatThrownBy(() -> sm.validateTransition(ApplicationStatus.APPLIED, ApplicationStatus.SELECTED))
                .isInstanceOf(ConflictException.class);
    }
}
