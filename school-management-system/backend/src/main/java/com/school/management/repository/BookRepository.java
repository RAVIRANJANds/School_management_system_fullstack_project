package com.school.management.repository;

import com.school.management.entity.Book;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.Optional;

@Repository
public interface BookRepository extends JpaRepository<Book, Long> {

    boolean existsByIsbn(String isbn);

    boolean existsByIsbnAndIdNot(String isbn, Long id);

    @EntityGraph(attributePaths = "category")
    Optional<Book> findWithCategoryById(Long id);

    @EntityGraph(attributePaths = "category")
    @Query("""
            SELECT b FROM Book b
            WHERE (:title IS NULL OR LOWER(b.title) LIKE LOWER(CONCAT('%', :title, '%')))
              AND (:author IS NULL OR LOWER(b.author) LIKE LOWER(CONCAT('%', :author, '%')))
              AND (:isbn IS NULL OR b.isbn = :isbn)
              AND (:categoryId IS NULL OR b.category.id = :categoryId)
              AND (:availableOnly = false OR b.availableCopies > 0)
            """)
    Page<Book> search(@Param("title") String title,
                      @Param("author") String author,
                      @Param("isbn") String isbn,
                      @Param("categoryId") Long categoryId,
                      @Param("availableOnly") boolean availableOnly,
                      Pageable pageable);

    /**
     * ATOMIC decrement: the check (available > 0) and the change happen in ONE
     * SQL statement, so two librarians issuing the last copy at the same moment
     * cannot both succeed. Returns the number of rows changed (0 = no copies left).
     */
    @Modifying(flushAutomatically = true)
    @Query("""
            UPDATE Book b SET b.availableCopies = b.availableCopies - 1,
                              b.version = b.version + 1, b.updatedAt = :now
            WHERE b.id = :id AND b.availableCopies > 0
            """)
    int decrementAvailableCopies(@Param("id") Long id, @Param("now") LocalDateTime now);

    @Modifying(flushAutomatically = true)
    @Query("""
            UPDATE Book b SET b.availableCopies = b.availableCopies + 1,
                              b.version = b.version + 1, b.updatedAt = :now
            WHERE b.id = :id AND b.availableCopies < b.totalCopies
            """)
    int incrementAvailableCopies(@Param("id") Long id, @Param("now") LocalDateTime now);

    @Query("SELECT COALESCE(SUM(b.totalCopies), 0) FROM Book b")
    long sumTotalCopies();
}
