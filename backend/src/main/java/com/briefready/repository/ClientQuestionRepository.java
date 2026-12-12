package com.briefready.repository;

import com.briefready.entity.ClientQuestion;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;

public interface ClientQuestionRepository extends JpaRepository<ClientQuestion, Long> {
    Optional<ClientQuestion> findByIdAndProjectId(Long id, Long projectId);
}
