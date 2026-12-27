package com.careerconnect.dto.request;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record RegisterRecruiterRequest(
        @NotBlank(message = "Full name is required")
        @Size(min = 2, max = 150, message = "Full name must be between 2 and 150 characters")
        String fullName,

        @NotBlank(message = "Email is required")
        @Email(message = "Please provide a valid email address")
        @Size(max = 255)
        String email,

        @NotBlank(message = "Password is required")
        @Size(min = 8, max = 72, message = "Password must be between 8 and 72 characters")
        String password,

        @NotBlank(message = "Company name is required")
        @Size(min = 2, max = 180, message = "Company name must be between 2 and 180 characters")
        String companyName,

        @Size(max = 100)
        String industry,

        @Size(max = 255)
        String companyWebsite,

        @Size(max = 120)
        String designation
) {}
