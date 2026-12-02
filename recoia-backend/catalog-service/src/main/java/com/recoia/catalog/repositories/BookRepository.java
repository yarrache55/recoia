package com.recoia.catalog.repositories;

import com.recoia.catalog.entities.Book;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface BookRepository extends JpaRepository<Book, Long> {

    /** Search by text (title, author or tags) and/or genre. A null parameter means "no filter". */
    @Query("""
            select b from Book b
            where (:genre is null or b.genre = :genre)
              and (:q is null
                   or lower(b.title)  like lower(concat('%', :q, '%'))
                   or lower(b.author) like lower(concat('%', :q, '%'))
                   or lower(b.tags)   like lower(concat('%', :q, '%')))
            """)
    Page<Book> search(@Param("q") String q, @Param("genre") String genre, Pageable pageable);

    @Query("select distinct b.genre from Book b order by b.genre")
    List<String> findAllGenres();
}
