package com.bookworm.service;

import com.bookworm.config.AppProperties;
import com.bookworm.domain.AppUser;
import com.bookworm.domain.CartItem;
import com.bookworm.domain.Coupon;
import com.bookworm.dto.Dto.PriceBreakdown;
import com.bookworm.exception.ApiException;
import com.bookworm.repository.CouponRepository;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

/**
 * Grand total = subtotal + tax + delivery - coupon discount - gift points (1 point = Rs 1).
 * Tax is charged on the subtotal; delivery is free above the configured threshold.
 */
@Service
public class PricingService {

    private final AppProperties props;
    private final CouponRepository coupons;

    public PricingService(AppProperties props, CouponRepository coupons) {
        this.props = props;
        this.coupons = coupons;
    }

    public PriceBreakdown calculate(List<CartItem> items, String couponCode, Integer giftPoints, AppUser user) {
        if (items.isEmpty()) {
            throw ApiException.badRequest("Cart is empty");
        }
        BigDecimal subtotal = items.stream()
                .map(i -> i.getBook().getPrice().multiply(BigDecimal.valueOf(i.getQuantity())))
                .reduce(BigDecimal.ZERO, BigDecimal::add)
                .setScale(2, RoundingMode.HALF_UP);
        int count = items.stream().mapToInt(CartItem::getQuantity).sum();

        BigDecimal tax = subtotal.multiply(props.taxRate()).setScale(2, RoundingMode.HALF_UP);
        BigDecimal delivery = subtotal.compareTo(props.freeDeliveryThreshold()) >= 0
                ? BigDecimal.ZERO.setScale(2)
                : props.deliveryCharge().setScale(2, RoundingMode.HALF_UP);

        String appliedCoupon = null;
        BigDecimal discount = BigDecimal.ZERO.setScale(2);
        if (StringUtils.hasText(couponCode)) {
            Coupon coupon = coupons.findByCodeIgnoreCase(couponCode.trim())
                    .filter(Coupon::isActive)
                    .orElseThrow(() -> ApiException.badRequest("Invalid coupon code"));
            if (subtotal.compareTo(coupon.getMinOrderAmount()) < 0) {
                throw ApiException.badRequest("Coupon " + coupon.getCode() + " needs a minimum order of Rs "
                        + coupon.getMinOrderAmount());
            }
            appliedCoupon = coupon.getCode();
            discount = coupon.getDiscountAmount().min(subtotal).setScale(2, RoundingMode.HALF_UP);
        }

        BigDecimal total = subtotal.add(tax).add(delivery).subtract(discount);

        int points = giftPoints == null ? 0 : giftPoints;
        if (points < 0) {
            throw ApiException.badRequest("Gift points to redeem cannot be negative");
        }
        if (points > user.getGiftPoints()) {
            throw ApiException.badRequest("Only " + user.getGiftPoints() + " gift points available");
        }
        points = Math.min(points, total.setScale(0, RoundingMode.FLOOR).intValue());
        total = total.subtract(BigDecimal.valueOf(points));

        return new PriceBreakdown(count, subtotal, tax, delivery, discount, points, total, appliedCoupon);
    }
}
