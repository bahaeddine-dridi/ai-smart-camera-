package com.farm.management.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public record EmployeeRequest(
        @NotBlank String name,
        @NotBlank String externalId,
        @NotBlank String role,
        String faceEmbedding,
        @NotNull Boolean active
) {
}
