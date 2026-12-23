package com.bookworm.service;

import com.bookworm.config.AppProperties;
import com.bookworm.domain.Address;
import com.bookworm.domain.Author;
import com.bookworm.domain.Book;
import com.bookworm.domain.BookFormat;
import com.bookworm.domain.Category;
import com.bookworm.domain.OrderItem;
import com.bookworm.domain.PurchaseOrder;
import com.bookworm.domain.ShippingAddress;
import com.bookworm.dto.Dto.AddressDto;
import com.bookworm.dto.Dto.AddressRequest;
import com.bookworm.dto.Dto.AuthorDto;
import com.bookworm.dto.Dto.BookDetail;
import com.bookworm.dto.Dto.BookSummary;
import com.bookworm.dto.Dto.OrderDto;
import com.bookworm.dto.Dto.OrderItemDto;
import com.bookworm.dto.Dto.PriceBreakdown;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import org.springframework.stereotype.Component;

/** Entity -> DTO conversions. */
@Component
public class Mapper {

    private final AppProperties props;

    public Mapper(AppProperties props) {
        this.props = props;
    }

    public LocalDate estimatedDelivery() {
        return LocalDate.now().plusDays(props.deliveryDays());
    }

    private static List<String> categoryNames(Book b) {
        return b.getCategories().stream().map(Category::getName).sorted().toList();
    }

    public AuthorDto toAuthor(Author a) {
        return new AuthorDto(a.getId(), a.getName(), a.getBio(), a.getPhotoUrl());
    }

    public BookSummary toSummary(Book b) {
        return new BookSummary(b.getId(), b.getTitle(), b.getAuthor().getId(), b.getAuthor().getName(),
                b.getDescription(), b.getFormat(), b.getLanguage(), categoryNames(b), b.getPrice(),
                b.getRating(), b.getCoverUrl(), estimatedDelivery());
    }

    public BookDetail toDetail(Book b) {
        return new BookDetail(b.getId(), b.getTitle(), b.getDescription(), b.getFormat(), b.getLanguage(),
                b.getPublisher(), categoryNames(b), b.getPrice(), b.getRating(), b.getReviewCount(),
                b.getSoldCount(), isInStock(b), b.getCoverUrl(), b.getBackCoverUrl(), estimatedDelivery(),
                toAuthor(b.getAuthor()));
    }

    public static boolean isInStock(Book b) {
        return b.getFormat() == BookFormat.EBOOK || b.getStock() > 0;
    }

    public AddressRequest toAddressRequest(ShippingAddress s) {
        return new AddressRequest(s.getFirstName(), s.getLastName(), s.getAddressLine1(), s.getAddressLine2(),
                s.getCity(), s.getPin(), s.getState(), s.getCountry(), s.getEmail(), s.getPhoneCode(),
                s.getPhone());
    }

    public ShippingAddress toShipping(AddressRequest r) {
        return new ShippingAddress(r.firstName(), r.lastName(), r.addressLine1(), r.addressLine2(), r.city(),
                r.pin(), r.state(), r.country(), r.email(), r.phoneCode(), r.phone());
    }

    public AddressDto toAddressDto(Address a) {
        return new AddressDto(a.getId(), toAddressRequest(a.getDetails()));
    }

    public OrderDto toOrder(PurchaseOrder o) {
        List<OrderItemDto> items = o.getItems().stream()
                .map(i -> new OrderItemDto(toSummary(i.getBook()), i.getUnitPrice(), i.getQuantity(),
                        lineTotal(i)))
                .toList();
        int count = o.getItems().stream().mapToInt(OrderItem::getQuantity).sum();
        PriceBreakdown pricing = new PriceBreakdown(count, o.getSubtotal(), o.getTax(), o.getDeliveryCharge(),
                o.getDiscount(), o.getGiftPointsRedeemed(), o.getTotal(), o.getCouponCode());
        return new OrderDto(o.getId(), o.getStatus(), o.getCreatedAt(), o.getEstimatedDelivery(),
                toAddressRequest(o.getShippingAddress()), items, pricing);
    }

    private static BigDecimal lineTotal(OrderItem i) {
        return i.getUnitPrice().multiply(BigDecimal.valueOf(i.getQuantity()));
    }
}
