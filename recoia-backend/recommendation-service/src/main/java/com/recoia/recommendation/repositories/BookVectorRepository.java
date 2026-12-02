package com.recoia.recommendation.repositories;

import com.recoia.recommendation.entities.BookVector;
import org.springframework.data.jpa.repository.JpaRepository;

public interface BookVectorRepository extends JpaRepository<BookVector, String> {
}
