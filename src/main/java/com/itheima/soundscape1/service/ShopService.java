package com.itheima.soundscape1.service;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.itheima.soundscape1.entry.ShopApply;
import com.itheima.soundscape1.entry.ShopInfo;
import com.itheima.soundscape1.entry.User;
import com.itheima.soundscape1.entry.Product;
import com.itheima.soundscape1.repository.ShopApplyRepository;
import com.itheima.soundscape1.repository.ShopInfoRepository;
import com.itheima.soundscape1.repository.UserRepository;
import com.itheima.soundscape1.repository.ProductRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.*;
import java.util.stream.Collectors;

@Service
public class ShopService {

    private static final Logger log = LoggerFactory.getLogger(ShopService.class);

    @Autowired
    private ShopApplyRepository shopApplyRepository;

    @Autowired
    private ShopInfoRepository shopInfoRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private ProductRepository productRepository;

    @Autowired
    private ObjectMapper objectMapper; // 用于 JSON 处理

    /**
     * 检查用户是否有申请记录（简化版）
     */
    public Map<String, Object> checkHasApply(Long userId) {
        Map<String, Object> result = new HashMap<>();

        try {
            // 检查用户是否有任何申请记录
            List<ShopApply> applies = shopApplyRepository.findLatestByUserId(userId);
            boolean hasApply = !applies.isEmpty();

            result.put("success", true);
            result.put("hasApply", hasApply);

            // 如果有申请，返回基本信息
            if (hasApply) {
                ShopApply latestApply = applies.get(0);
                result.put("applyId", latestApply.getId());
                result.put("shopName", latestApply.getShopName());
                result.put("status", latestApply.getStatus());
            }

        } catch (Exception e) {
            e.printStackTrace();
            result.put("success", false);
            result.put("message", "查询失败：" + e.getMessage());
        }

        return result;
    }

    /**
     * 用户申请开店（商家用户才能申请开店）
     */
    @Transactional
    public Map<String, Object> applyForShop(Long userId, String shopName) {
        Map<String, Object> result = new HashMap<>();

        try {
            // 1. 检查用户是否存在
            Optional<User> userOptional = userRepository.findById(userId);
            if (!userOptional.isPresent()) {
                result.put("success", false);
                result.put("message", "用户不存在");
                return result;
            }

            User user = userOptional.get();

            // 2. 检查用户是否是商家用户（必须已经是merchant类型才能申请开店）
            if (!"merchant".equals(user.getUserType())) {
                result.put("success", false);
                result.put("message", "请先申请成为商家用户");
                return result;
            }

            // 3. 检查商家是否已有待处理的店铺申请
            if (shopApplyRepository.existsPendingApplyByUserId(userId)) {
                result.put("success", false);
                result.put("message", "您已有待处理的店铺申请，请等待审核");
                return result;
            }

            // 4. 检查店铺名称是否已存在
            if (shopInfoRepository.existsByShopName(shopName)) {
                result.put("success", false);
                result.put("message", "店铺名称已存在，请更换名称");
                return result;
            }

            // 5. 检查商家是否已有店铺
            if (shopInfoRepository.existsByUserId(userId)) {
                result.put("success", false);
                result.put("message", "您已拥有店铺，不能重复申请");
                return result;
            }

            // 6. 创建店铺申请记录（注意：不更新用户的typeApplyStatus，这是用户类型申请字段）
            ShopApply shopApply = new ShopApply(userId, shopName);
            shopApplyRepository.save(shopApply);

            result.put("success", true);
            result.put("message", "店铺申请已提交，请等待管理员审核");
            result.put("applyId", shopApply.getId());
            result.put("shopName", shopName);
            result.put("applyTime", shopApply.getApplyTime());

        } catch (Exception e) {
            e.printStackTrace();
            result.put("success", false);
            result.put("message", "申请失败：" + e.getMessage());
        }

        return result;
    }

