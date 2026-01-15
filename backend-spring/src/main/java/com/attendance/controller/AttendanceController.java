package com.attendance.controller;

import com.attendance.dto.AttendanceDto;
import com.attendance.dto.AttendanceSummaryDto;
import com.attendance.dto.AttendanceUpdateDto;
import com.attendance.entity.User;
import com.attendance.service.AttendanceService;
import com.attendance.service.UserService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/attendance")
public class AttendanceController {

    @Autowired
    private AttendanceService attendanceService;

    @Autowired
    private UserService userService;

    @GetMapping
    public ResponseEntity<List<AttendanceDto>> getAttendance(
            @RequestParam(required = false) String employeeId,
            @RequestParam(required = false) String projectId,
            @RequestParam(required = false) Integer month,
            @RequestParam(required = false) Integer year,
            Authentication authentication) {
        try {
            String userId = authentication.getName();
            User user = userService.getUserById(userId);
            List<String> assignedProjects = userService.getAssignedProjects(user.getAssignedProjects());

            // Check permissions for admin
            if ("admin".equals(user.getRole()) && projectId != null && !assignedProjects.contains(projectId)) {
                return ResponseEntity.status(HttpStatus.FORBIDDEN).build();
            }

            List<AttendanceDto> records = List.of();

            if (employeeId != null) {
                records = attendanceService.getAttendanceByEmployeeId(employeeId);
            } else if (projectId != null) {
                records = attendanceService.getAttendanceByProjectId(projectId);
            } else if (month != null && year != null) {
                records = attendanceService.getAttendanceByMonthAndYear(month, year);
            }

            // Filter by admin's assigned projects
            if ("admin".equals(user.getRole())) {
                records = records.stream()
                        .filter(r -> assignedProjects.contains(r.getProjectId()))
                        .toList();
            }

            return ResponseEntity.ok(records);
        } catch (RuntimeException e) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        }
    }

    @PostMapping
    public ResponseEntity<AttendanceDto> createOrUpdateAttendance(
            @RequestParam String employeeId,
            @RequestParam String projectId,
            @RequestParam Integer month,
            @RequestParam Integer year,
            @RequestBody AttendanceUpdateDto attendanceUpdateDto,
            Authentication authentication) {
        try {
            String userId = authentication.getName();
            User user = userService.getUserById(userId);
            List<String> assignedProjects = userService.getAssignedProjects(user.getAssignedProjects());

            // Check permissions
            if ("admin".equals(user.getRole()) && !assignedProjects.contains(projectId)) {
                return ResponseEntity.status(HttpStatus.FORBIDDEN).build();
            }

            AttendanceDto attendance = attendanceService.createOrUpdateAttendance(
                    employeeId, projectId, month, year, attendanceUpdateDto);

            return ResponseEntity.status(HttpStatus.CREATED).body(attendance);
        } catch (RuntimeException e) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST).build();
        }
    }

    @DeleteMapping("/{attendanceId}")
    public ResponseEntity<Void> deleteAttendance(@PathVariable String attendanceId) {
        try {
            attendanceService.deleteAttendance(attendanceId);
            return ResponseEntity.noContent().build();
        } catch (RuntimeException e) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).build();
        }
    }
}

