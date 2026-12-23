package com.bookworm.service;

import com.bookworm.domain.WishlistItem;
import com.bookworm.dto.Dto.BookSummary;
import com.bookworm.exception.ApiException;
import com.bookworm.repository.BookRepository;
import com.bookworm.repository.WishlistItemRepository;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class WishlistService {

    private final WishlistItemRepository wishlist;
    private final BookRepository books;
    private final UserService users;
    private final Mapper mapper;

    public WishlistService(WishlistItemRepository wishlist, BookRepository books, UserService users,
                           Mapper mapper) {
        this.wishlist = wishlist;
        this.books = books;
        this.users = users;
        this.mapper = mapper;
    }

    @Transactional(readOnly = true)
    public List<BookSummary> list(Long userId) {
        return wishlist.findByUserIdOrderByIdDesc(userId).stream()
                .map(w -> mapper.toSummary(w.getBook())).toList();
    }

    /** Idempotent: adding a book that is already wishlisted is a no-op. */
    public List<BookSummary> add(Long userId, Long bookId) {
        if (wishlist.findByUserIdAndBookId(userId, bookId).isEmpty()) {
            WishlistItem item = new WishlistItem();
            item.setUser(users.getUser(userId));
            item.setBook(books.findById(bookId).orElseThrow(() -> ApiException.notFound("Book", bookId)));
            wishlist.save(item);
        }
        return list(userId);
    }

    public List<BookSummary> remove(Long userId, Long bookId) {
        wishlist.findByUserIdAndBookId(userId, bookId).ifPresent(wishlist::delete);
        return list(userId);
    }
}
