package com.attendance.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import lombok.Data;

import java.util.List;

@Data
public class UserCreateDto {
    @Email
    @NotBlank
    private String email;
    
    @NotBlank
    private String fullName;
    
    @NotBlank
    private String password;
    
    @NotBlank
    private String role;
    
    private List<String> assignedProjects = List.of();
}
