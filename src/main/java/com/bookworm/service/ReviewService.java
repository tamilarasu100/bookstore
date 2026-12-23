package com.bookworm.service;

import com.bookworm.domain.Book;
import com.bookworm.domain.Review;
import com.bookworm.dto.Dto.ReviewDto;
import com.bookworm.dto.Dto.ReviewRequest;
import com.bookworm.exception.ApiException;
import com.bookworm.repository.BookRepository;
import com.bookworm.repository.ReviewRepository;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class ReviewService {

    private final ReviewRepository reviews;
    private final BookRepository books;
    private final UserService users;

    public ReviewService(ReviewRepository reviews, BookRepository books, UserService users) {
        this.reviews = reviews;
        this.books = books;
        this.users = users;
    }

    @Transactional(readOnly = true)
    public List<ReviewDto> list(Long bookId) {
        ensureBookExists(bookId);
        return reviews.findByBookIdOrderByCreatedAtDesc(bookId).stream().map(ReviewService::toDto).toList();
    }

    public ReviewDto add(Long userId, Long bookId, ReviewRequest request) {
        Book book = books.findById(bookId).orElseThrow(() -> ApiException.notFound("Book", bookId));
        Review review = new Review();
        review.setBook(book);
        review.setUser(users.getUser(userId));
        review.setRating(request.rating());
        review.setComment(request.comment().trim());
        review = reviews.save(review);

        Double average = reviews.averageRating(bookId);
        book.setRating(average == null ? 0 : Math.round(average * 10) / 10.0);
        book.setReviewCount((int) reviews.countByBookId(bookId));
        return toDto(review);
    }

    private void ensureBookExists(Long bookId) {
        if (!books.existsById(bookId)) {
            throw ApiException.notFound("Book", bookId);
        }
    }

    private static ReviewDto toDto(Review r) {
        return new ReviewDto(r.getId(), r.getUser().getName(), r.getRating(), r.getComment(), r.getCreatedAt());
    }
}
