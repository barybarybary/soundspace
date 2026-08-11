package com.itheima.soundscape1.service;

import com.itheima.soundscape1.dto.CartItemDTO;
import com.itheima.soundscape1.entry.Product;
import com.itheima.soundscape1.entry.ProductVariant;
import com.itheima.soundscape1.entry.ShopInfo;
import com.itheima.soundscape1.entry.ShoppingCartItem;
import com.itheima.soundscape1.repository.ProductRepository;
import com.itheima.soundscape1.repository.ProductVariantRepository;
import com.itheima.soundscape1.repository.ShopInfoRepository;
import com.itheima.soundscape1.repository.ShoppingCartRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.*;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
public class ShoppingCartService {

    @Autowired
    private ShoppingCartRepository cartRepository;

    @Autowired
    private ProductRepository productRepository;

    @Autowired
    private ProductVariantRepository variantRepository;

    @Autowired
    private ShopInfoRepository shopInfoRepository;

    // ==================== 查询购物车（含店铺名称） ====================

    @Transactional(readOnly = true)
    public List<CartItemDTO> getCartItems(Long userId) {
        // 1. 查询购物车条目
        List<ShoppingCartItem> cartItems = cartRepository.findByUserId(userId);
        if (cartItems.isEmpty()) {
            return Collections.emptyList();
        }

        // 2. 提取所有 productId 和 variantId
        Set<Long> productIds = cartItems.stream()
                .map(item -> item.getProduct() != null ? item.getProduct().getId() : null)
                .filter(Objects::nonNull)
                .collect(Collectors.toSet());

        Set<Long> variantIds = cartItems.stream()
                .map(item -> item.getVariant() != null ? item.getVariant().getId() : null)
                .filter(Objects::nonNull)
                .collect(Collectors.toSet());

        // 3. 批量查询商品和变体信息
        Map<Long, Product> productMap = productIds.isEmpty() ? Collections.emptyMap() :
                productRepository.findAllById(productIds).stream()
                        .collect(Collectors.toMap(Product::getId, Function.identity()));

        Map<Long, ProductVariant> variantMap = variantIds.isEmpty() ? Collections.emptyMap() :
                variantRepository.findAllById(variantIds).stream()
                        .collect(Collectors.toMap(ProductVariant::getId, Function.identity()));

        // 4. 批量查询店铺名称（根据商品中的 shopId）
        Set<Long> shopIds = productMap.values().stream()
                .map(Product::getShopId)
                .filter(Objects::nonNull)
                .collect(Collectors.toSet());

        Map<Long, String> shopNameMap = shopIds.isEmpty() ? Collections.emptyMap() :
                shopInfoRepository.findAllById(shopIds).stream()
                        .collect(Collectors.toMap(ShopInfo::getId, ShopInfo::getShopName));

        // 5. 组装 DTO
        return cartItems.stream()
                .map(item -> convertToDTO(item, productMap, variantMap, shopNameMap))
                .collect(Collectors.toList());
    }

    /**
     * 将购物车实体转换为 DTO（使用批量查询结果，避免懒加载）
     */
    private CartItemDTO convertToDTO(ShoppingCartItem cartItem,
                                     Map<Long, Product> productMap,
                                     Map<Long, ProductVariant> variantMap,
                                     Map<Long, String> shopNameMap) {
        CartItemDTO dto = new CartItemDTO();
        dto.setId(cartItem.getId());
        dto.setQuantity(cartItem.getQuantity());
        dto.setSelectedColor(cartItem.getSelectedColor());
        dto.setSelectedSize(cartItem.getSelectedSize());

        // 商品信息
        Product product = null;
        if (cartItem.getProduct() != null) {
            product = productMap.get(cartItem.getProduct().getId());
        }
        if (product != null) {
            dto.setProductId(product.getId());
            dto.setProductName(product.getName());
            dto.setCover(product.getCover());
            dto.setPrice(product.getPrice());
            dto.setStock(product.getStock());

            // 店铺名称
            String shopName = shopNameMap.get(product.getShopId());
            dto.setShopName(shopName != null ? shopName : "未知店铺");
        } else {
            // 商品不存在时（可能已被删除）
            dto.setProductId(null);
            dto.setProductName("已下架商品");
            dto.setCover("");
            dto.setPrice(BigDecimal.ZERO);
            dto.setStock(0);
            dto.setShopName("未知店铺");
        }

        // 变体信息
        ProductVariant variant = null;
        if (cartItem.getVariant() != null) {
            variant = variantMap.get(cartItem.getVariant().getId());
        }
        if (variant != null) {
            dto.setVariantId(variant.getId());
            dto.setVariantName(variant.getName());
            // 如果有变体，价格以变体为准（覆盖商品价格）
            dto.setPrice(variant.getPrice());
            dto.setStock(variant.getStock());
        }

        // 计算小计
        dto.setSubtotal(dto.getPrice().multiply(BigDecimal.valueOf(dto.getQuantity())));

        return dto;
    }

