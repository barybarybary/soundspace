package com.itheima.soundscape1.service;

import com.itheima.soundscape1.dto.*;
import com.itheima.soundscape1.entry.Brand;
import com.itheima.soundscape1.entry.Product;
import com.itheima.soundscape1.entry.ProductType;
import com.itheima.soundscape1.entry.Review;
import com.itheima.soundscape1.repository.BrandRepository;
import com.itheima.soundscape1.repository.ProductRepository;
import com.itheima.soundscape1.repository.ReviewRepository;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.*;
import java.util.stream.Collectors;

@Service
public class BrandService {

    @Autowired
    private BrandRepository brandRepository;

    @Autowired
    private ProductRepository productRepository;

    @Autowired
    private ReviewRepository reviewRepository;

    @Autowired
    private ObjectMapper objectMapper;

    // ========== 前台方法：只返回已上架品牌 ==========
    @Transactional(readOnly = true)
    public List<BrandDTO> getRecommendedBrands() {
        return brandRepository.findByIsRecommendedTrueAndEnabledTrueOrderBySortOrderAsc()
                .stream()
                .map(this::convertToDTO)
                .collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public List<BrandDTO> getAllBrands() {
        return brandRepository.findAllByEnabledTrueOrderBySortOrderAsc()
                .stream()
                .map(this::convertToDTO)
                .collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public List<BrandDTO> getOfficialBrands() {
        return brandRepository.findByIsOfficialAndEnabledTrueOrderBySortOrderAsc(true)
                .stream()
                .map(this::convertToDTO)
                .collect(Collectors.toList());
    }

    // ========== 搜索品牌（后台管理可通过 includeDisabled 包含已下架） ==========
    @Transactional(readOnly = true)
    public Page<BrandDTO> searchBrands(String keyword, Boolean isOfficial,
                                       Boolean isRecommended, boolean includeDisabled,
                                       Pageable pageable) {
        return brandRepository.searchBrands(keyword, isOfficial, isRecommended, includeDisabled, pageable)
                .map(this::convertToDTO);
    }

    // ========== 通用方法 ==========
    @Transactional(readOnly = true)
    public BrandDTO getBrandById(Long id) {
        Brand brand = brandRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("品牌不存在"));
        // 注意：此方法未过滤 enabled，前台调用时需自行处理（或由前端控制）
        return convertToDTO(brand);
    }

    @Transactional
    public BrandDTO createBrand(BrandDTO brandDTO) {
        if (brandRepository.existsByName(brandDTO.getName())) {
            throw new RuntimeException("品牌名称已存在");
        }

        Brand brand = new Brand();
        updateBrandFromDTO(brand, brandDTO, true); // 创建模式
        brandRepository.save(brand);
        return convertToDTO(brand);
    }

    @Transactional
    public BrandDTO updateBrand(Long id, BrandDTO brandDTO) {
        Brand brand = brandRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("品牌不存在"));

        if (!brand.getName().equals(brandDTO.getName()) &&
                brandRepository.existsByNameAndIdNot(brandDTO.getName(), id)) {
            throw new RuntimeException("品牌名称已存在");
        }

        updateBrandFromDTO(brand, brandDTO, false); // 更新模式
        brandRepository.save(brand);
        return convertToDTO(brand);
    }

    @Transactional
    public void deleteBrand(Long id) {
        if (!brandRepository.existsById(id)) {
            throw new RuntimeException("品牌不存在");
        }
        brandRepository.deleteById(id);
    }

    @Transactional
    public void updateBrandStatus(Long id, Boolean isOfficial, Boolean isRecommended) {
        Brand brand = brandRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("品牌不存在"));

