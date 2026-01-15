package com.attendance.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.Map;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class AttendanceDto {
    private String id;
    private String employeeId;
    private String projectId;
    private Integer month;
    private Integer year;
    private Map<String, Map<String, String>> records;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}