    /**
     * 查询用户的申请状态
     */
    public Map<String, Object> getApplyStatus(Long userId) {
        Map<String, Object> result = new HashMap<>();

        try {
            // 1. 检查用户是否有申请记录
            List<ShopApply> applies = shopApplyRepository.findLatestByUserId(userId);

            if (applies.isEmpty()) {
                result.put("hasApply", false);
                result.put("message", "您还没有申请开店");
            } else {
                ShopApply latestApply = applies.get(0);
                result.put("hasApply", true);
                result.put("applyId", latestApply.getId());
                result.put("shopName", latestApply.getShopName());
                result.put("applyTime", latestApply.getApplyTime());
                result.put("status", latestApply.getStatus());
                result.put("adminRemark", latestApply.getAdminRemark());

                // 获取用户信息
                Optional<User> userOptional = userRepository.findById(userId);
                if (userOptional.isPresent()) {
                    User user = userOptional.get();
                    result.put("userType", user.getUserType());
                    result.put("applyStatus", user.getTypeApplyStatus());
                }
            }

            result.put("success", true);

        } catch (Exception e) {
            e.printStackTrace();
            result.put("success", false);
            result.put("message", "查询失败：" + e.getMessage());
        }

        return result;
    }

    /**
     * 获取用户的店铺信息（已修改，返回配送方式列表）
     */
    public Map<String, Object> getShopInfo(Long userId) {
        Map<String, Object> result = new HashMap<>();

        try {
            Optional<ShopInfo> shopInfoOptional = shopInfoRepository.findByUserId(userId);

            if (shopInfoOptional.isPresent()) {
                ShopInfo shopInfo = shopInfoOptional.get();

                // 获取用户信息
                Optional<User> userOptional = userRepository.findById(userId);
                if (userOptional.isPresent()) {
                    User user = userOptional.get();
                    shopInfo.setUsername(user.getUsername());
                }

                // 解析配送方式 JSON
                List<String> deliveryMethodList = new ArrayList<>();
                if (shopInfo.getDeliveryMethods() != null && !shopInfo.getDeliveryMethods().isEmpty()) {
                    try {
                        deliveryMethodList = objectMapper.readValue(
                                shopInfo.getDeliveryMethods(),
                                new TypeReference<List<String>>() {}
                        );
                    } catch (Exception e) {
                        log.error("解析配送方式失败", e);
                    }
                }
                shopInfo.setDeliveryMethodList(deliveryMethodList);

                result.put("hasShop", true);
                result.put("shopInfo", shopInfo);
                result.put("deliveryMethods", deliveryMethodList); // 额外返回解析后的列表
            } else {
                result.put("hasShop", false);
                result.put("message", "您还没有店铺");
            }

            result.put("success", true);

        } catch (Exception e) {
            e.printStackTrace();
            result.put("success", false);
            result.put("message", "查询失败：" + e.getMessage());
        }

        return result;
    }

    /**
     * 获取商家统计信息
     */
    public Map<String, Object> getMerchantStats(Long userId) {
        Map<String, Object> result = new HashMap<>();

        try {
            Optional<ShopInfo> shopInfoOptional = shopInfoRepository.findByUserId(userId);

            if (shopInfoOptional.isPresent()) {
                ShopInfo shopInfo = shopInfoOptional.get();

                // 店铺统计数据
                Map<String, Object> stats = new HashMap<>();
                stats.put("totalOrders", shopInfo.getTotalOrders());
                stats.put("totalRevenue", "¥" + shopInfo.getTotalRevenue().toString());
                stats.put("activeProducts", shopInfo.getActiveProducts());
                stats.put("customerRating", shopInfo.getCustomerRating().doubleValue());

                // 模拟月收入（随机生成1000-10000之间的数）
                double monthlyIncome = 1000 + Math.random() * 9000;
                stats.put("monthlyIncome", String.format("¥%.2f", monthlyIncome));

                // 模拟粉丝增长（随机生成10-200之间的整数）
                int fansGrowth = 10 + (int)(Math.random() * 190);
                stats.put("fansGrowth", fansGrowth);

                result.put("stats", stats);
                result.put("hasStats", true);
            } else {
                // 如果没有店铺，返回默认数据
                Map<String, Object> stats = new HashMap<>();
                stats.put("totalOrders", 0);
                stats.put("totalRevenue", "¥0.00");
                stats.put("activeProducts", 0);
                stats.put("customerRating", 0.0);
                stats.put("monthlyIncome", "¥0.00");
                stats.put("fansGrowth", 0);

                result.put("stats", stats);
                result.put("hasStats", false);
            }

            result.put("success", true);

        } catch (Exception e) {
            e.printStackTrace();
            result.put("success", false);
            result.put("message", "获取统计失败：" + e.getMessage());
        }

        return result;
    }

