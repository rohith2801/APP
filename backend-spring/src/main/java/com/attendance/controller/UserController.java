package com.attendance.controller;

import com.attendance.dto.UserCreateDto;
import com.attendance.dto.UserDto;
import com.attendance.dto.UserUpdateDto;
import com.attendance.entity.User;
import com.attendance.service.UserService;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/users")
public class UserController {

    @Autowired
    private UserService userService;

    private final ObjectMapper objectMapper = new ObjectMapper();

    @GetMapping
    @PreAuthorize("hasRole('SUPER_ADMIN')")
    public ResponseEntity<List<UserDto>> getAllUsers() {
        List<User> users = userService.getAllUsers();
        List<UserDto> userDtos = users.stream().map(this::convertToDto).toList();
        return ResponseEntity.ok(userDtos);
    }

    @PostMapping
    @PreAuthorize("hasRole('SUPER_ADMIN')")
    public ResponseEntity<UserDto> createUser(@RequestBody UserCreateDto userCreateDto) {
        try {
            User user = userService.createUser(userCreateDto);
            return ResponseEntity.status(HttpStatus.CREATED).body(convertToDto(user));
        } catch (RuntimeException e) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST).build();
        }
    }

    @PutMapping("/{userId}")
    @PreAuthorize("hasRole('SUPER_ADMIN')")
    public ResponseEntity<UserDto> updateUser(@PathVariable String userId, @RequestBody UserUpdateDto userUpdateDto) {
        try {
            User user = userService.updateUser(userId, userUpdateDto);
            return ResponseEntity.ok(convertToDto(user));
        } catch (RuntimeException e) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).build();
        }
    }

    @DeleteMapping("/{userId}")
    @PreAuthorize("hasRole('SUPER_ADMIN')")
    public ResponseEntity<Map<String, String>> deleteUser(@PathVariable String userId) {
        try {
            userService.deleteUser(userId);
            return ResponseEntity.ok(Map.of("message", "User deleted successfully"));
        } catch (RuntimeException e) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).build();
        }
    }

    private UserDto convertToDto(User user) {
        List<String> assignedProjects = List.of();
        if (user.getAssignedProjects() != null) {
            try {
                assignedProjects = objectMapper.readValue(user.getAssignedProjects(), new TypeReference<>() {});
            } catch (Exception e) {
                // Keep empty list
            }
        }

        return UserDto.builder()
                .id(user.getId())
                .email(user.getEmail())
                .fullName(user.getFullName())
                .role(user.getRole())
                .assignedProjects(assignedProjects)
                .status(user.getStatus())
                .createdAt(user.getCreatedAt())
                .build();
    }
}