    // ==================== 添加购物车 ====================

    @Transactional
    public CartItemDTO addToCart(Long userId, Long productId, Integer quantity,
                                 Long variantId, String color, String size) {
        // 参数校验
        if (userId == null || productId == null || quantity == null || quantity <= 0) {
            throw new IllegalArgumentException("参数错误");
        }

        // 查询商品是否存在
        Product product = productRepository.findById(productId)
                .orElseThrow(() -> new RuntimeException("商品不存在"));

        // 如果指定了变体，查询变体
        ProductVariant variant = null;
        if (variantId != null) {
            variant = variantRepository.findById(variantId)
                    .orElseThrow(() -> new RuntimeException("商品规格不存在"));
            // 校验变体是否属于该商品
            if (!variant.getProduct().getId().equals(productId)) {
                throw new RuntimeException("规格与商品不匹配");
            }
        }

        // 库存校验（使用当前变体或商品库存）
        int availableStock = (variant != null) ? variant.getStock() : product.getStock();
        if (quantity > availableStock) {
            throw new RuntimeException("库存不足");
        }

        // 查找是否已存在相同规格的购物车记录
        ShoppingCartItem existingItem = cartRepository.findByUserAndProductAndVariant(userId, productId, variantId);
        if (existingItem != null) {
            // 已存在，增加数量
            int newQuantity = existingItem.getQuantity() + quantity;
            if (newQuantity > availableStock) {
                throw new RuntimeException("库存不足");
            }
            existingItem.setQuantity(newQuantity);
            cartRepository.save(existingItem);
            // 重新查询返回 DTO
            return getCartItems(userId).stream()
                    .filter(dto -> dto.getId().equals(existingItem.getId()))
                    .findFirst()
                    .orElse(null);
        } else {
            // 不存在，新建
            ShoppingCartItem newItem = new ShoppingCartItem();
            newItem.setUserId(userId);
            newItem.setProduct(product);
            newItem.setVariant(variant);
            newItem.setQuantity(quantity);
            newItem.setSelectedColor(color);
            newItem.setSelectedSize(size);
            cartRepository.save(newItem);
            // 重新查询返回 DTO
            return getCartItems(userId).stream()
                    .filter(dto -> dto.getId().equals(newItem.getId()))
                    .findFirst()
                    .orElse(null);
        }
    }

    // ==================== 更新数量 ====================

    @Transactional
    public void updateCartItemQuantity(Long id, Integer quantity) {
        if (quantity == null || quantity <= 0) {
            throw new IllegalArgumentException("数量必须大于0");
        }

        ShoppingCartItem item = cartRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("购物车记录不存在"));

        // 库存校验
        Product product = item.getProduct();
        ProductVariant variant = item.getVariant();
        int availableStock = (variant != null) ? variant.getStock() : product.getStock();
        if (quantity > availableStock) {
            throw new RuntimeException("库存不足");
        }

        item.setQuantity(quantity);
        cartRepository.save(item);
    }

    // ==================== 删除单个商品 ====================

    @Transactional
    public void removeCartItem(Long id) {
        if (!cartRepository.existsById(id)) {
            throw new RuntimeException("购物车记录不存在");
        }
        cartRepository.deleteById(id);
    }

    // ==================== 清空购物车 ====================

    @Transactional
    public void clearCart(Long userId) {
        cartRepository.clearCart(userId);
    }

    // ==================== 批量删除选中商品 ====================

    @Transactional
    public void removeSelectedItems(Long userId, List<Long> itemIds) {
        if (itemIds == null || itemIds.isEmpty()) {
            return;
        }
        cartRepository.deleteByUserIdAndIds(userId, itemIds);
    }
}