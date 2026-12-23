package com.bookworm.service;

import com.bookworm.domain.AppUser;
import com.bookworm.domain.CartItem;
import com.bookworm.domain.OrderItem;
import com.bookworm.domain.PurchaseOrder;
import com.bookworm.domain.ShippingAddress;
import com.bookworm.dto.Dto.CheckoutRequest;
import com.bookworm.dto.Dto.OrderDto;
import com.bookworm.dto.Dto.OrderRequest;
import com.bookworm.dto.Dto.PriceBreakdown;
import com.bookworm.exception.ApiException;
import com.bookworm.repository.AddressRepository;
import com.bookworm.repository.CartItemRepository;
import com.bookworm.repository.OrderRepository;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class OrderService {

    private final OrderRepository orders;
    private final CartItemRepository cart;
    private final AddressRepository addresses;
    private final UserService users;
    private final PricingService pricing;
    private final CartService cartService;
    private final Mapper mapper;

    public OrderService(OrderRepository orders, CartItemRepository cart, AddressRepository addresses,
                        UserService users, PricingService pricing, CartService cartService, Mapper mapper) {
        this.orders = orders;
        this.cart = cart;
        this.addresses = addresses;
        this.users = users;
        this.pricing = pricing;
        this.cartService = cartService;
        this.mapper = mapper;
    }

    /** Price preview for the "Grand Total" panel (coupon / gift points can be tried out). */
    @Transactional(readOnly = true)
    public PriceBreakdown summary(Long userId, CheckoutRequest request) {
        AppUser user = users.getUser(userId);
        return pricing.calculate(cart.findByUserIdOrderByIdAsc(userId), request.couponCode(),
                request.giftPointsToRedeem(), user);
    }

    /** Turns the cart into an order awaiting payment. The cart is cleared only once payment succeeds. */
    public OrderDto place(Long userId, OrderRequest request) {
        AppUser user = users.getUser(userId);
        List<CartItem> items = cart.findByUserIdOrderByIdAsc(userId);
        PriceBreakdown price = pricing.calculate(items, request.couponCode(), request.giftPointsToRedeem(), user);
        items.forEach(i -> CartService.ensureStock(i.getBook(), i.getQuantity()));

        PurchaseOrder order = new PurchaseOrder();
        order.setUser(user);
        order.setShippingAddress(resolveAddress(user, request));
        order.setSubtotal(price.subtotal());
        order.setTax(price.tax());
        order.setDeliveryCharge(price.deliveryCharge());
        order.setDiscount(price.discount());
        order.setGiftPointsRedeemed(price.giftPointsRedeemed());
        order.setTotal(price.total());
        order.setCouponCode(price.couponCode());
        order.setEstimatedDelivery(mapper.estimatedDelivery());
        for (CartItem ci : items) {
            OrderItem oi = new OrderItem();
            oi.setBook(ci.getBook());
            oi.setQuantity(ci.getQuantity());
            oi.setUnitPrice(ci.getBook().getPrice());
            order.addItem(oi);
        }
        return mapper.toOrder(orders.save(order));
    }

    private ShippingAddress resolveAddress(AppUser user, OrderRequest request) {
        if (request.addressId() != null) {
            return addresses.findByIdAndUserId(request.addressId(), user.getId())
                    .orElseThrow(() -> ApiException.notFound("Address", request.addressId()))
                    .getDetails();
        }
        if (request.address() == null) {
            throw ApiException.badRequest("Provide either addressId or address");
        }
        if (request.saveAddress()) {
            users.saveAddress(user, request.address());
        }
        return mapper.toShipping(request.address());
    }

    @Transactional(readOnly = true)
    public List<OrderDto> list(Long userId) {
        return orders.findByUserIdOrderByCreatedAtDesc(userId).stream().map(mapper::toOrder).toList();
    }

    @Transactional(readOnly = true)
    public OrderDto get(Long userId, Long orderId) {
        return mapper.toOrder(find(userId, orderId));
    }

    /** "Buy It Again": puts every book of a past order back into the cart. */
    public void buyAgain(Long userId, Long orderId) {
        PurchaseOrder order = find(userId, orderId);
        for (OrderItem item : order.getItems()) {
            cartService.add(userId, item.getBook().getId(), 1);
        }
    }

    public PurchaseOrder find(Long userId, Long orderId) {
        return orders.findByIdAndUserId(orderId, userId)
                .orElseThrow(() -> ApiException.notFound("Order", orderId));
    }
}
