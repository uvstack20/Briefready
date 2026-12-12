package com.briefready.repository;

import com.briefready.entity.Brief;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface BriefRepository extends JpaRepository<Brief, Long> {
    List<Brief> findByProjectIdOrderByVersionDesc(Long projectId);
    Optional<Brief> findTopByProjectIdOrderByVersionDesc(Long projectId);
}
