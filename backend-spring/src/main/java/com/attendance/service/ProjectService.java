package com.attendance.service;

import com.attendance.dto.ProjectCreateDto;
import com.attendance.dto.ProjectUpdateDto;
import com.attendance.entity.Project;
import com.attendance.repository.ProjectRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.UUID;

@Service
public class ProjectService {

    @Autowired
    private ProjectRepository projectRepository;

    @Autowired
    private EmployeeService employeeService;

    @Autowired
    private AttendanceService attendanceService;

    public Project createProject(ProjectCreateDto projectCreateDto, String createdBy) {
        Project project = Project.builder()
                .id(UUID.randomUUID().toString())
                .name(projectCreateDto.getName())
                .description(projectCreateDto.getDescription() != null ? projectCreateDto.getDescription() : "")
                .createdBy(createdBy)
                .status("active")
                .build();

        return projectRepository.save(project);
    }

    public Project getProjectById(String id) {
        return projectRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Project not found"));
    }

    public List<Project> getAllProjects() {
        return projectRepository.findAll();
    }

    public List<Project> getActiveProjects() {
        return projectRepository.findByStatus("active");
    }

    public Project updateProject(String id, ProjectUpdateDto projectUpdateDto) {
        Project project = getProjectById(id);

        if (projectUpdateDto.getName() != null) {
            project.setName(projectUpdateDto.getName());
        }
        if (projectUpdateDto.getDescription() != null) {
            project.setDescription(projectUpdateDto.getDescription());
        }
        if (projectUpdateDto.getStatus() != null) {
            project.setStatus(projectUpdateDto.getStatus());
        }

        return projectRepository.save(project);
    }

    public void deleteProject(String id) {
        // Delete related employees and attendance records
        employeeService.deleteByProjectId(id);
        attendanceService.deleteByProjectId(id);
        projectRepository.deleteById(id);
    }
}

