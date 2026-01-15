package com.attendance.service;

import com.attendance.dto.EmployeeCreateDto;
import com.attendance.dto.EmployeeUpdateDto;
import com.attendance.entity.Employee;
import com.attendance.repository.EmployeeRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.UUID;

@Service
public class EmployeeService {

    @Autowired
    private EmployeeRepository employeeRepository;

    @Autowired
    private AttendanceService attendanceService;

    public Employee createEmployee(EmployeeCreateDto employeeCreateDto) {
        Employee employee = Employee.builder()
                .id(UUID.randomUUID().toString())
                .projectId(employeeCreateDto.getProjectId())
                .name(employeeCreateDto.getName())
                .email(employeeCreateDto.getEmail())
                .phone(employeeCreateDto.getPhone() != null ? employeeCreateDto.getPhone() : "")
                .department(employeeCreateDto.getDepartment() != null ? employeeCreateDto.getDepartment() : "")
                .position(employeeCreateDto.getPosition() != null ? employeeCreateDto.getPosition() : "")
                .status("active")
                .build();

        return employeeRepository.save(employee);
    }

    public Employee getEmployeeById(String id) {
        return employeeRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Employee not found"));
    }

    public List<Employee> getAllEmployees() {
        return employeeRepository.findAll();
    }

    public List<Employee> getEmployeesByProjectId(String projectId) {
        return employeeRepository.findByProjectId(projectId);
    }

    public Employee updateEmployee(String id, EmployeeUpdateDto employeeUpdateDto) {
        Employee employee = getEmployeeById(id);

        if (employeeUpdateDto.getName() != null) {
            employee.setName(employeeUpdateDto.getName());
        }
        if (employeeUpdateDto.getEmail() != null) {
            employee.setEmail(employeeUpdateDto.getEmail());
        }
        if (employeeUpdateDto.getPhone() != null) {
            employee.setPhone(employeeUpdateDto.getPhone());
        }
        if (employeeUpdateDto.getDepartment() != null) {
            employee.setDepartment(employeeUpdateDto.getDepartment());
        }
        if (employeeUpdateDto.getPosition() != null) {
            employee.setPosition(employeeUpdateDto.getPosition());
        }
        if (employeeUpdateDto.getStatus() != null) {
            employee.setStatus(employeeUpdateDto.getStatus());
        }

        return employeeRepository.save(employee);
    }

    public void deleteEmployee(String id) {
        // Delete related attendance records
        attendanceService.deleteByEmployeeId(id);
        employeeRepository.deleteById(id);
    }

    public void deleteByProjectId(String projectId) {
        List<Employee> employees = employeeRepository.findByProjectId(projectId);
        for (Employee employee : employees) {
            deleteEmployee(employee.getId());
        }
    }
}

