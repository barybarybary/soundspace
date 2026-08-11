package com.itheima.soundscape1.service;

import com.itheima.soundscape1.dto.*;
import com.itheima.soundscape1.entry.*;
import com.itheima.soundscape1.repository.*;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
@Transactional
public class OrderService {

    private static final Logger log = LoggerFactory.getLogger(OrderService.class);

    @Autowired
    private OrderRepository orderRepository;

    @Autowired
    private ShoppingCartRepository cartRepository;

    @Autowired
    private ProductRepository productRepository;

    @Autowired
    private ProductVariantRepository productVariantRepository;

    @Autowired
    private ShippingAddressRepository addressRepository;

    @Autowired
    private ProductService productService;

    @Autowired
    private OrderItemRepository orderItemRepository;

    @Autowired
    private ShopInfoRepository shopInfoRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private NotificationService notificationService;

    // ========== 根据订单号查询订单（用于支付）==========
    @Transactional(readOnly = true)
    public Order findByOrderNumber(String orderNumber) {
        return orderRepository.findByOrderNumber(orderNumber)
                .orElseThrow(() -> new RuntimeException("订单不存在"));
    }

    // ========== 订单创建（购物车下单，支持多店铺拆单）==========
    @Transactional
    public List<OrderDTO> createOrder(Long userId, List<Long> cartItemIds, Long addressId, String paymentMethod) {
        addressRepository.findById(addressId)
                .orElseThrow(() -> new RuntimeException("地址不存在"));

        List<ShoppingCartItem> cartItems = cartRepository.findAllById(cartItemIds);
        if (cartItems.size() != cartItemIds.size()) {
            throw new RuntimeException("部分购物车项不存在");
        }
        for (ShoppingCartItem item : cartItems) {
            if (!item.getUserId().equals(userId)) {
                throw new RuntimeException("购物车项权限错误: " + item.getId());
            }
        }

        Map<Long, List<ShoppingCartItem>> shopGroup = cartItems.stream()
                .collect(Collectors.groupingBy(item -> item.getProduct().getShopId()));

        List<OrderDTO> orderDTOs = new ArrayList<>();

        for (Map.Entry<Long, List<ShoppingCartItem>> entry : shopGroup.entrySet()) {
            Long shopId = entry.getKey();
            List<ShoppingCartItem> items = entry.getValue();

            ShopInfo shop = shopInfoRepository.findById(shopId)
                    .orElseThrow(() -> new RuntimeException("店铺不存在"));

            Order order = new Order();
            order.setUserId(userId);
            order.setShopId(shopId);
            order.setShopName(shop.getShopName());
            order.setAddressId(addressId);
            order.setPaymentMethod(PaymentMethod.valueOf(paymentMethod));

            String trimmedPaymentMethod = paymentMethod != null ? paymentMethod.trim() : "";
            if ("COD".equalsIgnoreCase(trimmedPaymentMethod)) {
                order.setStatus(OrderStatus.PENDING);
                order.setExpiredAt(LocalDateTime.now().plusDays(7));
                log.info("COD订单创建（购物车），订单号：{}，状态：PENDING，过期时间：{}", order.getOrderNumber(), order.getExpiredAt());
            } else {
                log.info("非COD订单（购物车），支付方式：{}", paymentMethod);
            }

            BigDecimal totalAmount = BigDecimal.ZERO;
            List<OrderItem> orderItems = new ArrayList<>();

            for (ShoppingCartItem cartItem : items) {
                Product product = cartItem.getProduct();
                if (product.getStock() < cartItem.getQuantity()) {
                    throw new RuntimeException("商品 " + product.getName() + " 库存不足");
                }

                OrderItem orderItem = new OrderItem();
                orderItem.setOrder(order);
                orderItem.setProduct(product);
                orderItem.setVariant(cartItem.getVariant());
                orderItem.setProductName(product.getName());
                orderItem.setCover(product.getCover());
                orderItem.setPrice(product.getPrice());
                orderItem.setQuantity(cartItem.getQuantity());
                orderItem.setSelectedColor(cartItem.getSelectedColor());
                orderItem.setSelectedSize(cartItem.getSelectedSize());

                BigDecimal subtotal = product.getPrice()
                        .multiply(BigDecimal.valueOf(cartItem.getQuantity()));
                orderItem.setSubtotal(subtotal);
                totalAmount = totalAmount.add(subtotal);
                orderItems.add(orderItem);

                productService.updateProductStock(product.getId(), cartItem.getQuantity());
            }

            order.setTotalAmount(totalAmount);
            order.setDiscountAmount(BigDecimal.ZERO);
            order.setShippingFee(BigDecimal.ZERO);
            order.setFinalAmount(totalAmount);
            order.setItems(orderItems);

            Order savedOrder = orderRepository.save(order);
            orderDTOs.add(convertToDTO(savedOrder, Collections.emptyMap()));
        }

        cartRepository.deleteAll(cartItems);
        return orderDTOs;
    }

