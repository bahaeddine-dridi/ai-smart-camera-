package com.farm.management.service;

import com.farm.management.dto.CameraRequest;
import com.farm.management.dto.CameraResponse;
import com.farm.management.entity.Camera;
import com.farm.management.exception.ResourceNotFoundException;
import com.farm.management.repository.CameraRepository;
import java.util.List;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

@Slf4j
@Service
@RequiredArgsConstructor
public class CameraService {

    private final CameraRepository cameraRepository;

    public List<CameraResponse> getAll() {
        return cameraRepository.findAll().stream().map(this::toResponse).toList();
    }

    public CameraResponse create(CameraRequest request) {
        Camera camera = Camera.builder()
                .type(request.type())
                .location(request.location())
                .build();
        Camera saved = cameraRepository.save(camera);
        log.info("Created camera with id={}", saved.getId());
        return toResponse(saved);
    }

    public CameraResponse update(Long id, CameraRequest request) {
        Camera camera = cameraRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Camera not found: " + id));
        camera.setType(request.type());
        camera.setLocation(request.location());
        Camera updated = cameraRepository.save(camera);
        log.info("Updated camera id={}", updated.getId());
        return toResponse(updated);
    }

    public void delete(Long id) {
        if (!cameraRepository.existsById(id)) {
            throw new ResourceNotFoundException("Camera not found: " + id);
        }
        cameraRepository.deleteById(id);
        log.info("Deleted camera id={}", id);
    }

    public long countAll() {
        return cameraRepository.count();
    }

    private CameraResponse toResponse(Camera camera) {
        return new CameraResponse(camera.getId(), camera.getType(), camera.getLocation());
    }
}
