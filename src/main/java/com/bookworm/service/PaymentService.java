package com.bookworm.service;

import com.bookworm.domain.AppUser;
import com.bookworm.domain.Book;
import com.bookworm.domain.BookFormat;
import com.bookworm.domain.OrderItem;
import com.bookworm.domain.OrderStatus;
import com.bookworm.domain.Payment;
import com.bookworm.domain.PaymentMethod;
import com.bookworm.domain.PaymentStatus;
import com.bookworm.domain.PurchaseOrder;
import com.bookworm.dto.Dto.PaymentRequest;
import com.bookworm.dto.Dto.PaymentResponse;
import com.bookworm.exception.ApiException;
import com.bookworm.repository.CartItemRepository;
import com.bookworm.repository.PaymentRepository;
import java.math.BigDecimal;
import java.time.YearMonth;
import java.util.UUID;
import java.util.regex.Pattern;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

/**
 * Simulated payment gateway. Card numbers ending in 0002 and UPI ids starting with "fail" are declined
 * so the failure path can be exercised; everything else that passes validation succeeds.
 * Raw card data is validated but never stored.
 */
@Service
@Transactional
public class PaymentService {

    private static final Pattern EXPIRY = Pattern.compile("(0[1-9]|1[0-2])/(\\d{4})");
    private static final Pattern CVV = Pattern.compile("\\d{3}");
    private static final Pattern UPI = Pattern.compile("[\\w.\\-]{2,}@[\\w]{2,}");
    private static final int POINT_PER_RUPEES = 100;

    private final OrderService orders;
    private final PaymentRepository payments;
    private final CartItemRepository cart;
    private final Mapper mapper;

    public PaymentService(OrderService orders, PaymentRepository payments, CartItemRepository cart,
                          Mapper mapper) {
        this.orders = orders;
        this.payments = payments;
        this.cart = cart;
        this.mapper = mapper;
    }

    public PaymentResponse pay(Long userId, Long orderId, PaymentRequest request) {
        PurchaseOrder order = orders.find(userId, orderId);
        if (order.getStatus() != OrderStatus.PENDING_PAYMENT) {
            throw ApiException.conflict("Order " + orderId + " is already paid");
        }
        String instrument = validateInstrument(request);
        AppUser user = order.getUser();
        if (user.getGiftPoints() < order.getGiftPointsRedeemed()) {
            throw ApiException.conflict("Not enough gift points available any more");
        }
        order.getItems().forEach(i -> CartService.ensureStock(i.getBook(), i.getQuantity()));

        Payment payment = new Payment();
        payment.setOrder(order);
        payment.setMethod(request.method());
        payment.setAmount(order.getTotal());
        payment.setInstrument(instrument);

        String declineReason = declineReason(request);
        if (declineReason != null) {
            payment.setStatus(PaymentStatus.FAILED);
            payment.setFailureReason(declineReason);
            payments.save(payment);
            return new PaymentResponse(PaymentStatus.FAILED, declineReason, null, BigDecimal.ZERO,
                    mapper.toOrder(order));
        }

        payment.setStatus(PaymentStatus.SUCCESS);
        payment.setTransactionRef("TXN-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase());
        payments.save(payment);

        for (OrderItem item : order.getItems()) {
            Book book = item.getBook();
            book.setSoldCount(book.getSoldCount() + item.getQuantity());
            if (book.getFormat() != BookFormat.EBOOK) {
                book.setStock(book.getStock() - item.getQuantity());
            }
        }
        int earned = order.getTotal().divideToIntegralValue(BigDecimal.valueOf(POINT_PER_RUPEES)).intValue();
        user.setGiftPoints(user.getGiftPoints() - order.getGiftPointsRedeemed() + earned);
        order.setStatus(OrderStatus.PAID);
        cart.deleteByUserId(userId);

        return new PaymentResponse(PaymentStatus.SUCCESS, "Your purchase of the following reads is successful",
                payment.getTransactionRef(), order.getTotal(), mapper.toOrder(order));
    }

    /** Validates the payment details for the chosen method and returns a masked description of them. */
    private static String validateInstrument(PaymentRequest r) {
        if (r.method() == PaymentMethod.CREDIT_CARD || r.method() == PaymentMethod.DEBIT_CARD) {
            String number = r.cardNumber() == null ? "" : r.cardNumber().replaceAll("[\\s-]", "");
            if (!number.matches("\\d{16}") || !luhnValid(number)) {
                throw ApiException.badRequest("Invalid card number");
            }
            if (!StringUtils.hasText(r.nameOnCard())) {
                throw ApiException.badRequest("Name on card is required");
            }
            if (r.cvv() == null || !CVV.matcher(r.cvv()).matches()) {
                throw ApiException.badRequest("CVV must be 3 digits");
            }
            var m = r.expiry() == null ? null : EXPIRY.matcher(r.expiry());
            if (m == null || !m.matches()) {
                throw ApiException.badRequest("Expiry must be in MM/YYYY format");
            }
            if (YearMonth.of(Integer.parseInt(m.group(2)), Integer.parseInt(m.group(1)))
                    .isBefore(YearMonth.now())) {
                throw ApiException.badRequest("Card has expired");
            }
            return "**** " + number.substring(12);
        }
        if (r.method() == PaymentMethod.UPI) {
            if (r.upiId() == null || !UPI.matcher(r.upiId()).matches()) {
                throw ApiException.badRequest("A valid UPI id (name@bank) is required");
            }
            return r.upiId();
        }
        if (!StringUtils.hasText(r.walletProvider())) {
            throw ApiException.badRequest("Wallet provider is required");
        }
        return r.walletProvider().trim();
    }

    private static String declineReason(PaymentRequest r) {
        boolean card = r.method() == PaymentMethod.CREDIT_CARD || r.method() == PaymentMethod.DEBIT_CARD;
        if (card && r.cardNumber().replaceAll("[\\s-]", "").endsWith("0002")) {
            return "Card declined by issuer";
        }
        if (r.method() == PaymentMethod.UPI && r.upiId().toLowerCase().startsWith("fail")) {
            return "UPI payment failed";
        }
        return null;
    }

    private static boolean luhnValid(String digits) {
        int sum = 0;
        boolean alternate = false;
        for (int i = digits.length() - 1; i >= 0; i--) {
            int n = digits.charAt(i) - '0';
            if (alternate) {
                n *= 2;
                if (n > 9) {
                    n -= 9;
                }
            }
            sum += n;
            alternate = !alternate;
        }
        return sum % 10 == 0;
    }
}