    // ========== 前端直接下单（支持多店铺拆单）==========
    @Transactional
    public List<OrderDTO> createOrderFromFrontend(FrontendOrderRequest request) {
        Long userId = request.getUserId();
        Long addressId = request.getAddressId();
        String paymentMethod = request.getPaymentMethod();
        List<OrderItemRequest> itemRequests = request.getItems();

        addressRepository.findById(addressId)
                .orElseThrow(() -> new RuntimeException("地址不存在"));

        Map<Long, List<OrderItemRequest>> shopGroup = new HashMap<>();
        for (OrderItemRequest itemReq : itemRequests) {
            Product product = productRepository.findById(itemReq.getProductId())
                    .orElseThrow(() -> new RuntimeException("商品不存在: " + itemReq.getProductId()));
            Long shopId = product.getShopId();
            shopGroup.computeIfAbsent(shopId, k -> new ArrayList<>()).add(itemReq);
        }

        List<OrderDTO> orderDTOs = new ArrayList<>();

        for (Map.Entry<Long, List<OrderItemRequest>> entry : shopGroup.entrySet()) {
            Long shopId = entry.getKey();
            List<OrderItemRequest> reqs = entry.getValue();

            ShopInfo shop = shopInfoRepository.findById(shopId)
                    .orElseThrow(() -> new RuntimeException("店铺不存在"));

            Order order = new Order();
            order.setUserId(userId);
            order.setShopId(shopId);
            order.setShopName(shop.getShopName());
            order.setAddressId(addressId);
            order.setPaymentMethod(PaymentMethod.valueOf(paymentMethod));

            String trimmedPaymentMethod = paymentMethod != null ? paymentMethod.trim() : "";
            if ("COD".equalsIgnoreCase(trimmedPaymentMethod)) {
                order.setStatus(OrderStatus.PENDING);
                order.setExpiredAt(LocalDateTime.now().plusDays(7));
                log.info("COD订单创建（前端直接下单），订单号：{}，状态：PENDING，过期时间：{}", order.getOrderNumber(), order.getExpiredAt());
            } else {
                log.info("非COD订单（前端直接下单），支付方式：{}", paymentMethod);
            }

            BigDecimal totalAmount = BigDecimal.ZERO;
            List<OrderItem> orderItems = new ArrayList<>();

            for (OrderItemRequest itemReq : reqs) {
                Product product = productRepository.findById(itemReq.getProductId())
                        .orElseThrow(() -> new RuntimeException("商品不存在"));
                if (product.getStock() < itemReq.getQuantity()) {
                    throw new RuntimeException("商品 " + product.getName() + " 库存不足");
                }

                OrderItem orderItem = new OrderItem();
                orderItem.setOrder(order);
                orderItem.setProduct(product);
                if (itemReq.getVariantId() != null) {
                    ProductVariant variant = productVariantRepository.findById(itemReq.getVariantId())
                            .orElseThrow(() -> new RuntimeException("商品变体不存在"));
                    orderItem.setVariant(variant);
                }
                orderItem.setProductName(itemReq.getProductName());
                orderItem.setCover(itemReq.getCover());
                orderItem.setPrice(itemReq.getPrice());
                orderItem.setQuantity(itemReq.getQuantity());
                orderItem.setSelectedColor(itemReq.getSelectedColor());
                orderItem.setSelectedSize(itemReq.getSelectedSize());

                BigDecimal subtotal = itemReq.getPrice()
                        .multiply(BigDecimal.valueOf(itemReq.getQuantity()));
                orderItem.setSubtotal(subtotal);
                totalAmount = totalAmount.add(subtotal);
                orderItems.add(orderItem);

                productService.updateProductStock(product.getId(), itemReq.getQuantity());
            }

            order.setTotalAmount(totalAmount);
            order.setDiscountAmount(BigDecimal.ZERO);
            order.setShippingFee(BigDecimal.ZERO);
            order.setFinalAmount(totalAmount);
            order.setItems(orderItems);

            Order savedOrder = orderRepository.save(order);
            orderDTOs.add(convertToDTO(savedOrder, Collections.emptyMap()));
        }

        return orderDTOs;
    }

