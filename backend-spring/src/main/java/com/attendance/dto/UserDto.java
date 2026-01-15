package com.attendance.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class UserDto {
    private String id;
    
    @Email
    private String email;
    
    @NotBlank
    private String fullName;
    
    @NotBlank
    private String role;
    
    private List<String> assignedProjects;
    
    private String status;
    
    private LocalDateTime createdAt;
}
