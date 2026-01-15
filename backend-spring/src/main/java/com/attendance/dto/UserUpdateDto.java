package com.attendance.dto;

import lombok.Data;

import java.util.List;

@Data
public class UserUpdateDto {
    private String fullName;
    private String role;
    private List<String> assignedProjects;
    private String status;
}