package com.briefready.repository;

import com.briefready.entity.Deliverable;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;

public interface DeliverableRepository extends JpaRepository<Deliverable, Long> {
    Optional<Deliverable> findByIdAndProjectId(Long id, Long projectId);
}
