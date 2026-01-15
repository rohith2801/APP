package com.attendance.service;

import com.attendance.dto.AttendanceDto;
import com.attendance.dto.AttendanceUpdateDto;
import com.attendance.entity.Attendance;
import com.attendance.repository.AttendanceRepository;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

@Service
public class AttendanceService {

    @Autowired
    private AttendanceRepository attendanceRepository;

    private final ObjectMapper objectMapper = new ObjectMapper();

    public AttendanceDto createOrUpdateAttendance(String employeeId, String projectId, Integer month, Integer year, AttendanceUpdateDto attendanceUpdateDto) {
        Optional<Attendance> existing = attendanceRepository.findByEmployeeIdAndProjectIdAndMonthAndYear(
                employeeId, projectId, month, year);

        String recordsJson = "{}";
        try {
            recordsJson = objectMapper.writeValueAsString(attendanceUpdateDto.getRecords());
        } catch (JsonProcessingException e) {
            // Keep default empty object
        }

        Attendance attendance;
        if (existing.isPresent()) {
            attendance = existing.get();
            attendance.setRecords(recordsJson);
            attendance.setUpdatedAt(LocalDateTime.now());
        } else {
            attendance = Attendance.builder()
                    .id(UUID.randomUUID().toString())
                    .employeeId(employeeId)
                    .projectId(projectId)
                    .month(month)
                    .year(year)
                    .records(recordsJson)
                    .build();
        }

        Attendance saved = attendanceRepository.save(attendance);
        return convertToDto(saved);
    }

    public AttendanceDto getAttendanceById(String id) {
        Attendance attendance = attendanceRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Attendance record not found"));
        return convertToDto(attendance);
    }

    public List<AttendanceDto> getAttendanceByEmployeeId(String employeeId) {
        List<Attendance> records = attendanceRepository.findByEmployeeId(employeeId);
        return records.stream().map(this::convertToDto).toList();
    }

    public List<AttendanceDto> getAttendanceByProjectId(String projectId) {
        List<Attendance> records = attendanceRepository.findByProjectId(projectId);
        return records.stream().map(this::convertToDto).toList();
    }

    public List<AttendanceDto> getAttendanceByMonthAndYear(Integer month, Integer year) {
        List<Attendance> records = attendanceRepository.findByMonthAndYear(month, year);
        return records.stream().map(this::convertToDto).toList();
    }

    public void deleteAttendance(String id) {
        attendanceRepository.deleteById(id);
    }

    public void deleteByEmployeeId(String employeeId) {
        List<Attendance> records = attendanceRepository.findByEmployeeId(employeeId);
        for (Attendance record : records) {
            attendanceRepository.deleteById(record.getId());
        }
    }

    public void deleteByProjectId(String projectId) {
        List<Attendance> records = attendanceRepository.findByProjectId(projectId);
        for (Attendance record : records) {
            attendanceRepository.deleteById(record.getId());
        }
    }

    private AttendanceDto convertToDto(Attendance attendance) {
        Map<String, Map<String, String>> records = new java.util.HashMap<>();
        if (attendance.getRecords() != null) {
            try {
                records = objectMapper.readValue(attendance.getRecords(), new TypeReference<>() {});
            } catch (JsonProcessingException e) {
                // Keep empty map
            }
        }

        return AttendanceDto.builder()
                .id(attendance.getId())
                .employeeId(attendance.getEmployeeId())
                .projectId(attendance.getProjectId())
                .month(attendance.getMonth())
                .year(attendance.getYear())
                .records(records)
                .createdAt(attendance.getCreatedAt())
                .updatedAt(attendance.getUpdatedAt())
                .build();
    }
}

