package com.attendance.controller;

import com.attendance.dto.AttendanceSummaryDto;
import com.attendance.dto.AttendanceDto;
import com.attendance.dto.DashboardStatsDto;
import com.attendance.entity.User;
import com.attendance.repository.AttendanceRepository;
import com.attendance.repository.EmployeeRepository;
import com.attendance.repository.ProjectRepository;
import com.attendance.repository.UserRepository;
import com.attendance.service.UserService;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/dashboard")
public class DashboardController {

    @Autowired
    private ProjectRepository projectRepository;

    @Autowired
    private EmployeeRepository employeeRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private AttendanceRepository attendanceRepository;

    @Autowired
    private UserService userService;

    private final ObjectMapper objectMapper = new ObjectMapper();

    @GetMapping("/stats")
    public ResponseEntity<DashboardStatsDto> getDashboardStats(Authentication authentication) {
        try {
            String userId = authentication.getName();
            User user = userRepository.findById(userId)
                    .orElseThrow(() -> new RuntimeException("User not found"));

            int totalProjects;
            int totalEmployees;
            int totalAdmins = 0;
            List<String> assignedProjects = userService.getAssignedProjects(user.getAssignedProjects());

            LocalDate now = LocalDate.now();
            int currentMonth = now.getMonthValue();
            int currentYear = now.getYear();

            if ("super_admin".equals(user.getRole())) {
                totalProjects = (int) projectRepository.findByStatus("active").size();
                totalEmployees = (int) employeeRepository.findByStatus("active").size();
                totalAdmins = (int) userRepository.findByRole("admin").stream()
                        .filter(u -> "active".equals(u.getStatus()))
                        .count();
            } else {
                totalProjects = assignedProjects.size();
                totalEmployees = (int) employeeRepository.findAll().stream()
                        .filter(e -> assignedProjects.contains(e.getProjectId()) && "active".equals(e.getStatus()))
                        .count();
            }

            // Get attendance records for current month
            List<com.attendance.entity.Attendance> attendanceRecords = attendanceRepository.findByMonthAndYear(currentMonth, currentYear);

            // Filter by admin's projects if needed
            if ("admin".equals(user.getRole())) {
                attendanceRecords = attendanceRecords.stream()
                        .filter(a -> assignedProjects.contains(a.getProjectId()))
                        .toList();
            }

            // Calculate attendance summary
            AttendanceSummaryDto summary = calculateAttendanceSummary(attendanceRecords);

            DashboardStatsDto stats = DashboardStatsDto.builder()
                    .totalProjects(totalProjects)
                    .totalEmployees(totalEmployees)
                    .totalAdmins(totalAdmins)
                    .attendanceSummary(summary)
                    .build();

            return ResponseEntity.ok(stats);
        } catch (RuntimeException e) {
            return ResponseEntity.badRequest().build();
        }
    }

    private AttendanceSummaryDto calculateAttendanceSummary(List<com.attendance.entity.Attendance> attendanceRecords) {
        int present = 0;
        int absent = 0;
        int leave = 0;
        int holiday = 0;

        for (com.attendance.entity.Attendance record : attendanceRecords) {
            if (record.getRecords() != null) {
                try {
                    Map<String, Map<String, String>> records = objectMapper.readValue(
                            record.getRecords(), new TypeReference<>() {});

                    for (Map<String, String> dayData : records.values()) {
                        String status = dayData.getOrDefault("status", "");
                        switch (status) {
                            case "present":
                                present++;
                                break;
                            case "absent":
                                absent++;
                                break;
                            case "leave":
                                leave++;
                                break;
                            case "holiday":
                                holiday++;
                                break;
                        }
                    }
                } catch (Exception e) {
                    // Handle JSON parsing error
                }
            }
        }

        return AttendanceSummaryDto.builder()
                .present(present)
                .absent(absent)
                .leave(leave)
                .holiday(holiday)
                .build();
    }
}

