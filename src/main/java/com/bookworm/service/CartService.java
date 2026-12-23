package com.bookworm.service;

import com.bookworm.domain.Book;
import com.bookworm.domain.BookFormat;
import com.bookworm.domain.CartItem;
import com.bookworm.dto.Dto.CartDto;
import com.bookworm.dto.Dto.CartItemDto;
import com.bookworm.exception.ApiException;
import com.bookworm.repository.BookRepository;
import com.bookworm.repository.CartItemRepository;
import java.math.BigDecimal;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class CartService {

    private final CartItemRepository cart;
    private final BookRepository books;
    private final UserService users;
    private final Mapper mapper;

    public CartService(CartItemRepository cart, BookRepository books, UserService users, Mapper mapper) {
        this.cart = cart;
        this.books = books;
        this.users = users;
        this.mapper = mapper;
    }

    @Transactional(readOnly = true)
    public CartDto get(Long userId) {
        List<CartItem> items = cart.findByUserIdOrderByIdAsc(userId);
        List<CartItemDto> dtos = items.stream().map(this::toDto).toList();
        int count = items.stream().mapToInt(CartItem::getQuantity).sum();
        BigDecimal subtotal = dtos.stream().map(CartItemDto::lineTotal).reduce(BigDecimal.ZERO, BigDecimal::add);
        return new CartDto(dtos, count, subtotal);
    }

    public CartDto add(Long userId, Long bookId, int quantity) {
        Book book = books.findById(bookId).orElseThrow(() -> ApiException.notFound("Book", bookId));
        CartItem item = cart.findByUserIdAndBookId(userId, bookId).orElseGet(() -> {
            CartItem created = new CartItem();
            created.setUser(users.getUser(userId));
            created.setBook(book);
            return created;
        });
        int newQuantity = item.getQuantity() + quantity;
        ensureStock(book, newQuantity);
        item.setQuantity(newQuantity);
        cart.save(item);
        return get(userId);
    }

    public CartDto setQuantity(Long userId, Long bookId, int quantity) {
        CartItem item = cart.findByUserIdAndBookId(userId, bookId)
                .orElseThrow(() -> ApiException.notFound("Cart item for book", bookId));
        ensureStock(item.getBook(), quantity);
        item.setQuantity(quantity);
        return get(userId);
    }

    public CartDto remove(Long userId, Long bookId) {
        cart.findByUserIdAndBookId(userId, bookId).ifPresent(cart::delete);
        return get(userId);
    }

    public void clear(Long userId) {
        cart.deleteByUserId(userId);
    }

    static void ensureStock(Book book, int quantity) {
        if (book.getFormat() != BookFormat.EBOOK && quantity > book.getStock()) {
            throw ApiException.conflict("Only " + book.getStock() + " copies of '" + book.getTitle()
                    + "' are in stock");
        }
    }

    private CartItemDto toDto(CartItem i) {
        return new CartItemDto(mapper.toSummary(i.getBook()), i.getQuantity(),
                i.getBook().getPrice().multiply(BigDecimal.valueOf(i.getQuantity())));
    }
}
