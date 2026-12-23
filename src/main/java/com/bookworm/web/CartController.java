package com.bookworm.web;

import com.bookworm.dto.Dto.CartDto;
import com.bookworm.dto.Dto.CartItemRequest;
import com.bookworm.dto.Dto.QuantityRequest;
import com.bookworm.service.CartService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/cart")
public class CartController {

    private final CartService cart;

    public CartController(CartService cart) {
        this.cart = cart;
    }

    @GetMapping
    public CartDto get(@RequestHeader(value = "X-User-Id", defaultValue = "1") Long userId) {
        return cart.get(userId);
    }

    @PostMapping("/items")
    @ResponseStatus(HttpStatus.CREATED)
    public CartDto add(@RequestHeader(value = "X-User-Id", defaultValue = "1") Long userId,
                       @Valid @RequestBody CartItemRequest request) {
        return cart.add(userId, request.bookId(), request.quantity());
    }

    @PutMapping("/items/{bookId}")
    public CartDto setQuantity(@RequestHeader(value = "X-User-Id", defaultValue = "1") Long userId,
                               @PathVariable Long bookId, @Valid @RequestBody QuantityRequest request) {
        return cart.setQuantity(userId, bookId, request.quantity());
    }

    @DeleteMapping("/items/{bookId}")
    public CartDto remove(@RequestHeader(value = "X-User-Id", defaultValue = "1") Long userId,
                          @PathVariable Long bookId) {
        return cart.remove(userId, bookId);
    }

    @DeleteMapping
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void clear(@RequestHeader(value = "X-User-Id", defaultValue = "1") Long userId) {
        cart.clear(userId);
    }
}
