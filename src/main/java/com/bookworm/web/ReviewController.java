package com.bookworm.web;

import com.bookworm.dto.Dto.ReviewDto;
import com.bookworm.dto.Dto.ReviewRequest;
import com.bookworm.service.ReviewService;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/books/{bookId}/reviews")
public class ReviewController {

    private final ReviewService reviews;

    public ReviewController(ReviewService reviews) {
        this.reviews = reviews;
    }

    @GetMapping
    public List<ReviewDto> list(@PathVariable Long bookId) {
        return reviews.list(bookId);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ReviewDto add(@RequestHeader(value = "X-User-Id", defaultValue = "1") Long userId,
                         @PathVariable Long bookId, @Valid @RequestBody ReviewRequest request) {
        return reviews.add(userId, bookId, request);
    }
}
