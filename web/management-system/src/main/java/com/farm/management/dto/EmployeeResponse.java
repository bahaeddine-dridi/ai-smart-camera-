package com.farm.management.dto;

public record EmployeeResponse(
        Long id,
        String name,
        String externalId,
        String role,
        String faceEmbedding,
        Boolean active
) {
}