    // ========== 立即购买（单个商品）==========
    @Transactional
    public OrderDTO createOrderDirect(Long userId, Long productId, Integer quantity,
                                      String selectedColor, String selectedSize, Long variantId,
                                      Long addressId, String paymentMethod) {
        addressRepository.findById(addressId)
                .orElseThrow(() -> new RuntimeException("地址不存在"));

        Product product = productRepository.findById(productId)
                .orElseThrow(() -> new RuntimeException("商品不存在"));
        if (product.getStock() < quantity) {
            throw new RuntimeException("商品 " + product.getName() + " 库存不足");
        }

        ShopInfo shop = shopInfoRepository.findById(product.getShopId())
                .orElseThrow(() -> new RuntimeException("店铺不存在"));

        Order order = new Order();
        order.setUserId(userId);
        order.setShopId(shop.getId());
        order.setShopName(shop.getShopName());
        order.setAddressId(addressId);
        order.setPaymentMethod(PaymentMethod.valueOf(paymentMethod));

        String trimmedPaymentMethod = paymentMethod != null ? paymentMethod.trim() : "";
        if ("COD".equalsIgnoreCase(trimmedPaymentMethod)) {
            order.setStatus(OrderStatus.PENDING);
            order.setExpiredAt(LocalDateTime.now().plusDays(7));
            log.info("COD订单创建（立即购买），订单号：{}，状态：PENDING，过期时间：{}", order.getOrderNumber(), order.getExpiredAt());
        } else {
            log.info("非COD订单（立即购买），支付方式：{}", paymentMethod);
        }

        OrderItem orderItem = new OrderItem();
        orderItem.setOrder(order);
        orderItem.setProduct(product);
        if (variantId != null) {
            ProductVariant variant = productVariantRepository.findById(variantId)
                    .orElseThrow(() -> new RuntimeException("商品变体不存在"));
            orderItem.setVariant(variant);
        }
        orderItem.setProductName(product.getName());
        orderItem.setCover(product.getCover());
        orderItem.setPrice(product.getPrice());
        orderItem.setQuantity(quantity);
        orderItem.setSelectedColor(selectedColor);
        orderItem.setSelectedSize(selectedSize);

        BigDecimal subtotal = product.getPrice()
                .multiply(BigDecimal.valueOf(quantity));
        orderItem.setSubtotal(subtotal);

        order.setTotalAmount(subtotal);
        order.setDiscountAmount(BigDecimal.ZERO);
        order.setShippingFee(BigDecimal.ZERO);
        order.setFinalAmount(subtotal);

        List<OrderItem> orderItems = new ArrayList<>();
        orderItems.add(orderItem);
        order.setItems(orderItems);

        Order savedOrder = orderRepository.save(order);
        productService.updateProductStock(productId, quantity);

        return convertToDTO(savedOrder, Collections.emptyMap());
    }

    // ========== 批量获取用户名映射 ==========
    private Map<Long, String> getUserNameMap(Collection<Long> userIds) {
        if (userIds == null || userIds.isEmpty()) {
            return Collections.emptyMap();
        }
        List<Long> distinctIds = userIds.stream().distinct().collect(Collectors.toList());
        List<User> users = userRepository.findAllById(distinctIds);
        return users.stream()
                .collect(Collectors.toMap(
                        User::getId,
                        user -> {
                            String name = user.getUsername();
                            return name != null && !name.isEmpty() ? name : "--";
                        },
                        (oldVal, newVal) -> oldVal
                ));
    }

