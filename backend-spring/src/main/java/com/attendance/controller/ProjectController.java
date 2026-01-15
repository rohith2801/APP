package com.attendance.controller;

import com.attendance.dto.ProjectCreateDto;
import com.attendance.dto.ProjectDto;
import com.attendance.dto.ProjectUpdateDto;
import com.attendance.entity.Project;
import com.attendance.entity.User;
import com.attendance.service.ProjectService;
import com.attendance.service.UserService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/projects")
public class ProjectController {

    @Autowired
    private ProjectService projectService;

    @Autowired
    private UserService userService;

    @GetMapping
    public ResponseEntity<List<ProjectDto>> getProjects(Authentication authentication) {
        try {
            String userId = authentication.getName();
            User user = userService.getUserById(userId);

            List<Project> projects;
            if ("super_admin".equals(user.getRole())) {
                projects = projectService.getAllProjects();
            } else {
                // Admin can only see assigned projects
                List<String> assignedProjects = userService.getAssignedProjects(user.getAssignedProjects());
                projects = projectService.getAllProjects().stream()
                        .filter(p -> assignedProjects.contains(p.getId()))
                        .toList();
            }

            List<ProjectDto> projectDtos = projects.stream().map(this::convertToDto).toList();
            return ResponseEntity.ok(projectDtos);
        } catch (RuntimeException e) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        }
    }

    @PostMapping
    @PreAuthorize("hasRole('SUPER_ADMIN')")
    public ResponseEntity<ProjectDto> createProject(@RequestBody ProjectCreateDto projectCreateDto, Authentication authentication) {
        try {
            String userId = authentication.getName();
            Project project = projectService.createProject(projectCreateDto, userId);
            return ResponseEntity.status(HttpStatus.CREATED).body(convertToDto(project));
        } catch (RuntimeException e) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST).build();
        }
    }

    @PutMapping("/{projectId}")
    @PreAuthorize("hasRole('SUPER_ADMIN')")
    public ResponseEntity<ProjectDto> updateProject(@PathVariable String projectId, @RequestBody ProjectUpdateDto projectUpdateDto) {
        try {
            Project project = projectService.updateProject(projectId, projectUpdateDto);
            return ResponseEntity.ok(convertToDto(project));
        } catch (RuntimeException e) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).build();
        }
    }

    @DeleteMapping("/{projectId}")
    @PreAuthorize("hasRole('SUPER_ADMIN')")
    public ResponseEntity<Map<String, String>> deleteProject(@PathVariable String projectId) {
        try {
            projectService.deleteProject(projectId);
            return ResponseEntity.ok(Map.of("message", "Project deleted successfully"));
        } catch (RuntimeException e) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).build();
        }
    }

    private ProjectDto convertToDto(Project project) {
        return ProjectDto.builder()
                .id(project.getId())
                .name(project.getName())
                .description(project.getDescription())
                .createdBy(project.getCreatedBy())
                .status(project.getStatus())
                .createdAt(project.getCreatedAt())
                .build();
    }
}

