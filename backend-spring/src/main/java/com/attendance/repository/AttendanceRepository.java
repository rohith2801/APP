package com.attendance.repository;

import com.attendance.entity.Attendance;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface AttendanceRepository extends JpaRepository<Attendance, String> {
    List<Attendance> findByProjectId(String projectId);
    List<Attendance> findByEmployeeId(String employeeId);
    List<Attendance> findByMonthAndYear(Integer month, Integer year);
    Optional<Attendance> findByEmployeeIdAndProjectIdAndMonthAndYear(
            String employeeId, String projectId, Integer month, Integer year);
}