    /**
     * 获取系统统计信息（管理员用）
     */
    public Map<String, Object> getSystemStats() {
        Map<String, Object> result = new HashMap<>();

        try {
            // 申请统计
            Long pendingCount = shopApplyRepository.countByStatus("pending");
            Long approvedCount = shopApplyRepository.countByStatus("approved");
            Long rejectedCount = shopApplyRepository.countByStatus("rejected");

            // 店铺统计
            Long totalShops = shopInfoRepository.countAllShops();
            Long activeShops = shopInfoRepository.countActiveShops();
            Long totalOrders = shopInfoRepository.sumTotalOrders();
            BigDecimal totalRevenue = shopInfoRepository.sumTotalRevenue();

            result.put("pendingCount", pendingCount);
            result.put("approvedCount", approvedCount);
            result.put("rejectedCount", rejectedCount);
            result.put("totalShops", totalShops);
            result.put("activeShops", activeShops);
            result.put("totalOrders", totalOrders);
            result.put("totalRevenue", totalRevenue != null ? totalRevenue.toString() : "0.00");
            result.put("success", true);

        } catch (Exception e) {
            e.printStackTrace();
            result.put("success", false);
            result.put("message", "获取系统统计失败：" + e.getMessage());
        }

        return result;
    }

    /**
     * 获取所有店铺列表
     */
    public Map<String, Object> getAllShops() {
        Map<String, Object> result = new HashMap<>();

        try {
            List<ShopInfo> shopList = shopInfoRepository.findAll();

            // 为每个店铺添加用户信息
            for (ShopInfo shop : shopList) {
                Optional<User> userOptional = userRepository.findById(shop.getUserId());
                if (userOptional.isPresent()) {
                    User user = userOptional.get();
                    shop.setUsername(user.getUsername());
                }
            }

            result.put("success", true);
            result.put("shopList", shopList);
            result.put("total", shopList.size());

        } catch (Exception e) {
            e.printStackTrace();
            result.put("success", false);
            result.put("message", "获取店铺列表失败：" + e.getMessage());
        }

        return result;
    }

    /**
     * 管理员：获取申请列表
     */
    public Map<String, Object> getApplyList(String status) {
        Map<String, Object> result = new HashMap<>();

        try {
            List<ShopApply> applyList;

            if (status == null || "all".equals(status)) {
                applyList = shopApplyRepository.findAll();
            } else {
                applyList = shopApplyRepository.findByStatusOrderByApplyTimeDesc(status);
            }

            // 为每个申请添加用户信息
            for (ShopApply apply : applyList) {
                Optional<User> userOptional = userRepository.findById(apply.getUserId());
                if (userOptional.isPresent()) {
                    User user = userOptional.get();
                    apply.setUsername(user.getUsername());
                    apply.setEmail(user.getEmail());
                    apply.setUserType(user.getUserType());
                }
            }

            result.put("success", true);
            result.put("applyList", applyList);
            result.put("total", applyList.size());

        } catch (Exception e) {
            e.printStackTrace();
            result.put("success", false);
            result.put("message", "获取申请列表失败：" + e.getMessage());
        }

        return result;
    }