        if (isOfficial != null) {
            brand.setIsOfficial(isOfficial);
        }
        if (isRecommended != null) {
            brand.setIsRecommended(isRecommended);
        }
        brandRepository.save(brand);
    }

    @Transactional
    public void toggleBrandEnabled(Long id) {
        Brand brand = brandRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("品牌不存在"));
        brand.setEnabled(!brand.getEnabled());
        brandRepository.save(brand);
    }

    // ========== 产品、评价相关方法（只返回上架商品） ==========
    @Transactional(readOnly = true)
    public Page<ProductDTO> getBrandProducts(Long brandId, String sort, String filter,
                                             Pageable pageable) {
        if (!brandRepository.existsById(brandId)) {
            throw new RuntimeException("品牌不存在");
        }

        Page<Product> productsPage;

        try {
            if ("hot".equals(filter)) {
                productsPage = productRepository.findByBrandIdAndIsHotPublished(brandId, true, pageable);
            } else if ("in_stock".equals(filter)) {
                productsPage = productRepository.findByBrandIdAndStockGreaterThanPublished(brandId, pageable);
            } else if ("on_sale".equals(filter)) {
                productsPage = productRepository.findByBrandIdAndDiscountIsNotNullPublished(brandId, pageable);
            } else if (filter != null && !filter.isEmpty()) {
                try {
                    ProductType productType = ProductType.valueOf(filter.toUpperCase());
                    productsPage = productRepository.findByBrandIdAndTypePublished(brandId, productType, pageable);
                } catch (IllegalArgumentException e) {
                    productsPage = productRepository.findByBrandIdPublished(brandId, pageable);
                }
            } else {
                productsPage = productRepository.findByBrandIdPublished(brandId, pageable);
            }
        } catch (Exception e) {
            throw new RuntimeException("筛选参数错误: " + e.getMessage());
        }

        return productsPage.map(this::convertToProductDTO);
    }

    @Transactional(readOnly = true)
    public Page<ProductDTO> searchBrandProducts(Long brandId, String keyword, ProductType type,
                                                Double minPrice, Double maxPrice, Pageable pageable) {
        return productRepository.searchBrandProductsPublished(brandId, keyword, type, minPrice, maxPrice, pageable)
                .map(this::convertToProductDTO);
    }

    @Transactional(readOnly = true)
    public Page<ReviewDTO> getBrandReviews(Long brandId, String sort, Boolean isVerified,
                                           Integer minRating, Pageable pageable) {
        if (!brandRepository.existsById(brandId)) {
            throw new RuntimeException("品牌不存在");
        }

        BigDecimal minRatingDecimal = minRating != null ?
                BigDecimal.valueOf(minRating).setScale(2, RoundingMode.HALF_UP) : null;

        Page<Review> reviewsPage = reviewRepository.searchBrandReviews(
                brandId, null, minRatingDecimal, isVerified, pageable);

        return reviewsPage.map(this::convertToReviewDTO);
    }

    @Transactional(readOnly = true)
    public BrandStatsDTO getBrandStats(Long brandId) {
        Brand brand = brandRepository.findById(brandId)
                .orElseThrow(() -> new RuntimeException("品牌不存在"));

        BrandStatsDTO stats = new BrandStatsDTO();
        stats.setBrandId(brandId);
        stats.setBrandName(brand.getName());

        stats.setTotalProducts(productRepository.countByBrandIdPublished(brandId).intValue());
        stats.setTotalSales(productRepository.sumSalesByBrandIdPublished(brandId));
        stats.setTotalStock(productRepository.sumStockByBrandIdPublished(brandId));
        stats.setHotProducts(productRepository.countByBrandIdAndIsHotPublished(brandId).intValue());

        stats.setReviewCount(reviewRepository.countByBrandId(brandId).intValue());
        BigDecimal avgRating = reviewRepository.getAverageRatingByBrandId(brandId);
        stats.setAverageRating(avgRating != null ? avgRating.doubleValue() : 0.0);

        return stats;
    }

    @Transactional(readOnly = true)
    public Map<Integer, Integer> getBrandRatingDistribution(Long brandId) {
        List<Object[]> distribution = reviewRepository.getRatingDistributionByBrandId(brandId);

        Map<Integer, Integer> result = new TreeMap<>(Collections.reverseOrder());
        for (int i = 5; i >= 1; i--) {
            result.put(i, 0);
        }

        for (Object[] row : distribution) {
            BigDecimal rating = (BigDecimal) row[0];
            Long count = (Long) row[1];
            if (rating != null && count != null) {
                result.put(rating.intValue(), count.intValue());
            }
        }

        return result;
    }

    // ========== 辅助方法 ==========
    private void updateBrandFromDTO(Brand brand, BrandDTO brandDTO, boolean isCreate) {
        brand.setName(brandDTO.getName());
        brand.setLogo(brandDTO.getLogo());
        brand.setDescription(brandDTO.getDescription());
        brand.setWebsite(brandDTO.getWebsite());
        brand.setIsOfficial(brandDTO.getIsOfficial() != null ? brandDTO.getIsOfficial() : false);
        brand.setIsRecommended(brandDTO.getIsRecommended() != null ? brandDTO.getIsRecommended() : false);
        brand.setSortOrder(brandDTO.getSortOrder() != null ? brandDTO.getSortOrder() : 0);

        if (isCreate) {
            // 创建时默认上架（若未提供enabled，则true）
            brand.setEnabled(brandDTO.getEnabled() != null ? brandDTO.getEnabled() : true);
        } else {
            // 更新时，仅当DTO显式提供enabled才修改
            if (brandDTO.getEnabled() != null) {
                brand.setEnabled(brandDTO.getEnabled());
            }
        }
    }

    private BrandDTO convertToDTO(Brand brand) {
        BrandDTO dto = new BrandDTO();
        dto.setId(brand.getId());
        dto.setName(brand.getName());
        dto.setLogo(brand.getLogo());
        dto.setDescription(brand.getDescription());
        dto.setWebsite(brand.getWebsite());
        dto.setIsOfficial(brand.getIsOfficial());
        dto.setIsRecommended(brand.getIsRecommended());
        dto.setSortOrder(brand.getSortOrder());
        dto.setEnabled(brand.getEnabled());
        return dto;
    }

    private ProductDTO convertToProductDTO(Product product) {
        ProductDTO dto = new ProductDTO();
        dto.setId(product.getId());
        dto.setName(product.getName());
        dto.setDescription(product.getDescription());
        dto.setPrice(product.getPrice());
        dto.setOriginalPrice(product.getOriginalPrice());
        dto.setCover(product.getCover());
        dto.setType(product.getType());
        dto.setStock(product.getStock());
        dto.setSales(product.getSales());
        dto.setDiscount(product.getDiscount());
        dto.setIsHot(product.getIsHot());
        dto.setRating(product.getRating());
        dto.setRatingCount(product.getRatingCount());

        if (product.getCategory() != null) {
            dto.setCategoryId(product.getCategory().getId());
            dto.setCategoryName(product.getCategory().getName());
        }

        if (product.getBrand() != null) {
            dto.setBrandId(product.getBrand().getId());
            dto.setBrandName(product.getBrand().getName());
        }

        if (StringUtils.hasText(product.getDetailImages())) {
            try {
                dto.setDetailImages(objectMapper.readValue(
                        product.getDetailImages(),
                        new TypeReference<List<String>>() {}
                ));
            } catch (Exception e) {
                dto.setDetailImages(Collections.emptyList());
            }
        } else {
            dto.setDetailImages(Collections.emptyList());
        }

        dto.setVariants(Collections.emptyList());

        // 设置状态字段
        dto.setStatus(product.getStatus());

        return dto;
    }

    private ReviewDTO convertToReviewDTO(Review review) {
        ReviewDTO dto = new ReviewDTO();
        dto.setId(review.getId());
        dto.setUserId(review.getUserId());
        dto.setUserName(review.getUserName());
        dto.setUserAvatar(review.getUserAvatar());
        dto.setRating(review.getRating());
        dto.setContent(review.getContent());
        dto.setIsVerifiedPurchase(review.getIsVerifiedPurchase());
        dto.setLikes(review.getLikes());
        dto.setReplyCount(review.getReplyCount());
        dto.setCreatedAt(review.getCreatedAt());
        dto.setUpdatedAt(review.getUpdatedAt());

        if (review.getBrand() != null) {
            dto.setBrandId(review.getBrand().getId());
            dto.setBrandName(review.getBrand().getName());
        }

        if (review.getProduct() != null) {
            dto.setProductId(review.getProduct().getId());
            dto.setProductName(review.getProduct().getName());
        }

        if (StringUtils.hasText(review.getImages())) {
            try {
                dto.setImageUrls(objectMapper.readValue(
                        review.getImages(),
                        new TypeReference<List<String>>() {}
                ));
            } catch (Exception e) {
                dto.setImageUrls(Collections.emptyList());
            }
        } else {
            dto.setImageUrls(Collections.emptyList());
        }

        return dto;
    }
}