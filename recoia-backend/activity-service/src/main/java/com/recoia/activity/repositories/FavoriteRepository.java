package com.recoia.activity.repositories;

import com.recoia.activity.entities.Favorite;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

public interface FavoriteRepository extends JpaRepository<Favorite, Long> {

    List<Favorite> findByStudentId(Long studentId);

    boolean existsByStudentIdAndBookId(Long studentId, Long bookId);

    @Transactional
    void deleteByStudentIdAndBookId(Long studentId, Long bookId);
}