    /**
     * 管理员：批准申请
     */
    @Transactional
    public Map<String, Object> approveApply(Long applyId, String adminRemark) {
        Map<String, Object> result = new HashMap<>();

        try {
            Optional<ShopApply> applyOptional = shopApplyRepository.findById(applyId);
            if (!applyOptional.isPresent()) {
                result.put("success", false);
                result.put("message", "申请记录不存在");
                return result;
            }

            ShopApply apply = applyOptional.get();

            if (!"pending".equals(apply.getStatus())) {
                result.put("success", false);
                result.put("message", "申请状态不是待审核，当前状态：" + apply.getStatus());
                return result;
            }

            Optional<User> userOptional = userRepository.findById(apply.getUserId());
            if (!userOptional.isPresent()) {
                result.put("success", false);
                result.put("message", "用户不存在");
                return result;
            }

            User user = userOptional.get();

            if (shopInfoRepository.existsByUserId(apply.getUserId())) {
                result.put("success", false);
                result.put("message", "用户已拥有店铺，不能重复批准");
                return result;
            }

            apply.setStatus("approved");
            apply.setAdminRemark(adminRemark);
            shopApplyRepository.save(apply);

            ShopInfo shopInfo = new ShopInfo(apply.getUserId(), apply.getShopName());
            shopInfo.setShopDesc("欢迎光临" + apply.getShopName() + "！");
            shopInfo.setTotalOrders(0);
            shopInfo.setTotalRevenue(BigDecimal.ZERO);
            shopInfo.setActiveProducts(0);
            shopInfo.setCustomerRating(new BigDecimal("5.00"));
            shopInfoRepository.save(shopInfo);

            result.put("success", true);
            result.put("message", "申请已批准，店铺创建成功");
            result.put("shopId", shopInfo.getId());
            result.put("shopName", shopInfo.getShopName());

        } catch (Exception e) {
            e.printStackTrace();
            result.put("success", false);
            result.put("message", "批准失败：" + e.getMessage());
        }

        return result;
    }

    /**
     * 管理员：拒绝申请
     */
    @Transactional
    public Map<String, Object> rejectApply(Long applyId, String adminRemark) {
        Map<String, Object> result = new HashMap<>();

        try {
            Optional<ShopApply> applyOptional = shopApplyRepository.findById(applyId);
            if (!applyOptional.isPresent()) {
                result.put("success", false);
                result.put("message", "申请记录不存在");
                return result;
            }

            ShopApply apply = applyOptional.get();

            if (!"pending".equals(apply.getStatus())) {
                result.put("success", false);
                result.put("message", "申请状态不是待审核，当前状态：" + apply.getStatus());
                return result;
            }

            Optional<User> userOptional = userRepository.findById(apply.getUserId());
            if (!userOptional.isPresent()) {
                result.put("success", false);
                result.put("message", "用户不存在");
                return result;
            }

            apply.setStatus("rejected");
            apply.setAdminRemark(adminRemark);
            shopApplyRepository.save(apply);

            result.put("success", true);
            result.put("message", "申请已拒绝");

        } catch (Exception e) {
            e.printStackTrace();
            result.put("success", false);
            result.put("message", "拒绝失败：" + e.getMessage());
        }

        return result;
    }

