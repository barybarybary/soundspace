package com.itheima.soundscape1.service;

import com.itheima.soundscape1.entry.ProductVariant;
import com.itheima.soundscape1.repository.ProductVariantRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;

@Service
public class ProductVariantService {

    @Autowired
    private ProductVariantRepository productVariantRepository;

    /**
     * 根据ID获取商品变体
     */
    @Transactional(readOnly = true)
    public ProductVariant getVariantById(Long id) {
        return productVariantRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("商品变体不存在"));
    }

    /**
     * 根据商品ID获取所有变体
     */
    @Transactional(readOnly = true)
    public List<ProductVariant> getVariantsByProductId(Long productId) {
        return productVariantRepository.findByProductId(productId);
    }

    /**
     * 创建商品变体
     */
    @Transactional
    public ProductVariant createVariant(ProductVariant variant) {
        // 验证SKU唯一性
        if (variant.getSku() != null) {
            Optional<ProductVariant> existingVariant = productVariantRepository.findBySku(variant.getSku());
            if (existingVariant.isPresent()) {
                throw new RuntimeException("SKU已存在: " + variant.getSku());
            }
        }

        return productVariantRepository.save(variant);
    }

    /**
     * 更新商品变体
     */
    @Transactional
    public ProductVariant updateVariant(Long id, ProductVariant variantDetails) {
        ProductVariant variant = getVariantById(id);

        // 如果更新了SKU，检查唯一性
        if (variantDetails.getSku() != null && !variantDetails.getSku().equals(variant.getSku())) {
            Optional<ProductVariant> existingVariant = productVariantRepository.findBySku(variantDetails.getSku());
            if (existingVariant.isPresent() && !existingVariant.get().getId().equals(id)) {
                throw new RuntimeException("SKU已存在: " + variantDetails.getSku());
            }
        }

        variant.setName(variantDetails.getName());
        variant.setColor(variantDetails.getColor());
        variant.setSize(variantDetails.getSize());
        variant.setPrice(variantDetails.getPrice());
        variant.setStock(variantDetails.getStock());
        variant.setSku(variantDetails.getSku());

        return productVariantRepository.save(variant);
    }

    /**
     * 删除商品变体
     */
    @Transactional
    public void deleteVariant(Long id) {
        ProductVariant variant = getVariantById(id);
        productVariantRepository.delete(variant);
    }

    /**
     * 批量删除变体
     */
    @Transactional
    public void deleteVariants(List<Long> variantIds) {
        productVariantRepository.deleteAllById(variantIds);
    }

    /**
     * 更新变体库存
     */
    @Transactional
    public void updateStock(Long variantId, Integer quantity) {
        ProductVariant variant = getVariantById(variantId);

        if (variant.getStock() < quantity) {
            throw new RuntimeException("变体库存不足");
        }

        variant.setStock(variant.getStock() - quantity);
        productVariantRepository.save(variant);
    }

    /**
     * 增加变体库存
     */
    @Transactional
    public void increaseStock(Long variantId, Integer quantity) {
        ProductVariant variant = getVariantById(variantId);
        variant.setStock(variant.getStock() + quantity);
        productVariantRepository.save(variant);
    }

    /**
     * 根据SKU获取变体
     */
    @Transactional(readOnly = true)
    public ProductVariant getVariantBySku(String sku) {
        return productVariantRepository.findBySku(sku)
                .orElseThrow(() -> new RuntimeException("找不到SKU为 " + sku + " 的商品变体"));
    }

    /**
     * 检查变体库存
     */
    @Transactional(readOnly = true)
    public boolean checkStock(Long variantId, Integer quantity) {
        ProductVariant variant = getVariantById(variantId);
        return variant.getStock() >= quantity;
    }
}