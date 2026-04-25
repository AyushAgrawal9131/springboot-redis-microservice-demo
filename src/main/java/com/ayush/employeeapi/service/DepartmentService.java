package com.ayush.employeeapi.service;

import com.ayush.employeeapi.dto.DepartmentRequest;
import com.ayush.employeeapi.dto.DepartmentResponse;
import com.ayush.employeeapi.exception.ResourceNotFoundException;
import com.ayush.employeeapi.model.Department;
import com.ayush.employeeapi.repository.DepartmentRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class DepartmentService {

    private final DepartmentRepository departmentRepository;

    @Cacheable(value = "departments", key = "'all'")
    public List<DepartmentResponse> getAllDepartments() {
        log.info("Fetching all departments from DB");
        return departmentRepository.findAll()
                .stream()
                .map(DepartmentResponse::from)
                .toList();
    }

    @Cacheable(value = "departments", key = "#id")
    public DepartmentResponse getDepartmentById(Long id) {
        log.info("Fetching department {} from DB", id);
        Department department = departmentRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Department", id));
        return DepartmentResponse.from(department);
    }

    @Transactional
    @CacheEvict(value = "departments", allEntries = true)
    public DepartmentResponse createDepartment(DepartmentRequest request) {
        if (departmentRepository.existsByCodeIgnoreCase(request.getCode())) {
            throw new IllegalArgumentException("Department with code '" + request.getCode() + "' already exists");
        }

        Department department = Department.builder()
                .name(request.getName())
                .code(request.getCode().toUpperCase())
                .description(request.getDescription())
                .build();

        Department saved = departmentRepository.save(department);
        log.info("Created department: {} ({})", saved.getName(), saved.getCode());
        return DepartmentResponse.from(saved);
    }

    @Transactional
    @CacheEvict(value = "departments", allEntries = true)
    public DepartmentResponse updateDepartment(Long id, DepartmentRequest request) {
        Department department = departmentRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Department", id));

        department.setName(request.getName());
        department.setDescription(request.getDescription());

        Department updated = departmentRepository.save(department);
        log.info("Updated department: {}", id);
        return DepartmentResponse.from(updated);
    }

    @Transactional
    @CacheEvict(value = "departments", allEntries = true)
    public void deleteDepartment(Long id) {
        if (!departmentRepository.existsById(id)) {
            throw new ResourceNotFoundException("Department", id);
        }
        departmentRepository.deleteById(id);
        log.info("Deleted department: {}", id);
    }
}