    // ========== 用户订单查询（分页）==========
    @Transactional(readOnly = true)
    public Page<OrderDTO> getUserOrders(Long userId, Pageable pageable) {
        Page<Order> orderPage = orderRepository.findByUserId(userId, pageable);
        if (orderPage.isEmpty()) {
            return new PageImpl<>(Collections.emptyList(), pageable, 0);
        }

        List<Long> orderIds = orderPage.getContent().stream()
                .map(Order::getId)
                .collect(Collectors.toList());
        List<Order> fullOrders = orderRepository.findByIdIn(orderIds);

        Set<Long> allUserIds = fullOrders.stream()
                .map(Order::getUserId)
                .collect(Collectors.toSet());
        Map<Long, String> userNameMap = getUserNameMap(allUserIds);

        Map<Long, Order> orderMap = fullOrders.stream()
                .collect(Collectors.toMap(Order::getId, Function.identity()));

        List<OrderDTO> dtos = orderPage.getContent().stream()
                .map(o -> orderMap.get(o.getId()))
                .map(order -> convertToDTO(order, userNameMap))
                .collect(Collectors.toList());

        return new PageImpl<>(dtos, pageable, orderPage.getTotalElements());
    }

    @Transactional(readOnly = true)
    public Page<OrderDTO> getUserOrdersByStatus(Long userId, OrderStatus status, Pageable pageable) {
        Page<Order> orderPage = orderRepository.findByUserIdAndStatus(userId, status, pageable);
        if (orderPage.isEmpty()) {
            return new PageImpl<>(Collections.emptyList(), pageable, 0);
        }

        List<Long> orderIds = orderPage.getContent().stream()
                .map(Order::getId)
                .collect(Collectors.toList());
        List<Order> fullOrders = orderRepository.findByIdIn(orderIds);

        Set<Long> allUserIds = fullOrders.stream()
                .map(Order::getUserId)
                .collect(Collectors.toSet());
        Map<Long, String> userNameMap = getUserNameMap(allUserIds);

        Map<Long, Order> orderMap = fullOrders.stream()
                .collect(Collectors.toMap(Order::getId, Function.identity()));

        List<OrderDTO> dtos = orderPage.getContent().stream()
                .map(o -> orderMap.get(o.getId()))
                .map(order -> convertToDTO(order, userNameMap))
                .collect(Collectors.toList());

        return new PageImpl<>(dtos, pageable, orderPage.getTotalElements());
    }

    // ========== 商家订单查询 ==========
    @Transactional(readOnly = true)
    public Page<OrderDTO> getMerchantOrders(Long merchantId, OrderStatus status, Pageable pageable) {
        ShopInfo shop = shopInfoRepository.findByUserId(merchantId)
                .orElseThrow(() -> new RuntimeException("该商家未开通店铺"));

        Page<Order> orderPage;
        if (status == null) {
            orderPage = orderRepository.findByShopId(shop.getId(), pageable);
        } else {
            orderPage = orderRepository.findByShopIdAndStatus(shop.getId(), status, pageable);
        }

        if (orderPage.isEmpty()) {
            return new PageImpl<>(Collections.emptyList(), pageable, 0);
        }

        List<Long> orderIds = orderPage.getContent().stream()
                .map(Order::getId)
                .collect(Collectors.toList());
        List<Order> fullOrders = orderRepository.findByIdIn(orderIds);

        Set<Long> allUserIds = fullOrders.stream()
                .map(Order::getUserId)
                .collect(Collectors.toSet());
        Map<Long, String> userNameMap = getUserNameMap(allUserIds);

        Map<Long, Order> orderMap = fullOrders.stream()
                .collect(Collectors.toMap(Order::getId, Function.identity()));

        List<OrderDTO> dtos = orderPage.getContent().stream()
                .map(o -> orderMap.get(o.getId()))
                .map(order -> convertToDTO(order, userNameMap))
                .collect(Collectors.toList());

        return new PageImpl<>(dtos, pageable, orderPage.getTotalElements());
    }

    // ========== 订单详情 ==========
    @Transactional(readOnly = true)
    public OrderDTO getOrderById(Long orderId) {
        Order order = orderRepository.findById(orderId)
                .orElseThrow(() -> new RuntimeException("订单不存在"));
        Map<Long, String> userNameMap = getUserNameMap(Collections.singleton(order.getUserId()));
        return convertToDTO(order, userNameMap);
    }

