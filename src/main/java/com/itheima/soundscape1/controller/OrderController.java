package com.itheima.soundscape1.controller;

import com.itheima.soundscape1.dto.*;
import com.itheima.soundscape1.entry.OrderStatus;
import com.itheima.soundscape1.service.OrderService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/orders")
@CrossOrigin
public class OrderController {

    @Autowired
    private OrderService orderService;

    // ========== 购物车下单（返回多个订单）==========
    @PostMapping("/create")
    public ResponseEntity<Map<String, Object>> createOrder(
            @RequestParam Long userId,
            @RequestBody List<Long> cartItemIds,
            @RequestParam Long addressId,
            @RequestParam String paymentMethod) {

        List<OrderDTO> orders = orderService.createOrder(userId, cartItemIds, addressId, paymentMethod);
        Map<String, Object> result = new HashMap<>();
        result.put("success", true);
        result.put("orders", orders);
        result.put("count", orders.size());
        return ResponseEntity.ok(result);
    }

    // ========== 前端直接下单（返回多个订单）==========
    @PostMapping("/create-from-frontend")
    public ResponseEntity<Map<String, Object>> createOrderFromFrontend(@RequestBody FrontendOrderRequest request) {
        List<OrderDTO> orders = orderService.createOrderFromFrontend(request);
        Map<String, Object> result = new HashMap<>();
        result.put("success", true);
        result.put("orders", orders);
        result.put("count", orders.size());
        return ResponseEntity.ok(result);
    }

    // ========== 立即购买（单个订单）==========
    @PostMapping("/create-direct")
    public ResponseEntity<OrderDTO> createOrderDirect(
            @RequestParam Long userId,
            @RequestParam Long productId,
            @RequestParam Integer quantity,
            @RequestParam(required = false) String selectedColor,
            @RequestParam(required = false) String selectedSize,
            @RequestParam(required = false) Long variantId,
            @RequestParam Long addressId,
            @RequestParam String paymentMethod) {
        OrderDTO order = orderService.createOrderDirect(userId, productId, quantity,
                selectedColor, selectedSize, variantId, addressId, paymentMethod);
        return ResponseEntity.ok(order);
    }

    // ========== 用户订单查询 ==========
    @GetMapping("/user/{userId}")
    public PageResult<OrderDTO> getUserOrders(
            @PathVariable Long userId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size) {
        Pageable pageable = PageRequest.of(page, size, Sort.by("createdAt").descending());
        Page<OrderDTO> orderPage = orderService.getUserOrders(userId, pageable);
        return PageResult.of(orderPage);
    }

    @GetMapping("/user/{userId}/status/{status}")
    public PageResult<OrderDTO> getUserOrdersByStatus(
            @PathVariable Long userId,
            @PathVariable OrderStatus status,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size) {
        Pageable pageable = PageRequest.of(page, size, Sort.by("createdAt").descending());
        Page<OrderDTO> orderPage = orderService.getUserOrdersByStatus(userId, status, pageable);
        return PageResult.of(orderPage);
    }

    // ========== 订单详情 ==========
    @GetMapping("/{id}")
    public OrderDTO getOrderById(@PathVariable Long id) {
        return orderService.getOrderById(id);
    }

    // ========== 商家订单查询（商家后台）==========
    @GetMapping("/merchant")
    public ResponseEntity<PageResult<OrderDTO>> getMerchantOrders(
            @RequestParam Long merchantId,
            @RequestParam(required = false) OrderStatus status,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size) {
        Pageable pageable = PageRequest.of(page, size, Sort.by("createdAt").descending());
        Page<OrderDTO> orderPage = orderService.getMerchantOrders(merchantId, status, pageable);
        return ResponseEntity.ok(PageResult.of(orderPage));
    }

    // ========== 支付 ==========
    @PutMapping("/{orderNumber}/pay")
    public ResponseEntity<?> payOrder(
            @PathVariable String orderNumber,
            @RequestParam String paymentStatus) {
        try {
            OrderDTO orderDTO = orderService.payOrder(orderNumber, paymentStatus);
            return ResponseEntity.ok(orderDTO);
        } catch (RuntimeException e) {
            // 统一返回错误信息，前端可根据 HTTP 状态码 400 及 body 内容处理
            Map<String, Object> errorResponse = new HashMap<>();
            errorResponse.put("success", false);
            errorResponse.put("message", e.getMessage());
            return ResponseEntity.badRequest().body(errorResponse);
        }
    }

    // ========== 取消订单 ==========
    @PutMapping("/{id}/cancel")
    public OrderDTO cancelOrder(@PathVariable Long id) {
        return orderService.cancelOrder(id);
    }

    // ========== 确认收货 ==========
    @PutMapping("/{id}/confirm")
    public OrderDTO confirmReceipt(@PathVariable Long id) {
        return orderService.confirmReceipt(id);
    }

    // ========== 发货 ==========
    @PostMapping("/{orderId}/ship")
    public ResponseEntity<OrderDTO> shipOrder(
            @PathVariable Long orderId,
            @RequestParam Long merchantId,
            @RequestBody ShipRequest request) {
        OrderDTO orderDTO = orderService.shipOrder(orderId, merchantId, request);
        return ResponseEntity.ok(orderDTO);
    }

    // ========== 用户申请退款 ==========
    @PostMapping("/{orderId}/refund-apply")
    public ResponseEntity<OrderDTO> applyRefund(
            @PathVariable Long orderId,
            @RequestParam Long userId,
            @RequestBody RefundApplyRequest request) {
        OrderDTO orderDTO = orderService.applyRefund(orderId, userId, request);
        return ResponseEntity.ok(orderDTO);
    }

    // ========== 商家处理退款 ==========
    @PostMapping("/{orderId}/refund-process")
    public ResponseEntity<OrderDTO> processRefund(
            @PathVariable Long orderId,
            @RequestParam Long merchantId,
            @RequestBody RefundProcessRequest request) {
        OrderDTO orderDTO = orderService.processRefund(orderId, merchantId, request);
        return ResponseEntity.ok(orderDTO);
    }

    // ========== 重新生成订单号（测试）==========
    @PostMapping("/regenerate/{orderId}")
    public OrderDTO regenerateOrderNumber(@PathVariable Long orderId) {
        return orderService.regenerateOrderNumber(orderId);
    }
}