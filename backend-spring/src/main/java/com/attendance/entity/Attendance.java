package com.attendance.entity;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.time.LocalDateTime;

@Entity
@Table(name = "attendance", indexes = {
        @Index(name = "idx_employee", columnList = "employeeId"),
        @Index(name = "idx_project", columnList = "projectId"),
        @Index(name = "idx_month_year", columnList = "month, year"),
        @Index(name = "idx_unique_attendance", columnList = "employeeId, projectId, month, year", unique = true)
})
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Attendance {
    
    @Id
    private String id;
    
    @Column(nullable = false)
    private String employeeId;
    
    @Column(nullable = false)
    private String projectId;
    
    @Column(nullable = false)
    private Integer month; // 1-12
    
    @Column(nullable = false)
    private Integer year;
    
    @Column(columnDefinition = "JSON")
    private String records; // JSON object with attendance records
    
    @CreationTimestamp
    @Column(nullable = false, updatable = false)
    private LocalDateTime createdAt;
    
    @UpdateTimestamp
    @Column(nullable = false)
    private LocalDateTime updatedAt;
}

