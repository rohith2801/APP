package com.attendance.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class DashboardStatsDto {
    private Integer totalProjects;
    private Integer totalEmployees;
    private Integer totalAdmins;
    private AttendanceSummaryDto attendanceSummary;
}
