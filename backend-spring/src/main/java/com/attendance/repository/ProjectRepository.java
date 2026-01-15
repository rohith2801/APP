package com.attendance.repository;

import com.attendance.entity.Project;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface ProjectRepository extends JpaRepository<Project, String> {
    List<Project> findByStatus(String status);
    List<Project> findByCreatedBy(String createdBy);
}

