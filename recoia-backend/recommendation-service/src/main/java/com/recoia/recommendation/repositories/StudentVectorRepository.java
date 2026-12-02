package com.recoia.recommendation.repositories;

import com.recoia.recommendation.entities.StudentVector;
import org.springframework.data.jpa.repository.JpaRepository;

public interface StudentVectorRepository extends JpaRepository<StudentVector, String> {
}
