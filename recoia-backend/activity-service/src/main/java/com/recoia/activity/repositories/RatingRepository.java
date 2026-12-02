package com.recoia.activity.repositories;

import com.recoia.activity.entities.Rating;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface RatingRepository extends JpaRepository<Rating, Long> {

    List<Rating> findByStudentId(Long studentId);

    Optional<Rating> findByStudentIdAndBookId(Long studentId, Long bookId);

    /** Average stars of one book (null if no rating). */
    @Query("select avg(r.stars) from Rating r where r.bookId = :bookId")
    Double averageForBook(@Param("bookId") Long bookId);

    long countByBookId(Long bookId);

    /** Best rated books: each row = [bookId, average, count]. */
    @Query("select r.bookId, avg(r.stars), count(r) from Rating r group by r.bookId order by avg(r.stars) desc, count(r) desc")
    List<Object[]> topRated(Pageable pageable);
}
