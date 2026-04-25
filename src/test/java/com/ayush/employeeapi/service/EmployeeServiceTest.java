package com.ayush.employeeapi.service;

import com.ayush.employeeapi.dto.EmployeeRequest;
import com.ayush.employeeapi.dto.EmployeeResponse;
import com.ayush.employeeapi.exception.ResourceNotFoundException;
import com.ayush.employeeapi.model.Department;
import com.ayush.employeeapi.model.Employee;
import com.ayush.employeeapi.model.EmployeeStatus;
import com.ayush.employeeapi.repository.DepartmentRepository;
import com.ayush.employeeapi.repository.EmployeeRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Sort;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class EmployeeServiceTest {

    @Mock
    private EmployeeRepository employeeRepository;

    @Mock
    private DepartmentRepository departmentRepository;

    @InjectMocks
    private EmployeeService employeeService;

    private Department department;
    private Employee employee;

    @BeforeEach
    void setUp() {
        department = Department.builder()
                .id(1L)
                .name("Engineering")
                .code("ENG")
                .build();

        employee = Employee.builder()
                .id(1L)
                .firstName("Ayush")
                .lastName("Agrawal")
                .email("ayush@example.com")
                .designation("Software Engineer")
                .department(department)
                .salary(new BigDecimal("80000.00"))
                .joiningDate(LocalDate.of(2023, 1, 15))
                .status(EmployeeStatus.ACTIVE)
                .build();
    }

    @Test
    @DisplayName("Should return all employees")
    void getAllEmployees_shouldReturnList() {
        when(employeeRepository.findAll(any(Sort.class))).thenReturn(List.of(employee));

        List<EmployeeResponse> result = employeeService.getAllEmployees();

        assertThat(result).hasSize(1);
        assertThat(result.get(0).getEmail()).isEqualTo("ayush@example.com");
        verify(employeeRepository, times(1)).findAll(any(Sort.class));
    }

    @Test
    @DisplayName("Should return employee by ID")
    void getEmployeeById_shouldReturnEmployee() {
        when(employeeRepository.findById(1L)).thenReturn(Optional.of(employee));

        EmployeeResponse result = employeeService.getEmployeeById(1L);

        assertThat(result.getId()).isEqualTo(1L);
        assertThat(result.getFirstName()).isEqualTo("Ayush");
    }

    @Test
    @DisplayName("Should throw exception when employee not found")
    void getEmployeeById_shouldThrowWhenNotFound() {
        when(employeeRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> employeeService.getEmployeeById(99L))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessageContaining("99");
    }

    @Test
    @DisplayName("Should create employee successfully")
    void createEmployee_shouldCreateAndReturn() {
        EmployeeRequest request = new EmployeeRequest();
        request.setFirstName("Rahul");
        request.setLastName("Sharma");
        request.setEmail("rahul@example.com");
        request.setDesignation("Backend Developer");
        request.setDepartmentId(1L);
        request.setSalary(new BigDecimal("75000.00"));
        request.setJoiningDate(LocalDate.now());

        Employee savedEmployee = Employee.builder()
                .id(2L)
                .firstName("Rahul")
                .lastName("Sharma")
                .email("rahul@example.com")
                .designation("Backend Developer")
                .department(department)
                .salary(new BigDecimal("75000.00"))
                .joiningDate(LocalDate.now())
                .status(EmployeeStatus.ACTIVE)
                .build();

        when(employeeRepository.existsByEmailIgnoreCase("rahul@example.com")).thenReturn(false);
        when(departmentRepository.findById(1L)).thenReturn(Optional.of(department));
        when(employeeRepository.save(any(Employee.class))).thenReturn(savedEmployee);

        EmployeeResponse result = employeeService.createEmployee(request);

        assertThat(result.getId()).isEqualTo(2L);
        assertThat(result.getFirstName()).isEqualTo("Rahul");
        verify(employeeRepository).save(any(Employee.class));
    }

    @Test
    @DisplayName("Should throw exception when email already exists")
    void createEmployee_shouldThrowWhenEmailDuplicate() {
        EmployeeRequest request = new EmployeeRequest();
        request.setEmail("ayush@example.com");
        request.setDepartmentId(1L);
        request.setSalary(new BigDecimal("70000"));
        request.setJoiningDate(LocalDate.now());

        when(employeeRepository.existsByEmailIgnoreCase("ayush@example.com")).thenReturn(true);

        assertThatThrownBy(() -> employeeService.createEmployee(request))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("already exists");

        verify(employeeRepository, never()).save(any());
    }

    @Test
    @DisplayName("Should terminate employee")
    void terminateEmployee_shouldUpdateStatus() {
        when(employeeRepository.findById(1L)).thenReturn(Optional.of(employee));
        when(employeeRepository.save(any(Employee.class))).thenReturn(employee);

        EmployeeResponse result = employeeService.terminateEmployee(1L);

        verify(employeeRepository).save(argThat(e -> e.getStatus() == EmployeeStatus.TERMINATED));
    }

    @Test
    @DisplayName("Should delete employee")
    void deleteEmployee_shouldDelete() {
        when(employeeRepository.existsById(1L)).thenReturn(true);

        employeeService.deleteEmployee(1L);

        verify(employeeRepository).deleteById(1L);
    }
}