    /**
     * 管理员：关闭店铺
     */
    @Transactional
    public Map<String, Object> closeShop(Long shopId, String closeReason, String expectedReopenTimeStr) {
        Map<String, Object> result = new HashMap<>();

        try {
            Optional<ShopInfo> shopInfoOptional = shopInfoRepository.findById(shopId);
            if (!shopInfoOptional.isPresent()) {
                result.put("success", false);
                result.put("message", "店铺不存在");
                return result;
            }

            ShopInfo shopInfo = shopInfoOptional.get();

            if (Boolean.FALSE.equals(shopInfo.getIsOpen())) {
                result.put("success", false);
                result.put("message", "店铺已经是关闭状态");
                return result;
            }

            shopInfo.setIsOpen(false);
            shopInfo.setCloseReason(closeReason);

            if (expectedReopenTimeStr != null && !expectedReopenTimeStr.isEmpty()) {
                try {
                    DateTimeFormatter formatter = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
                    LocalDateTime expectedReopenTime = LocalDateTime.parse(expectedReopenTimeStr, formatter);
                    shopInfo.setExpectedReopenTime(expectedReopenTime);
                } catch (DateTimeParseException e) {
                    result.put("success", false);
                    result.put("message", "预计恢复时间格式不正确，请使用yyyy-MM-dd HH:mm:ss格式");
                    return result;
                }
            } else {
                shopInfo.setExpectedReopenTime(null);
            }

            shopInfoRepository.save(shopInfo);

            result.put("success", true);
            result.put("message", "店铺已关闭");
            result.put("shopId", shopInfo.getId());
            result.put("shopName", shopInfo.getShopName());

        } catch (Exception e) {
            e.printStackTrace();
            result.put("success", false);
            result.put("message", "关闭店铺失败：" + e.getMessage());
        }

        return result;
    }

    /**
     * 管理员：开启店铺
     */
    @Transactional
    public Map<String, Object> openShop(Long shopId) {
        Map<String, Object> result = new HashMap<>();

        try {
            Optional<ShopInfo> shopInfoOptional = shopInfoRepository.findById(shopId);
            if (!shopInfoOptional.isPresent()) {
                result.put("success", false);
                result.put("message", "店铺不存在");
                return result;
            }

            ShopInfo shopInfo = shopInfoOptional.get();

            if (Boolean.TRUE.equals(shopInfo.getIsOpen())) {
                result.put("success", false);
                result.put("message", "店铺已经是开启状态");
                return result;
            }

            shopInfo.setIsOpen(true);
            shopInfo.setCloseReason(null);
            shopInfo.setExpectedReopenTime(null);
            shopInfoRepository.save(shopInfo);

            result.put("success", true);
            result.put("message", "店铺已开启");
            result.put("shopId", shopInfo.getId());
            result.put("shopName", shopInfo.getShopName());

        } catch (Exception e) {
            e.printStackTrace();
            result.put("success", false);
            result.put("message", "开启店铺失败：" + e.getMessage());
        }

        return result;
    }

    /**
     * 根据店铺名称获取商品列表
     */
    public Map<String, Object> getShopProducts(String shopName, Integer page, Integer size) {
        Map<String, Object> result = new HashMap<>();

        try {
            List<ShopInfo> shops = shopInfoRepository.findByShopNameContaining(shopName);
            if (shops.isEmpty()) {
                result.put("success", false);
                result.put("message", "未找到店铺：" + shopName);
                return result;
            }

            ShopInfo shop = shops.get(0);
            Long shopId = shop.getId();

            if (page == null) page = 0;
            if (size == null) size = 12;
            Pageable pageable = PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "createdAt"));

            Page<Product> productPage = productRepository.findByShopIdAndStatus(shopId, "published", pageable);

            List<Map<String, Object>> products = productPage.getContent().stream().map(product -> {
                Map<String, Object> map = new HashMap<>();
                map.put("id", product.getId());
                map.put("name", product.getName());
                map.put("description", product.getDescription());
                map.put("price", product.getPrice() != null ? product.getPrice().doubleValue() : 0.0);
                map.put("cover", product.getCover());
                map.put("stock", product.getStock());
                map.put("isHot", product.getIsHot() != null ? product.getIsHot() : false);
                map.put("discount", product.getDiscount());
                map.put("type", product.getType() != null ? product.getType().name() : "UNKNOWN");

                if (product.isDiscountValid()) {
                    BigDecimal discountPrice = product.getDiscountPrice();
                    map.put("discountPrice", discountPrice != null ? discountPrice.doubleValue() : null);
                    map.put("originalPrice", product.getOriginalPrice() != null ?
                            product.getOriginalPrice().doubleValue() : product.getPrice().doubleValue());
                } else {
                    map.put("originalPrice", product.getOriginalPrice() != null ?
                            product.getOriginalPrice().doubleValue() : null);
                }

                return map;
            }).collect(Collectors.toList());

