package com.bookworm.web;

import com.bookworm.domain.PaymentStatus;
import com.bookworm.dto.Dto.BookSummary;
import com.bookworm.dto.Dto.CheckoutRequest;
import com.bookworm.dto.Dto.OrderDto;
import com.bookworm.dto.Dto.OrderRequest;
import com.bookworm.dto.Dto.PaymentRequest;
import com.bookworm.dto.Dto.PaymentResponse;
import com.bookworm.dto.Dto.PriceBreakdown;
import com.bookworm.service.CatalogService;
import com.bookworm.service.OrderService;
import com.bookworm.service.PaymentService;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api")
public class OrderController {

    private final OrderService orders;
    private final PaymentService payments;
    private final CatalogService catalog;

    public OrderController(OrderService orders, PaymentService payments, CatalogService catalog) {
        this.orders = orders;
        this.payments = payments;
        this.catalog = catalog;
    }

    /** Grand Total panel: price breakdown for the cart, optionally with a coupon and gift points. */
    @PostMapping("/checkout/summary")
    public PriceBreakdown summary(@RequestHeader(value = "X-User-Id", defaultValue = "1") Long userId,
                                  @RequestBody(required = false) CheckoutRequest request) {
        return orders.summary(userId, request == null ? new CheckoutRequest(null, null) : request);
    }

    /** Creates an order from the cart, awaiting payment. */
    @PostMapping("/orders")
    @ResponseStatus(HttpStatus.CREATED)
    public OrderDto place(@RequestHeader(value = "X-User-Id", defaultValue = "1") Long userId,
                          @Valid @RequestBody OrderRequest request) {
        return orders.place(userId, request);
    }

    @GetMapping("/orders")
    public List<OrderDto> list(@RequestHeader(value = "X-User-Id", defaultValue = "1") Long userId) {
        return orders.list(userId);
    }

    /** Books from past paid orders, most recent first. */
    @GetMapping("/orders/buy-again")
    public List<BookSummary> buyAgain(@RequestHeader(value = "X-User-Id", defaultValue = "1") Long userId) {
        return catalog.buyAgain(userId);
    }

    @GetMapping("/orders/{id}")
    public OrderDto get(@RequestHeader(value = "X-User-Id", defaultValue = "1") Long userId,
                        @PathVariable Long id) {
        return orders.get(userId, id);
    }

    /** Adds every book of a past order back to the cart. */
    @PostMapping("/orders/{id}/buy-again")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void buyAgain(@RequestHeader(value = "X-User-Id", defaultValue = "1") Long userId,
                         @PathVariable Long id) {
        orders.buyAgain(userId, id);
    }

    /** Pays for an order. Returns 200 on success and 402 if the payment is declined. */
    @PostMapping("/orders/{id}/payments")
    public ResponseEntity<PaymentResponse> pay(@RequestHeader(value = "X-User-Id", defaultValue = "1") Long userId,
                                               @PathVariable Long id,
                                               @Valid @RequestBody PaymentRequest request) {
        PaymentResponse response = payments.pay(userId, id, request);
        HttpStatus status = response.status() == PaymentStatus.SUCCESS ? HttpStatus.OK : HttpStatus.PAYMENT_REQUIRED;
        return ResponseEntity.status(status).body(response);
    }
}
