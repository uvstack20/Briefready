package com.briefready.repository;

import com.briefready.entity.Project;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface ProjectRepository extends JpaRepository<Project, Long> {

    Page<Project> findByOwner_IdOrderByCreatedAtDesc(Long ownerId, Pageable pageable);

    Optional<Project> findByIdAndOwner_Id(Long id, Long ownerId);
}
