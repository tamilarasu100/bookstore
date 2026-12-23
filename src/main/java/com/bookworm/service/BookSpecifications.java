package com.bookworm.service;

import com.bookworm.domain.Book;
import com.bookworm.domain.BookFormat;
import jakarta.persistence.criteria.Predicate;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.util.StringUtils;

final class BookSpecifications {

    private BookSpecifications() {
    }

    static Specification<Book> filter(String q, String category, String language, BookFormat format,
                                      BigDecimal minPrice, BigDecimal maxPrice) {
        return (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            if (StringUtils.hasText(q)) {
                String like = "%" + q.trim().toLowerCase() + "%";
                predicates.add(cb.or(
                        cb.like(cb.lower(root.get("title")), like),
                        cb.like(cb.lower(root.join("author").get("name")), like)));
            }
            if (StringUtils.hasText(category) && !"all".equalsIgnoreCase(category.trim())) {
                predicates.add(cb.equal(cb.lower(root.join("categories").get("name")),
                        category.trim().toLowerCase()));
            }
            if (StringUtils.hasText(language) && !"all".equalsIgnoreCase(language.trim())) {
                predicates.add(cb.equal(cb.lower(root.get("language")), language.trim().toLowerCase()));
            }
            if (format != null) {
                predicates.add(cb.equal(root.get("format"), format));
            }
            if (minPrice != null) {
                predicates.add(cb.greaterThanOrEqualTo(root.get("price"), minPrice));
            }
            if (maxPrice != null) {
                predicates.add(cb.lessThanOrEqualTo(root.get("price"), maxPrice));
            }
            return cb.and(predicates.toArray(new Predicate[0]));
        };
    }
}
