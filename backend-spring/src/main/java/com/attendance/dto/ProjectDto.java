package com.attendance.dto;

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
public class ProjectDto {
    private String id;
    
    @NotBlank
    private String name;
    
    private String description;
    
    private String createdBy;
    
    private String status;
    
    private LocalDateTime createdAt;
}

