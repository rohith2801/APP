package com.attendance.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class EmployeeDto {
    private String id;

    @NotBlank
    private String projectId;

    @NotBlank
    private String name;

    @Email
    @NotBlank
    private String email;

    private String phone;

    private String department;

    private String position;

    private String status;

    private LocalDateTime createdAt;
}

