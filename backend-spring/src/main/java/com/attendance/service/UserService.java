package com.attendance.service;

import com.attendance.dto.UserCreateDto;
import com.attendance.dto.UserUpdateDto;
import com.attendance.entity.User;
import com.attendance.repository.UserRepository;
import com.attendance.security.JwtTokenProvider;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Service
public class UserService {

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private JwtTokenProvider jwtTokenProvider;

    private final ObjectMapper objectMapper = new ObjectMapper();

    public User createUser(UserCreateDto userCreateDto) {
        Optional<User> existingUser = userRepository.findByEmail(userCreateDto.getEmail());
        if (existingUser.isPresent()) {
            throw new RuntimeException("Email already registered");
        }

        String assignedProjectsJson = "[]";
        try {
            assignedProjectsJson = objectMapper.writeValueAsString(userCreateDto.getAssignedProjects());
        } catch (JsonProcessingException e) {
            // Keep default empty array
        }

        User user = User.builder()
                .id(UUID.randomUUID().toString())
                .email(userCreateDto.getEmail())
                .fullName(userCreateDto.getFullName())
                .password(passwordEncoder.encode(userCreateDto.getPassword()))
                .role(userCreateDto.getRole())
                .assignedProjects(assignedProjectsJson)
                .status("active")
                .build();

        return userRepository.save(user);
    }

    public User getUserById(String id) {
        return userRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("User not found"));
    }

    public User getUserByEmail(String email) {
        return userRepository.findByEmail(email)
                .orElseThrow(() -> new RuntimeException("User not found"));
    }

    public List<User> getAllUsers() {
        return userRepository.findAll();
    }

    public User updateUser(String id, UserUpdateDto userUpdateDto) {
        User user = getUserById(id);

        if (userUpdateDto.getFullName() != null) {
            user.setFullName(userUpdateDto.getFullName());
        }
        if (userUpdateDto.getRole() != null) {
            user.setRole(userUpdateDto.getRole());
        }
        if (userUpdateDto.getAssignedProjects() != null) {
            try {
                user.setAssignedProjects(objectMapper.writeValueAsString(userUpdateDto.getAssignedProjects()));
            } catch (JsonProcessingException e) {
                // Keep existing
            }
        }
        if (userUpdateDto.getStatus() != null) {
            user.setStatus(userUpdateDto.getStatus());
        }

        return userRepository.save(user);
    }

    public void deleteUser(String id) {
        userRepository.deleteById(id);
    }

    public boolean verifyPassword(String plainPassword, String hashedPassword) {
        return passwordEncoder.matches(plainPassword, hashedPassword);
    }

    public String generateToken(String userId) {
        return jwtTokenProvider.generateToken(userId);
    }

    public List<String> getAssignedProjects(String userJson) {
        try {
            return objectMapper.readValue(userJson, new TypeReference<>() {});
        } catch (JsonProcessingException e) {
            return List.of();
        }
    }
}

