package com.recoia.activity.repositories;

import com.recoia.activity.entities.BookView;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;

public interface BookViewRepository extends JpaRepository<BookView, Long> {

    List<BookView> findByStudentId(Long studentId);

    long countByBookId(Long bookId);

    /** Most viewed books: each row = [bookId, count]. */
    @Query("select v.bookId, count(v) from BookView v group by v.bookId order by count(v) desc")
    List<Object[]> mostViewed(Pageable pageable);

    @Query("select count(distinct v.studentId) from BookView v")
    long countActiveStudents();
}
