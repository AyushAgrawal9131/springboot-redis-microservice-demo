package com.ayush.employeeapi.dto;

import com.ayush.employeeapi.model.Department;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;
import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class DepartmentResponse implements Serializable {

    private Long id;
    private String name;
    private String code;
    private String description;
    private LocalDateTime createdAt;

    public static DepartmentResponse from(Department department) {
        return DepartmentResponse.builder()
                .id(department.getId())
                .name(department.getName())
                .code(department.getCode().toUpperCase())
                .description(department.getDescription())
                .createdAt(department.getCreatedAt())
                .build();
    }
}