    // ========== 支付 ==========
    @Transactional
    public OrderDTO payOrder(String orderNumber, String paymentStatus) {
        log.info("支付处理：订单号 = {}, paymentStatus = {}", orderNumber, paymentStatus);

        Order order = orderRepository.findByOrderNumber(orderNumber)
                .orElseThrow(() -> new RuntimeException("订单不存在"));

        // ========== 幂等性检查：若订单已支付或已完成，直接返回 ==========
        if (order.getStatus() == OrderStatus.PAID || order.getStatus() == OrderStatus.COMPLETED) {
            log.warn("订单 {} 已支付（状态：{}），无需重复处理", orderNumber, order.getStatus());
            return convertToDTO(order, getUserNameMap(Collections.singleton(order.getUserId())));
        }

        if (order.getPaymentMethod() == PaymentMethod.COD && order.getStatus() == OrderStatus.WAITING_PAYMENT) {
            // 货到付款确认收货后的支付：允许支付
            log.info("COD订单待付款状态，允许支付");
        } else if (order.getPaymentMethod() == PaymentMethod.COD && order.getStatus() == OrderStatus.PENDING) {
            // 理论上COD未发货前不应支付，但若用户提前支付也可处理（转为待发货）
            log.warn("COD订单在待支付状态收到支付请求，将转为待发货");
        } else if (order.getPaymentMethod() != PaymentMethod.COD && order.getStatus() != OrderStatus.PENDING) {
            throw new RuntimeException("订单状态不可支付，当前状态：" + order.getStatus());
        }

        order.setPaymentStatus(paymentStatus);
        order.setPaymentTime(LocalDateTime.now());

        if (order.getPaymentMethod() == PaymentMethod.COD && order.getStatus() == OrderStatus.WAITING_PAYMENT) {
            // 确认收货后的COD订单支付完成 -> 直接变为已完成
            order.setStatus(OrderStatus.COMPLETED);
            order.setCompletedAt(LocalDateTime.now());
            log.info("COD订单 {} 支付完成，状态更新为 COMPLETED", orderNumber);
        } else {
            // 普通订单或提前支付的COD订单 -> 变为待发货
            order.setStatus(OrderStatus.PAID);
            log.info("订单 {} 支付成功，状态更新为 PAID", orderNumber);
        }

        // 只有支付成功后（非COD提前支付）才更新店铺统计
        if (order.getStatus() == OrderStatus.PAID || order.getStatus() == OrderStatus.COMPLETED) {
            updateShopStats(order.getShopId(), order.getFinalAmount());
        }

        notificationService.createNotification(
                order.getUserId(),
                "订单支付成功",
                "您的订单 " + order.getOrderNumber() + " 已支付成功。",
                "transaction",
                "/orders/" + order.getId()
        );

        return convertToDTO(orderRepository.save(order), getUserNameMap(Collections.singleton(order.getUserId())));
    }

    private void updateShopStats(Long shopId, BigDecimal orderAmount) {
        shopInfoRepository.findById(shopId).ifPresent(shop -> {
            shop.setTotalOrders(shop.getTotalOrders() + 1);
            shop.setTotalRevenue(shop.getTotalRevenue().add(orderAmount));
            shopInfoRepository.save(shop);
        });
    }

    // ========== 取消订单 ==========
    @Transactional
    public OrderDTO cancelOrder(Long orderId) {
        Order order = orderRepository.findById(orderId)
                .orElseThrow(() -> new RuntimeException("订单不存在"));

        if (order.getStatus() != OrderStatus.PENDING) {
            throw new RuntimeException("订单无法取消");
        }

        order.setStatus(OrderStatus.CANCELLED);
        order.setCancelledAt(LocalDateTime.now());

        for (OrderItem item : order.getItems()) {
            productService.increaseStock(item.getProduct().getId(), item.getQuantity());
        }

        return convertToDTO(orderRepository.save(order), getUserNameMap(Collections.singleton(order.getUserId())));
    }

