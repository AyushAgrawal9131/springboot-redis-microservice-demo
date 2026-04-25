package com.ayush.employeeapi.service;

import com.ayush.employeeapi.dto.EmployeeRequest;
import com.ayush.employeeapi.dto.EmployeeResponse;
import com.ayush.employeeapi.exception.ResourceNotFoundException;
import com.ayush.employeeapi.model.Department;
import com.ayush.employeeapi.model.Employee;
import com.ayush.employeeapi.model.EmployeeStatus;
import com.ayush.employeeapi.repository.DepartmentRepository;
import com.ayush.employeeapi.repository.EmployeeRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.cache.annotation.Caching;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class EmployeeService {

    private final EmployeeRepository employeeRepository;
    private final DepartmentRepository departmentRepository;

    @Cacheable(value = "employees", key = "'all'")
    public List<EmployeeResponse> getAllEmployees() {
        log.info("Fetching all employees from DB");
        return employeeRepository.findAll(Sort.by("firstName"))
                .stream()
                .map(EmployeeResponse::from)
                .toList();
    }

    @Cacheable(value = "employees", key = "#id")
    public EmployeeResponse getEmployeeById(Long id) {
        log.info("Fetching employee {} from DB", id);
        Employee employee = employeeRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Employee", id));
        return EmployeeResponse.from(employee);
    }

    @Cacheable(value = "employees", key = "'dept_' + #departmentId")
    public List<EmployeeResponse> getEmployeesByDepartment(Long departmentId) {
        log.info("Fetching employees for department {} from DB", departmentId);
        if (!departmentRepository.existsById(departmentId)) {
            throw new ResourceNotFoundException("Department", departmentId);
        }
        return employeeRepository.findByDepartmentId(departmentId)
                .stream()
                .map(EmployeeResponse::from)
                .toList();
    }

    public Page<EmployeeResponse> searchEmployees(String keyword, int page, int size) {
        Pageable pageable = PageRequest.of(page, size, Sort.by("firstName"));
        return employeeRepository.searchByKeyword(keyword, pageable)
                .map(EmployeeResponse::from);
    }

    @Transactional
    @CacheEvict(value = "employees", allEntries = true)
    public EmployeeResponse createEmployee(EmployeeRequest request) {
        if (employeeRepository.existsByEmailIgnoreCase(request.getEmail())) {
            throw new IllegalArgumentException("Employee with email '" + request.getEmail() + "' already exists");
        }

        Department department = departmentRepository.findById(request.getDepartmentId())
                .orElseThrow(() -> new ResourceNotFoundException("Department", request.getDepartmentId()));

        Employee employee = Employee.builder()
                .firstName(request.getFirstName())
                .lastName(request.getLastName())
                .email(request.getEmail().toLowerCase())
                .phoneNumber(request.getPhoneNumber())
                .designation(request.getDesignation())
                .department(department)
                .salary(request.getSalary())
                .joiningDate(request.getJoiningDate())
                .status(request.getStatus() != null ? request.getStatus() : EmployeeStatus.ACTIVE)
                .build();

        Employee saved = employeeRepository.save(employee);
        log.info("Created employee: {} {} (id={})", saved.getFirstName(), saved.getLastName(), saved.getId());
        return EmployeeResponse.from(saved);
    }

    @Transactional
    @CacheEvict(value = "employees", allEntries = true)
    public EmployeeResponse updateEmployee(Long id, EmployeeRequest request) {
        Employee employee = employeeRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Employee", id));

        // Email change — check uniqueness against other records
        if (!employee.getEmail().equalsIgnoreCase(request.getEmail())
                && employeeRepository.existsByEmailIgnoreCase(request.getEmail())) {
            throw new IllegalArgumentException("Email '" + request.getEmail() + "' is already in use");
        }

        Department department = departmentRepository.findById(request.getDepartmentId())
                .orElseThrow(() -> new ResourceNotFoundException("Department", request.getDepartmentId()));

        employee.setFirstName(request.getFirstName());
        employee.setLastName(request.getLastName());
        employee.setEmail(request.getEmail().toLowerCase());
        employee.setPhoneNumber(request.getPhoneNumber());
        employee.setDesignation(request.getDesignation());
        employee.setDepartment(department);
        employee.setSalary(request.getSalary());
        employee.setJoiningDate(request.getJoiningDate());
        employee.setStatus(request.getStatus());

        Employee updated = employeeRepository.save(employee);
        log.info("Updated employee: {}", id);
        return EmployeeResponse.from(updated);
    }

    @Transactional
    @CacheEvict(value = "employees", allEntries = true)
    public EmployeeResponse terminateEmployee(Long id) {
        Employee employee = employeeRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Employee", id));

        employee.setStatus(EmployeeStatus.TERMINATED);
        Employee updated = employeeRepository.save(employee);
        log.info("Terminated employee: {}", id);
        return EmployeeResponse.from(updated);
    }

    @Transactional
    @CacheEvict(value = "employees", allEntries = true)
    public void deleteEmployee(Long id) {
        if (!employeeRepository.existsById(id)) {
            throw new ResourceNotFoundException("Employee", id);
        }
        employeeRepository.deleteById(id);
        log.info("Deleted employee: {}", id);
    }
}
