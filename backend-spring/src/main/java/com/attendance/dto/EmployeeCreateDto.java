package com.attendance.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class EmployeeCreateDto {
    @NotBlank
    private String projectId;

    @NotBlank
    private String name;

    @Email
    @NotBlank
    private String email;

    private String phone = "";
    private String department = "";
    private String position = "";
}
