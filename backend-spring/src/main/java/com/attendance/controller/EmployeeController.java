package com.attendance.controller;

import com.attendance.dto.EmployeeCreateDto;
import com.attendance.dto.EmployeeDto;
import com.attendance.dto.EmployeeUpdateDto;
import com.attendance.entity.Employee;
import com.attendance.entity.User;
import com.attendance.service.EmployeeService;
import com.attendance.service.ProjectService;
import com.attendance.service.UserService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/employees")
public class EmployeeController {

    @Autowired
    private EmployeeService employeeService;

    @Autowired
    private ProjectService projectService;

    @Autowired
    private UserService userService;

    @GetMapping
    public ResponseEntity<List<EmployeeDto>> getEmployees(
            @RequestParam(required = false) String projectId,
            Authentication authentication) {
        try {
            String userId = authentication.getName();
            User user = userService.getUserById(userId);

            List<Employee> employees;
            List<String> assignedProjects = userService.getAssignedProjects(user.getAssignedProjects());

            if ("super_admin".equals(user.getRole())) {
                if (projectId != null) {
                    employees = employeeService.getEmployeesByProjectId(projectId);
                } else {
                    employees = employeeService.getAllEmployees();
                }
            } else {
                // Admin can only see employees from assigned projects
                if (projectId != null && !assignedProjects.contains(projectId)) {
                    return ResponseEntity.status(HttpStatus.FORBIDDEN).build();
                }

                if (projectId != null) {
                    employees = employeeService.getEmployeesByProjectId(projectId);
                } else {
                    List<Employee> allEmployees = employeeService.getAllEmployees();
                    employees = allEmployees.stream()
                            .filter(e -> assignedProjects.contains(e.getProjectId()))
                            .toList();
                }
            }

            List<EmployeeDto> employeeDtos = employees.stream().map(this::convertToDto).toList();
            return ResponseEntity.ok(employeeDtos);
        } catch (RuntimeException e) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        }
    }

    @PostMapping
    public ResponseEntity<EmployeeDto> createEmployee(@RequestBody EmployeeCreateDto employeeCreateDto, Authentication authentication) {
        try {
            String userId = authentication.getName();
            User user = userService.getUserById(userId);

            // Check if project exists
            projectService.getProjectById(employeeCreateDto.getProjectId());

            // Check permissions
            if ("admin".equals(user.getRole())) {
                List<String> assignedProjects = userService.getAssignedProjects(user.getAssignedProjects());
                if (!assignedProjects.contains(employeeCreateDto.getProjectId())) {
                    return ResponseEntity.status(HttpStatus.FORBIDDEN).build();
                }
            }

            Employee employee = employeeService.createEmployee(employeeCreateDto);
            return ResponseEntity.status(HttpStatus.CREATED).body(convertToDto(employee));
        } catch (RuntimeException e) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST).build();
        }
    }

    @PutMapping("/{employeeId}")
    public ResponseEntity<EmployeeDto> updateEmployee(
            @PathVariable String employeeId,
            @RequestBody EmployeeUpdateDto employeeUpdateDto,
            Authentication authentication) {
        try {
            String userId = authentication.getName();
            User user = userService.getUserById(userId);

            Employee employee = employeeService.getEmployeeById(employeeId);

            // Check permissions
            if ("admin".equals(user.getRole())) {
                List<String> assignedProjects = userService.getAssignedProjects(user.getAssignedProjects());
                if (!assignedProjects.contains(employee.getProjectId())) {
                    return ResponseEntity.status(HttpStatus.FORBIDDEN).build();
                }
            }

            Employee updated = employeeService.updateEmployee(employeeId, employeeUpdateDto);
            return ResponseEntity.ok(convertToDto(updated));
        } catch (RuntimeException e) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).build();
        }
    }

    @DeleteMapping("/{employeeId}")
    public ResponseEntity<Map<String, String>> deleteEmployee(
            @PathVariable String employeeId,
            Authentication authentication) {
        try {
            String userId = authentication.getName();
            User user = userService.getUserById(userId);

            Employee employee = employeeService.getEmployeeById(employeeId);

            // Check permissions
            if ("admin".equals(user.getRole())) {
                List<String> assignedProjects = userService.getAssignedProjects(user.getAssignedProjects());
                if (!assignedProjects.contains(employee.getProjectId())) {
                    return ResponseEntity.status(HttpStatus.FORBIDDEN).build();
                }
            }

            employeeService.deleteEmployee(employeeId);
            return ResponseEntity.ok(Map.of("message", "Employee deleted successfully"));
        } catch (RuntimeException e) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).build();
        }
    }

    private EmployeeDto convertToDto(Employee employee) {
        return EmployeeDto.builder()
                .id(employee.getId())
                .projectId(employee.getProjectId())
                .name(employee.getName())
                .email(employee.getEmail())
                .phone(employee.getPhone())
                .department(employee.getDepartment())
                .position(employee.getPosition())
                .status(employee.getStatus())
                .createdAt(employee.getCreatedAt())
                .build();
    }
}

