package com.bookworm.web;

import com.bookworm.dto.Dto.BookSummary;
import com.bookworm.service.WishlistService;
import java.util.List;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/wishlist")
public class WishlistController {

    private final WishlistService wishlist;

    public WishlistController(WishlistService wishlist) {
        this.wishlist = wishlist;
    }

    @GetMapping
    public List<BookSummary> list(@RequestHeader(value = "X-User-Id", defaultValue = "1") Long userId) {
        return wishlist.list(userId);
    }

    @PutMapping("/{bookId}")
    public List<BookSummary> add(@RequestHeader(value = "X-User-Id", defaultValue = "1") Long userId,
                                 @PathVariable Long bookId) {
        return wishlist.add(userId, bookId);
    }

    @DeleteMapping("/{bookId}")
    public List<BookSummary> remove(@RequestHeader(value = "X-User-Id", defaultValue = "1") Long userId,
                                    @PathVariable Long bookId) {
        return wishlist.remove(userId, bookId);
    }
}
