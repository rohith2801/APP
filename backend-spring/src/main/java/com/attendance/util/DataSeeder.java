package com.attendance.util;

import com.attendance.entity.Attendance;
import com.attendance.entity.Employee;
import com.attendance.entity.Project;
import com.attendance.entity.User;
import com.attendance.repository.AttendanceRepository;
import com.attendance.repository.EmployeeRepository;
import com.attendance.repository.ProjectRepository;
import com.attendance.repository.UserRepository;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Configuration
public class DataSeeder {

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Bean
    public CommandLineRunner seedDatabase(
            UserRepository userRepository,
            ProjectRepository projectRepository,
            EmployeeRepository employeeRepository,
            AttendanceRepository attendanceRepository) {

        return args -> {
            // Only seed if database is empty
            if (userRepository.count() > 0) {
                System.out.println("Database already seeded, skipping...");
                return;
            }

            System.out.println("Seeding database...");

            // Create users
            String superAdminId = UUID.randomUUID().toString();
            String adminId = UUID.randomUUID().toString();

            User superAdmin = User.builder()
                    .id(superAdminId)
                    .email("superadmin@test.com")
                    .fullName("Super Admin")
                    .password(passwordEncoder.encode("password123"))
                    .role("super_admin")
                    .assignedProjects("[]")
                    .status("active")
                    .build();

            User admin = User.builder()
                    .id(adminId)
                    .email("admin@test.com")
                    .fullName("John Admin")
                    .password(passwordEncoder.encode("password123"))
                    .role("admin")
                    .assignedProjects("[]")
                    .status("active")
                    .build();

            userRepository.saveAll(List.of(superAdmin, admin));
            System.out.println("Created 2 users");

            // Create projects
            String project1Id = UUID.randomUUID().toString();
            String project2Id = UUID.randomUUID().toString();
            String project3Id = UUID.randomUUID().toString();

            Project project1 = Project.builder()
                    .id(project1Id)
                    .name("Website Redesign")
                    .description("Complete redesign of company website with modern UI/UX")
                    .createdBy(superAdminId)
                    .status("active")
                    .build();

            Project project2 = Project.builder()
                    .id(project2Id)
                    .name("Mobile App Development")
                    .description("Native mobile app for iOS and Android platforms")
                    .createdBy(superAdminId)
                    .status("active")
                    .build();

            Project project3 = Project.builder()
                    .id(project3Id)
                    .name("Data Analytics Platform")
                    .description("Business intelligence and analytics dashboard")
                    .createdBy(superAdminId)
                    .status("active")
                    .build();

            projectRepository.saveAll(List.of(project1, project2, project3));
            System.out.println("Created 3 projects");

            // Update admin with assigned projects
            ObjectMapper mapper = new ObjectMapper();
            try {
                admin.setAssignedProjects(mapper.writeValueAsString(List.of(project1Id, project2Id)));
                userRepository.save(admin);
            } catch (Exception e) {
                System.out.println("Error setting assigned projects: " + e.getMessage());
            }

            // Create employees
            List<Employee> employees = List.of(
                    Employee.builder()
                            .id(UUID.randomUUID().toString())
                            .projectId(project1Id)
                            .name("Sarah Johnson")
                            .email("sarah.johnson@example.com")
                            .phone("+1-555-0101")
                            .department("Design")
                            .position("UI/UX Designer")
                            .status("active")
                            .build(),
                    Employee.builder()
                            .id(UUID.randomUUID().toString())
                            .projectId(project1Id)
                            .name("Michael Chen")
                            .email("michael.chen@example.com")
                            .phone("+1-555-0102")
                            .department("Development")
                            .position("Frontend Developer")
                            .status("active")
                            .build(),
                    Employee.builder()
                            .id(UUID.randomUUID().toString())
                            .projectId(project1Id)
                            .name("Emily Davis")
                            .email("emily.davis@example.com")
                            .phone("+1-555-0103")
                            .department("Development")
                            .position("Backend Developer")
                            .status("active")
                            .build(),
                    Employee.builder()
                            .id(UUID.randomUUID().toString())
                            .projectId(project2Id)
                            .name("David Martinez")
                            .email("david.martinez@example.com")
                            .phone("+1-555-0104")
                            .department("Development")
                            .position("Mobile Developer")
                            .status("active")
                            .build(),
                    Employee.builder()
                            .id(UUID.randomUUID().toString())
                            .projectId(project2Id)
                            .name("Lisa Anderson")
                            .email("lisa.anderson@example.com")
                            .phone("+1-555-0105")
                            .department("QA")
                            .position("QA Engineer")
                            .status("active")
                            .build(),
                    Employee.builder()
                            .id(UUID.randomUUID().toString())
                            .projectId(project3Id)
                            .name("Robert Taylor")
                            .email("robert.taylor@example.com")
                            .phone("+1-555-0106")
                            .department("Data Science")
                            .position("Data Analyst")
                            .status("active")
                            .build(),
                    Employee.builder()
                            .id(UUID.randomUUID().toString())
                            .projectId(project3Id)
                            .name("Jennifer Wilson")
                            .email("jennifer.wilson@example.com")
                            .phone("+1-555-0107")
                            .department("Development")
                            .position("Full Stack Developer")
                            .status("active")
                            .build()
            );

            employeeRepository.saveAll(employees);
            System.out.println("Created 7 employees");

            // Create sample attendance records
            LocalDateTime now = LocalDateTime.now();
            int currentMonth = now.getMonthValue();
            int currentYear = now.getYear();

            Map<String, Map<String, String>> sampleRecords = new HashMap<>();
            for (int day = 1; day <= 15; day++) {
                String dayStr = String.format("%02d", day);
                String status = day % 3 != 0 ? "present" : (day % 5 == 0 ? "leave" : "present");
                Map<String, String> dayData = Map.of("status", status, "notes", "");
                sampleRecords.put(dayStr, dayData);
            }

            ObjectMapper objectMapper = new ObjectMapper();
            List<Attendance> attendanceList = employees.stream()
                    .limit(5)
                    .map(emp -> {
                        try {
                            return Attendance.builder()
                                    .id(UUID.randomUUID().toString())
                                    .employeeId(emp.getId())
                                    .projectId(emp.getProjectId())
                                    .month(currentMonth)
                                    .year(currentYear)
                                    .records(objectMapper.writeValueAsString(sampleRecords))
                                    .build();
                        } catch (Exception e) {
                            return null;
                        }
                    })
                    .filter(a -> a != null)
                    .toList();

            attendanceRepository.saveAll(attendanceList);
            System.out.println("Created 5 attendance records");

            System.out.println("\nDatabase seeded successfully!");
            System.out.println("\nLogin credentials:");
            System.out.println("Super Admin: superadmin@test.com / password123");
            System.out.println("Admin: admin@test.com / password123");
        };
    }
}