            result.put("success", true);
            result.put("shopId", shopId);
            result.put("shopName", shop.getShopName());
            result.put("products", products);
            result.put("totalElements", productPage.getTotalElements());
            result.put("totalPages", productPage.getTotalPages());
            result.put("currentPage", productPage.getNumber());
            result.put("pageSize", productPage.getSize());

        } catch (Exception e) {
            e.printStackTrace();
            result.put("success", false);
            result.put("message", "获取店铺商品失败：" + e.getMessage());
        }

        return result;
    }

    /**
     * 获取店铺统计信息
     */
    public Map<String, Object> getShopStats(Long shopId) {
        Map<String, Object> result = new HashMap<>();

        try {
            Optional<ShopInfo> shopOptional = shopInfoRepository.findById(shopId);
            if (!shopOptional.isPresent()) {
                result.put("success", false);
                result.put("message", "店铺不存在");
                return result;
            }

            ShopInfo shop = shopOptional.get();

            Long totalProducts = productRepository.countByShopId(shopId);
            Long publishedProducts = productRepository.countPublishedByShopId(shopId);

            List<Product> products = productRepository.findAllByShopId(shopId);

            Integer totalSales = products.stream()
                    .mapToInt(Product::getSales)
                    .sum();

            BigDecimal totalRevenue = products.stream()
                    .map(p -> {
                        BigDecimal price = p.getPrice() != null ? p.getPrice() : BigDecimal.ZERO;
                        return price.multiply(BigDecimal.valueOf(p.getSales()));
                    })
                    .reduce(BigDecimal.ZERO, BigDecimal::add);

            Map<String, Object> stats = new HashMap<>();
            stats.put("shopName", shop.getShopName());
            stats.put("totalProducts", totalProducts);
            stats.put("publishedProducts", publishedProducts);
            stats.put("totalSales", totalSales);
            stats.put("totalRevenue", totalRevenue != null ? totalRevenue.doubleValue() : 0.0);
            stats.put("isOpen", shop.getIsOpen());
            stats.put("createTime", shop.getCreateTime());

            result.put("success", true);
            result.put("stats", stats);

        } catch (Exception e) {
            e.printStackTrace();
            result.put("success", false);
            result.put("message", "获取店铺统计失败：" + e.getMessage());
        }

        return result;
    }

    /**
     * 更新店铺配送方式（新增方法）
     */
    @Transactional
    public Map<String, Object> updateDeliveryMethods(Long userId, List<String> deliveryMethods) {
        Map<String, Object> result = new HashMap<>();
        try {
            Optional<ShopInfo> shopInfoOpt = shopInfoRepository.findByUserId(userId);
            if (!shopInfoOpt.isPresent()) {
                result.put("success", false);
                result.put("message", "店铺不存在");
                return result;
            }

            ShopInfo shopInfo = shopInfoOpt.get();
            // 将 List 转换为 JSON 字符串
            String json = objectMapper.writeValueAsString(deliveryMethods);
            shopInfo.setDeliveryMethods(json);
            shopInfoRepository.save(shopInfo);

            result.put("success", true);
            result.put("message", "配送方式更新成功");
        } catch (Exception e) {
            e.printStackTrace();
            result.put("success", false);
            result.put("message", "更新失败：" + e.getMessage());
        }
        return result;
    }
}