    // ========== 确认收货 ==========
    @Transactional
    public OrderDTO confirmReceipt(Long orderId) {
        Order order = orderRepository.findById(orderId)
                .orElseThrow(() -> new RuntimeException("订单不存在"));

        if (order.getStatus() != OrderStatus.SHIPPED) {
            throw new RuntimeException("订单状态不可确认收货，当前状态：" + order.getStatus());
        }

        if (order.getPaymentMethod() == PaymentMethod.COD) {
            order.setStatus(OrderStatus.WAITING_PAYMENT);
            order.setExpiredAt(LocalDateTime.now().plusHours(24));
            log.info("COD订单 {} 确认收货，状态变更为 WAITING_PAYMENT，需在 {} 前完成支付", order.getOrderNumber(), order.getExpiredAt());
        } else {
            order.setStatus(OrderStatus.COMPLETED);
            order.setCompletedAt(LocalDateTime.now());
            log.info("普通订单 {} 确认收货，状态变更为 COMPLETED", order.getOrderNumber());
        }

        return convertToDTO(orderRepository.save(order), getUserNameMap(Collections.singleton(order.getUserId())));
    }

    // ========== 发货 ==========
    @Transactional
    public OrderDTO shipOrder(Long orderId, Long merchantId, ShipRequest request) {
        Order order = orderRepository.findById(orderId)
                .orElseThrow(() -> new RuntimeException("订单不存在"));

        ShopInfo shop = shopInfoRepository.findById(order.getShopId())
                .orElseThrow(() -> new RuntimeException("店铺不存在"));
        if (!shop.getUserId().equals(merchantId)) {
            throw new RuntimeException("无权操作此订单");
        }

        boolean isCodPending = order.getPaymentMethod() == PaymentMethod.COD && order.getStatus() == OrderStatus.PENDING;
        if (order.getStatus() != OrderStatus.PAID && !isCodPending) {
            throw new RuntimeException("只有已支付订单或货到付款订单可以发货");
        }

        order.setStatus(OrderStatus.SHIPPED);
        order.setShippingCompany(request.getShippingCompany());
        order.setTrackingNumber(request.getTrackingNumber());
        order.setShippedAt(LocalDateTime.now());

        notificationService.createNotification(
                order.getUserId(),
                "订单已发货",
                "您的订单 " + order.getOrderNumber() + " 已通过 " + request.getShippingCompany() + " 发出，运单号：" + request.getTrackingNumber(),
                "transaction",
                "/orders/" + order.getId()
        );

        return convertToDTO(orderRepository.save(order), getUserNameMap(Collections.singleton(order.getUserId())));
    }

    // ========== 用户申请退款 ==========
    @Transactional
    public OrderDTO applyRefund(Long orderId, Long userId, RefundApplyRequest request) {
        Order order = orderRepository.findById(orderId)
                .orElseThrow(() -> new RuntimeException("订单不存在"));

        if (!order.getUserId().equals(userId)) {
            throw new RuntimeException("无权操作此订单");
        }

        if (order.getStatus() != OrderStatus.COMPLETED && order.getStatus() != OrderStatus.SHIPPED) {
            throw new RuntimeException("当前订单状态不可申请退款");
        }

        if (!"none".equals(order.getRefundStatus())) {
            throw new RuntimeException("已有退款申请在处理中");
        }

        order.setRefundStatus("applying");
        order.setRefundReason(request.getReason());
        order.setRefundAmount(request.getAmount());

        return convertToDTO(orderRepository.save(order), getUserNameMap(Collections.singleton(order.getUserId())));
    }

    // ========== 商家处理退款 ==========
    @Transactional
    public OrderDTO processRefund(Long orderId, Long merchantId, RefundProcessRequest request) {
        Order order = orderRepository.findById(orderId)
                .orElseThrow(() -> new RuntimeException("订单不存在"));

        ShopInfo shop = shopInfoRepository.findById(order.getShopId())
                .orElseThrow(() -> new RuntimeException("店铺不存在"));
        if (!shop.getUserId().equals(merchantId)) {
            throw new RuntimeException("无权操作此订单");
        }

        if (!"applying".equals(order.getRefundStatus())) {
            throw new RuntimeException("没有待处理的退款申请");
        }

        if (request.isApprove()) {
            order.setStatus(OrderStatus.REFUNDED);
            order.setRefundStatus("refunded");
            order.setRefundTime(LocalDateTime.now());

            for (OrderItem item : order.getItems()) {
                productService.increaseStock(item.getProduct().getId(), item.getQuantity());
            }

            shop.setTotalRevenue(shop.getTotalRevenue().subtract(order.getFinalAmount()));
            shopInfoRepository.save(shop);
        } else {
            order.setRefundStatus("rejected");
        }

        return convertToDTO(orderRepository.save(order), getUserNameMap(Collections.singleton(order.getUserId())));
    }

