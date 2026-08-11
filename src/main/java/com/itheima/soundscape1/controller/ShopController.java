package com.itheima.soundscape1.controller;

import com.itheima.soundscape1.dto.DeliveryMethodsUpdateRequest;
import com.itheima.soundscape1.service.ShopService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.Map;

@RestController
@RequestMapping("/api/shop")
public class ShopController {

    @Autowired
    private ShopService shopService;

    /**
     * 申请开店（商家用户才能申请）
     * POST /api/shop/apply
     */
    @PostMapping("/apply")
    public ResponseEntity<Map<String, Object>> applyForShop(
            @RequestParam Long userId,
            @RequestParam String shopName) {

        Map<String, Object> result = shopService.applyForShop(userId, shopName);
        return ResponseEntity.ok(result);
    }

    /**
     * 查询申请状态
     * GET /api/shop/apply/status
     */
    @GetMapping("/apply/status")
    public ResponseEntity<Map<String, Object>> getApplyStatus(@RequestParam Long userId) {
        Map<String, Object> result = shopService.getApplyStatus(userId);
        return ResponseEntity.ok(result);
    }

    /**
     * 获取店铺信息
     * GET /api/shop/info
     */
    @GetMapping("/info")
    public ResponseEntity<Map<String, Object>> getShopInfo(@RequestParam Long userId) {
        Map<String, Object> result = shopService.getShopInfo(userId);
        return ResponseEntity.ok(result);
    }

    /**
     * 获取商家统计
     * GET /api/shop/stats
     */
    @GetMapping("/stats")
    public ResponseEntity<Map<String, Object>> getMerchantStats(@RequestParam Long userId) {
        Map<String, Object> result = shopService.getMerchantStats(userId);
        return ResponseEntity.ok(result);
    }

    /**
     * 获取用户是否已申请开店 - 简化版
     * GET /api/shop/has-apply
     */
    @GetMapping("/has-apply")
    public ResponseEntity<Map<String, Object>> hasApply(@RequestParam Long userId) {
        Map<String, Object> result = shopService.checkHasApply(userId);
        return ResponseEntity.ok(result);
    }

    /**
     * 管理员：获取申请列表
     * GET /api/shop/admin/apply-list
     */
    @GetMapping("/admin/apply-list")
    public ResponseEntity<Map<String, Object>> getApplyList(
            @RequestParam(required = false) String status) {
        Map<String, Object> result = shopService.getApplyList(status);
        return ResponseEntity.ok(result);
    }

    /**
     * 管理员：批准申请
     * POST /api/shop/admin/approve
     */
    @PostMapping("/admin/approve")
    public ResponseEntity<Map<String, Object>> approveApply(
            @RequestParam Long applyId,
            @RequestParam(required = false) String adminRemark) {
        Map<String, Object> result = shopService.approveApply(applyId, adminRemark);
        return ResponseEntity.ok(result);
    }

    /**
     * 管理员：拒绝申请
     * POST /api/shop/admin/reject
     */
    @PostMapping("/admin/reject")
    public ResponseEntity<Map<String, Object>> rejectApply(
            @RequestParam Long applyId,
            @RequestParam(required = false) String adminRemark) {
        Map<String, Object> result = shopService.rejectApply(applyId, adminRemark);
        return ResponseEntity.ok(result);
    }

    /**
     * 管理员：获取系统统计
     * GET /api/shop/admin/system-stats
     */
    @GetMapping("/admin/system-stats")
    public ResponseEntity<Map<String, Object>> getSystemStats() {
        Map<String, Object> result = shopService.getSystemStats();
        return ResponseEntity.ok(result);
    }

    /**
     * 管理员：获取所有店铺
     * GET /api/shop/admin/all-shops
     */
    @GetMapping("/admin/all-shops")
    public ResponseEntity<Map<String, Object>> getAllShops() {
        Map<String, Object> result = shopService.getAllShops();
        return ResponseEntity.ok(result);
    }

    /**
     * 管理员：关闭店铺
     * POST /api/shop/admin/close-shop
     */
    @PostMapping("/admin/close-shop")
    public ResponseEntity<Map<String, Object>> closeShop(
            @RequestParam Long shopId,
            @RequestParam(required = false) String closeReason,
            @RequestParam(required = false) String expectedReopenTime) {
        Map<String, Object> result = shopService.closeShop(shopId, closeReason, expectedReopenTime);
        return ResponseEntity.ok(result);
    }

    /**
     * 管理员：开启店铺
     * POST /api/shop/admin/open-shop
     */
    @PostMapping("/admin/open-shop")
    public ResponseEntity<Map<String, Object>> openShop(@RequestParam Long shopId) {
        Map<String, Object> result = shopService.openShop(shopId);
        return ResponseEntity.ok(result);
    }

    /**
     * 根据店铺名称获取商品列表
     * GET /api/shop/products
     */
    @GetMapping("/products")
    public ResponseEntity<Map<String, Object>> getShopProducts(
            @RequestParam String shopName,
            @RequestParam(defaultValue = "0") Integer page,
            @RequestParam(defaultValue = "12") Integer size) {

        Map<String, Object> result = shopService.getShopProducts(shopName, page, size);
        return ResponseEntity.ok(result);
    }

    /**
     * 获取店铺统计信息
     * GET /api/shop/stats/{shopId}
     */
    @GetMapping("/stats/{shopId}")
    public ResponseEntity<Map<String, Object>> getShopStats(@PathVariable Long shopId) {
        Map<String, Object> result = shopService.getShopStats(shopId);
        return ResponseEntity.ok(result);
    }

    /**
     * 更新店铺配送方式（新增接口）
     * PUT /api/shop/delivery-methods
     */
    @PutMapping("/delivery-methods")
    public ResponseEntity<Map<String, Object>> updateDeliveryMethods(@RequestBody DeliveryMethodsUpdateRequest request) {
        if (request.getUserId() == null) {
            Map<String, Object> error = new HashMap<>();
            error.put("success", false);
            error.put("message", "用户ID不能为空");
            return ResponseEntity.badRequest().body(error);
        }
        Map<String, Object> result = shopService.updateDeliveryMethods(request.getUserId(), request.getDeliveryMethods());
        return ResponseEntity.ok(result);
    }
}