package com.farm.management.dto;

import com.farm.management.entity.enums.CameraType;

public record CameraResponse(
        Long id,
        CameraType type,
        String location
) {
}
