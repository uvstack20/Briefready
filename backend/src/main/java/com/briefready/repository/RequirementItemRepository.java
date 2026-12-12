package com.briefready.repository;

import com.briefready.entity.RequirementItem;
import org.springframework.data.jpa.repository.JpaRepository;

public interface RequirementItemRepository extends JpaRepository<RequirementItem, Long> {
}
