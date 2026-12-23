package com.bookworm.dto;

import com.bookworm.domain.BookFormat;
import com.bookworm.domain.OrderStatus;
import com.bookworm.domain.PaymentMethod;
import com.bookworm.domain.PaymentStatus;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

/** API request/response shapes. */
public final class Dto {

    private Dto() {
    }

    // ---- catalogue ----
    public record CategoryDto(Long id, String name) {
    }

    public record AuthorDto(Long id, String name, String bio, String photoUrl) {
    }

    public record BookSummary(Long id, String title, Long authorId, String authorName, String description,
                              BookFormat format, String language, List<String> categories, BigDecimal price,
                              double rating, String coverUrl, LocalDate estimatedDelivery) {
    }

    public record BookDetail(Long id, String title, String description, BookFormat format, String language,
                             String publisher, List<String> categories, BigDecimal price, double rating,
                             int reviewCount, int soldCount, boolean inStock, String coverUrl,
                             String backCoverUrl, LocalDate estimatedDelivery, AuthorDto author) {
    }

    public record HomeResponse(List<BookSummary> recommended, List<BookSummary> bestsellers,
                               List<BookSummary> newLaunches) {
    }

    public record PageResponse<T>(List<T> content, int page, int size, long totalElements, int totalPages) {
    }

    // ---- reviews ----
    public record ReviewRequest(@Min(1) @Max(5) int rating,
                                @NotBlank @Size(max = 100) String comment) {
    }

    public record ReviewDto(Long id, String reviewer, int rating, String comment, Instant createdAt) {
    }

    // ---- user / address ----
    public record UserDto(Long id, String name, String email, String phone, int giftPoints) {
    }

    public record AddressRequest(@NotBlank String firstName, @NotBlank String lastName,
                                 @NotBlank String addressLine1, String addressLine2,
                                 @NotBlank String city, @NotBlank @Pattern(regexp = "\\d{6}") String pin,
                                 @NotBlank String state, @NotBlank String country,
                                 @NotBlank @Email String email, String phoneCode,
                                 @NotBlank @Pattern(regexp = "\\d{10}") String phone) {
    }

    public record AddressDto(Long id, AddressRequest details) {
    }

    // ---- cart ----
    public record CartItemRequest(@NotNull Long bookId, @Min(1) int quantity) {
    }

    public record QuantityRequest(@Min(1) int quantity) {
    }

    public record CartItemDto(BookSummary book, int quantity, BigDecimal lineTotal) {
    }

    public record CartDto(List<CartItemDto> items, int itemCount, BigDecimal subtotal) {
    }

    // ---- checkout / orders ----
    public record CheckoutRequest(String couponCode, Integer giftPointsToRedeem) {
    }

    public record PriceBreakdown(int itemCount, BigDecimal subtotal, BigDecimal tax, BigDecimal deliveryCharge,
                                 BigDecimal discount, int giftPointsRedeemed, BigDecimal total,
                                 String couponCode) {
    }

    public record OrderRequest(Long addressId, @Valid AddressRequest address, boolean saveAddress,
                               String couponCode, Integer giftPointsToRedeem) {
    }

    public record OrderItemDto(BookSummary book, BigDecimal unitPrice, int quantity, BigDecimal lineTotal) {
    }

    public record OrderDto(Long id, OrderStatus status, Instant createdAt, LocalDate estimatedDelivery,
                           AddressRequest shippingAddress, List<OrderItemDto> items, PriceBreakdown pricing) {
    }

    // ---- payment ----
    public record PaymentRequest(@NotNull PaymentMethod method, String cardNumber, String nameOnCard,
                                 String cvv, String expiry, String upiId, String walletProvider) {
    }

    public record PaymentResponse(PaymentStatus status, String message, String transactionRef,
                                  BigDecimal amountPaid, OrderDto order) {
    }
}