    // ========== 定时任务：超时自动取消（仅针对PENDING状态） ==========
    @Scheduled(fixedRate = 60000)
    @Transactional
    public void cancelExpiredOrders() {
        List<Order> expiredOrders = orderRepository.findExpiredOrders(LocalDateTime.now());
        for (Order order : expiredOrders) {
            if (order.getStatus() == OrderStatus.PENDING) {
                order.setStatus(OrderStatus.CANCELLED);
                order.setCancelledAt(LocalDateTime.now());
                for (OrderItem item : order.getItems()) {
                    productService.increaseStock(item.getProduct().getId(), item.getQuantity());
                }
                log.info("订单 {} 因超时自动取消", order.getOrderNumber());
            } else if (order.getStatus() == OrderStatus.WAITING_PAYMENT) {
                log.info("订单 {} 处于 WAITING_PAYMENT 状态已过期，未支付，可考虑取消", order.getOrderNumber());
            }
        }
        orderRepository.saveAll(expiredOrders);
    }

    // ========== 修复历史错误订单（COD订单状态为PENDING） - 已停用自动修复，保留手动调用 ==========
    @Transactional
    public int fixCodOrders() {
        log.warn("fixCodOrders 方法被调用，但新逻辑下不应再执行自动转换");
        return 0;
    }

    // ========== 重新生成订单号（测试用）==========
    @Transactional
    public OrderDTO regenerateOrderNumber(Long orderId) {
        Order order = orderRepository.findById(orderId)
                .orElseThrow(() -> new RuntimeException("订单不存在"));
        String newOrderNumber = generateNewOrderNumber();
        order.setOrderNumber(newOrderNumber);
        return convertToDTO(orderRepository.save(order), getUserNameMap(Collections.singleton(order.getUserId())));
    }

    // ========== 生成订单号 ==========
    private String generateNewOrderNumber() {
        LocalDateTime now = LocalDateTime.now();
        String timestamp = now.format(DateTimeFormatter.ofPattern("yyyyMMddHHmmss"));
        int randomSeq = (int) (Math.random() * 10000);
        return "ORD" + timestamp + String.format("%04d", randomSeq);
    }

    // ========== 修复历史订单缺失订单号 ==========
    @Transactional
    public int fixMissingOrderNumbers() {
        List<Order> ordersWithNullNumber = orderRepository.findByOrderNumberIsNull();
        for (Order order : ordersWithNullNumber) {
            String newOrderNumber = generateNewOrderNumber();
            order.setOrderNumber(newOrderNumber);
        }
        orderRepository.saveAll(ordersWithNullNumber);
        return ordersWithNullNumber.size();
    }

    // ========== DTO转换（带用户名映射）==========
    private OrderDTO convertToDTO(Order order, Map<Long, String> userNameMap) {
        OrderDTO dto = new OrderDTO();
        dto.setId(order.getId());
        dto.setOrderNumber(order.getOrderNumber());
        dto.setTotalAmount(order.getTotalAmount());
        dto.setDiscountAmount(order.getDiscountAmount());
        dto.setShippingFee(order.getShippingFee());
        dto.setFinalAmount(order.getFinalAmount());
        dto.setStatus(order.getStatus());
        dto.setPaymentMethod(order.getPaymentMethod());
        dto.setPaymentStatus(order.getPaymentStatus());
        dto.setPaymentTime(order.getPaymentTime());
        dto.setCreatedAt(order.getCreatedAt());
        dto.setExpiredAt(order.getExpiredAt());

        dto.setShopId(order.getShopId());
        dto.setShopName(order.getShopName());

        dto.setTrackingNumber(order.getTrackingNumber());
        dto.setShippingCompany(order.getShippingCompany());
        dto.setShippedAt(order.getShippedAt());

        dto.setRefundStatus(order.getRefundStatus());
        dto.setRefundReason(order.getRefundReason());
        dto.setRefundAmount(order.getRefundAmount());
        dto.setRefundTime(order.getRefundTime());

        dto.setUserName(userNameMap.getOrDefault(order.getUserId(), "--"));

        if (order.getAddressId() != null) {
            addressRepository.findById(order.getAddressId()).ifPresent(address -> {
                ShippingAddressDTO addressDTO = new ShippingAddressDTO();
                addressDTO.setId(address.getId());
                addressDTO.setName(address.getName());
                addressDTO.setPhone(address.getPhone());
                addressDTO.setProvince(address.getProvince());
                addressDTO.setCity(address.getCity());
                addressDTO.setDistrict(address.getDistrict());
                addressDTO.setDetail(address.getDetail());
                addressDTO.setIsDefault(address.getIsDefault());
                dto.setShippingAddress(addressDTO);
            });
        }

        if (order.getItems() != null) {
            List<OrderItemDTO> items = order.getItems().stream()
                    .map(this::convertToItemDTO)
                    .collect(Collectors.toList());
            dto.setItems(items);
        }

        return dto;
    }

