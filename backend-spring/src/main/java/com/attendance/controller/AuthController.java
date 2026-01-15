package com.attendance.controller;

import com.attendance.dto.TokenDto;
import com.attendance.dto.UserCreateDto;
import com.attendance.dto.UserDto;
import com.attendance.dto.UserLoginDto;
import com.attendance.entity.User;
import com.attendance.security.JwtTokenProvider;
import com.attendance.service.UserService;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    @Autowired
    private UserService userService;

    @Autowired
    private JwtTokenProvider jwtTokenProvider;

    private final ObjectMapper objectMapper = new ObjectMapper();

    @PostMapping("/register")
    public ResponseEntity<UserDto> register(@RequestBody UserCreateDto userCreateDto) {
        try {
            User user = userService.createUser(userCreateDto);
            return ResponseEntity.status(HttpStatus.CREATED).body(convertToDto(user));
        } catch (RuntimeException e) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST).build();
        }
    }

    @PostMapping("/login")
    public ResponseEntity<TokenDto> login(@RequestBody UserLoginDto userLoginDto) {
        try {
            User user = userService.getUserByEmail(userLoginDto.getEmail());

            if (!userService.verifyPassword(userLoginDto.getPassword(), user.getPassword())) {
                return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
            }

            if (!"active".equals(user.getStatus())) {
                return ResponseEntity.status(HttpStatus.FORBIDDEN).build();
            }

            String token = userService.generateToken(user.getId());

            UserDto userDto = convertToDto(user);
            TokenDto tokenDto = TokenDto.builder()
                    .accessToken(token)
                    .tokenType("bearer")
                    .user(userDto)
                    .build();

            return ResponseEntity.ok(tokenDto);
        } catch (RuntimeException e) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        }
    }

    @GetMapping("/me")
    public ResponseEntity<UserDto> getCurrentUser(Authentication authentication) {
        if (authentication == null || !authentication.isAuthenticated()) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        }

        try {
            String userId = authentication.getName();
            User user = userService.getUserById(userId);
            return ResponseEntity.ok(convertToDto(user));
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

