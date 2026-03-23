package com.farm.management.service;

import com.farm.management.dto.EmployeeRequest;
import com.farm.management.dto.EmployeeResponse;
import com.farm.management.entity.Employee;
import com.farm.management.exception.ResourceNotFoundException;
import com.farm.management.repository.EmployeeRepository;
import java.util.List;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

@Slf4j
@Service
@RequiredArgsConstructor
public class EmployeeService {

    private final EmployeeRepository employeeRepository;

    public List<EmployeeResponse> getAll() {
        return employeeRepository.findAll().stream().map(this::toResponse).toList();
    }

    public EmployeeResponse getById(Long id) {
        Employee employee = employeeRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Employee not found: " + id));
        return toResponse(employee);
    }

    public EmployeeResponse create(EmployeeRequest request) {
        Employee employee = Employee.builder()
                .name(request.name())
            .externalId(request.externalId())
                .role(request.role())
                .faceEmbedding(request.faceEmbedding())
                .active(request.active())
                .build();
        Employee saved = employeeRepository.save(employee);
        log.info("Created employee with id={}", saved.getId());
        return toResponse(saved);
    }

    public EmployeeResponse update(Long id, EmployeeRequest request) {
        Employee employee = employeeRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Employee not found: " + id));

        employee.setName(request.name());
        employee.setExternalId(request.externalId());
        employee.setRole(request.role());
        employee.setFaceEmbedding(request.faceEmbedding());
        employee.setActive(request.active());

        Employee updated = employeeRepository.save(employee);
        log.info("Updated employee with id={}", updated.getId());
        return toResponse(updated);
    }

    public void delete(Long id) {
        if (!employeeRepository.existsById(id)) {
            throw new ResourceNotFoundException("Employee not found: " + id);
        }
        employeeRepository.deleteById(id);
        log.info("Deleted employee with id={}", id);
    }

    private EmployeeResponse toResponse(Employee employee) {
        return new EmployeeResponse(
                employee.getId(),
                employee.getName(),
                employee.getExternalId(),
                employee.getRole(),
                employee.getFaceEmbedding(),
                employee.getActive()
        );
    }
}
