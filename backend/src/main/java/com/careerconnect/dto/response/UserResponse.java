package com.careerconnect.dto.response;

import com.careerconnect.enums.Role;
import com.careerconnect.enums.VerificationStatus;

import java.time.Instant;
import java.util.UUID;

public record UserResponse(
        UUID id,
        String email,
        String fullName,
        Role role,
        boolean enabled,
        boolean emailVerified,
        boolean suspended,
        UUID profileId,
        UUID companyId,
        String companyName,
        VerificationStatus recruiterVerificationStatus,
        Instant lastLoginAt,
        Instant createdAt
) {}
