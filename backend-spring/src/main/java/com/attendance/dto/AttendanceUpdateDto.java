package com.attendance.dto;

import lombok.Data;

import java.util.Map;

@Data
public class AttendanceUpdateDto {
    private Map<String, Map<String, String>> records;
}
