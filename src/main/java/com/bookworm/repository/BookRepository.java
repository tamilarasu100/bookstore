package com.bookworm.repository;

import com.bookworm.domain.Book;
import java.util.Collection;
import java.util.List;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface BookRepository extends JpaRepository<Book, Long>, JpaSpecificationExecutor<Book> {

    List<Book> findByAuthorIdOrderByRatingDesc(Long authorId);

    /** Books sharing at least one category with the given ones, best rated first. */
    @Query("""
            select distinct b from Book b join b.categories c
            where c.id in :categoryIds and b.id not in :excludeIds
            order by b.rating desc, b.soldCount desc
            """)
    List<Book> findInCategories(@Param("categoryIds") Collection<Long> categoryIds,
                                @Param("excludeIds") Collection<Long> excludeIds,
                                Pageable pageable);
}