    private OrderItemDTO convertToItemDTO(OrderItem item) {
        OrderItemDTO itemDTO = new OrderItemDTO();
        itemDTO.setId(item.getId());
        itemDTO.setProductId(item.getProduct() != null ? item.getProduct().getId() : null);
        itemDTO.setProductName(item.getProductName());
        itemDTO.setCover(item.getCover());
        itemDTO.setPrice(item.getPrice());
        itemDTO.setQuantity(item.getQuantity());
        itemDTO.setSelectedColor(item.getSelectedColor());
        itemDTO.setSelectedSize(item.getSelectedSize());
        itemDTO.setSubtotal(item.getSubtotal());
        return itemDTO;
    }

    private OrderDTO convertToDTO(Order order) {
        return convertToDTO(order, Collections.emptyMap());
    }

    // ========== Dashboard 统计方法 ==========
    public OrderStatsDTO getOrderStats(LocalDateTime start, LocalDateTime end) {
        List<Object[]> stats = orderRepository.getOrderStatsByDateRange(start, end);
        if (stats.isEmpty()) {
            return new OrderStatsDTO(0L, BigDecimal.ZERO);
        }
        Object[] row = stats.get(0);
        long count = ((Number) row[0]).longValue();
        BigDecimal revenue = (BigDecimal) row[1];
        return new OrderStatsDTO(count, revenue);
    }

    public List<ChartDataDTO> getRevenueDistribution(LocalDateTime start, LocalDateTime end) {
        List<Object[]> results = orderRepository.getRevenueDistribution(start, end);
        List<ChartDataDTO> distribution = new ArrayList<>();
        for (Object[] row : results) {
            PaymentMethod paymentMethodEnum = (PaymentMethod) row[0];
            String paymentMethod = paymentMethodEnum.name();
            BigDecimal amount = (BigDecimal) row[1];
            distribution.add(new ChartDataDTO(paymentMethod, amount));
        }
        return distribution;
    }

    public List<ActivityDTO> getRecentOrderActivities(int limit) {
        List<OrderStatus> statuses = Arrays.asList(OrderStatus.PAID, OrderStatus.COMPLETED, OrderStatus.SHIPPED);
        Pageable pageable = PageRequest.of(0, limit, Sort.by("createdAt").descending());
        Page<Order> orderPage = orderRepository.findByStatusIn(statuses, pageable);
        if (orderPage.isEmpty()) {
            return Collections.emptyList();
        }
        List<Long> orderIds = orderPage.getContent().stream()
                .map(Order::getId)
                .collect(Collectors.toList());
        List<Order> fullOrders = orderRepository.findByIdIn(orderIds);
        Map<Long, Order> orderMap = fullOrders.stream()
                .collect(Collectors.toMap(Order::getId, Function.identity()));

        List<ActivityDTO> activities = new ArrayList<>();
        for (Order order : orderPage.getContent()) {
            Order fullOrder = orderMap.get(order.getId());
            if (fullOrder == null) continue;
            ActivityDTO dto = new ActivityDTO();
            dto.setTime(fullOrder.getCreatedAt() != null ? fullOrder.getCreatedAt().toString() : "");
            String userName = getUserName(fullOrder.getUserId());
            dto.setUser(userName);
            dto.setAction("购买商品");
            String details = fullOrder.getItems().stream()
                    .map(OrderItem::getProductName)
                    .collect(Collectors.joining(", "));
            dto.setDetails(details);
            dto.setStatus(fullOrder.getStatus().name());
            activities.add(dto);
        }
        return activities;
    }

    private String getUserName(Long userId) {
        return userRepository.findById(userId)
                .map(User::getUsername)
                .orElse("--");
    }
}