package com.attendance.dto;

import lombok.Data;

@Data
public class EmployeeUpdateDto {
    private String name;
    private String email;
    private String phone;
    private String department;
    private String position;
    private String status;
}
