package com.itheima.soundscape1.service;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.itheima.soundscape1.dto.*;
import com.itheima.soundscape1.entry.*;
import com.itheima.soundscape1.repository.ProductRepository;
import com.itheima.soundscape1.repository.ShopInfoRepository;
import com.itheima.soundscape1.repository.CategoryRepository;
import com.itheima.soundscape1.repository.BrandRepository;
import com.itheima.soundscape1.repository.UserRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

@Service
public class ProductService {

    private static final Logger log = LoggerFactory.getLogger(ProductService.class);

    @Autowired
    private ProductRepository productRepository;

    @Autowired
    private ProductVariantService productVariantService;

    @Autowired
    private ShopInfoRepository shopInfoRepository;

    @Autowired
    private CategoryRepository categoryRepository;

    @Autowired
    private BrandRepository brandRepository;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private UserRepository userRepository;

    // ========== 新增：判断是否为官方商家（基于数据库 user_type） ==========
    private boolean isPlatformMerchant(Long merchantId) {
        if (merchantId == null) return false;
        return userRepository.findById(merchantId)
                .map(user -> "official_merchant".equals(user.getUserType()))
                .orElse(false);
    }

    // ========== 普通用户接口（只返回上架商品）==========
    @Transactional(readOnly = true)
    public Page<ProductDTO> getProducts(Pageable pageable) {
        System.out.println("获取商品列表，排序方式: " + pageable.getSort());
        return productRepository.findAllPublished(pageable).map(this::convertToDTO);
    }

    @Transactional(readOnly = true)
    public ProductDTO getProductById(Long id) {
        return productRepository.findByIdPublished(id)
                .map(this::convertToDTO)
                .orElseThrow(() -> new RuntimeException("商品不存在"));
    }

    @Transactional(readOnly = true)
    public Page<ProductDTO> searchProducts(String keyword, ProductType type,
                                           Double minPrice, Double maxPrice,
                                           String city, String artist,
                                           Pageable pageable) {
        System.out.println("搜索商品，关键词: " + keyword + ", 类型: " + type + ", 城市: " + city + ", 艺人: " + artist + ", 排序: " + pageable.getSort());
        return productRepository.searchPublished(keyword, type, minPrice, maxPrice, city, artist, pageable)
                .map(this::convertToDTO);
    }

    @Transactional(readOnly = true)
    public List<ProductDTO> getHotProducts() {
        return productRepository.findHotPublished().stream()
                .map(this::convertToDTO)
                .collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public Page<ProductDTO> getProductsByCategory(Long categoryId, Pageable pageable) {
        System.out.println("根据分类获取商品，分类ID: " + categoryId + ", 排序: " + pageable.getSort());
        return productRepository.findByCategoryIdPublished(categoryId, pageable)
                .map(this::convertToDTO);
    }

    @Transactional(readOnly = true)
    public Page<ProductDTO> getProductsByType(ProductType type, Pageable pageable) {
        System.out.println("根据类型获取商品，类型: " + type + ", 排序: " + pageable.getSort());
        return productRepository.findByTypePublished(type, pageable)
                .map(this::convertToDTO);
    }

    // 品牌商品查询（普通用户）
    @Transactional(readOnly = true)
    public Page<ProductDTO> getProductsByBrandId(Long brandId, Pageable pageable) {
        return productRepository.findByBrandIdPublished(brandId, pageable)
                .map(this::convertToDTO);
    }

    @Transactional(readOnly = true)
    public Page<ProductDTO> getProductsByBrandIdAndIsHot(Long brandId, Boolean isHot, Pageable pageable) {
        return productRepository.findByBrandIdAndIsHotPublished(brandId, isHot, pageable)
                .map(this::convertToDTO);
    }

    @Transactional(readOnly = true)
    public Page<ProductDTO> getProductsByBrandIdAndType(Long brandId, ProductType type, Pageable pageable) {
        return productRepository.findByBrandIdAndTypePublished(brandId, type, pageable)
                .map(this::convertToDTO);
    }

    @Transactional(readOnly = true)
    public Page<ProductDTO> searchBrandProducts(Long brandId, String keyword, ProductType type,
                                                Double minPrice, Double maxPrice, Pageable pageable) {
        return productRepository.searchBrandProductsPublished(brandId, keyword, type, minPrice, maxPrice, pageable)
                .map(this::convertToDTO);
    }

    @Transactional
    public ProductDTO updateProductStock(Long productId, Integer quantity) {
        Product product = productRepository.findByIdPublished(productId)
                .orElseThrow(() -> new RuntimeException("商品不存在"));
        if (product.getStock() < quantity) {
            throw new RuntimeException("库存不足");
        }
        product.setStock(product.getStock() - quantity);
        product.setSales(product.getSales() + quantity);
        productRepository.save(product);
        return convertToDTO(product);
    }

    @Transactional
    public void increaseStock(Long productId, Integer quantity) {
        Product product = productRepository.findByIdPublished(productId)
                .orElseThrow(() -> new RuntimeException("商品不存在"));
        product.setStock(product.getStock() + quantity);
        product.setSales(product.getSales() - quantity);
        productRepository.save(product);
    }

    // ============ 商家商品管理方法（返回所有状态商品）============

    @Transactional(readOnly = true)
    public Map<String, Object> getMerchantProducts(MerchantProductQueryDTO query) {
        Map<String, Object> result = new HashMap<>();
        try {
            Optional<ShopInfo> shopInfoOpt = shopInfoRepository.findByUserId(query.getMerchantId());
            if (!shopInfoOpt.isPresent()) {
                result.put("success", false);
                result.put("message", "请先开通店铺");
                return result;
            }
            ShopInfo shopInfo = shopInfoOpt.get();

            Pageable pageable = createPageable(query.getPage(), query.getSize(), query.getSort());

            String keyword = query.getKeyword();
            if (keyword != null && keyword.trim().isEmpty()) keyword = null;
            String status = query.getStatus();
            if (status != null && status.trim().isEmpty()) status = null;
            Long categoryId = null;
            if (StringUtils.hasText(query.getCategory()) && !query.getCategory().trim().isEmpty()) {
                categoryId = mapCategoryToId(query.getCategory());
            }

            System.out.println("查询商品参数：merchantId=" + query.getMerchantId() +
                    ", keyword=" + keyword + ", status=" + status + ", categoryId=" + categoryId);

            Page<Product> productPage = productRepository.searchMerchantProducts(
                    query.getMerchantId(), keyword, status, categoryId, pageable);

            System.out.println("查询结果：找到 " + productPage.getTotalElements() + " 条记录");

            List<Map<String, Object>> productList = productPage.getContent().stream()
                    .map(this::convertToMerchantProductDTO)
                    .collect(Collectors.toList());

            Long totalProducts = productRepository.countByMerchantId(query.getMerchantId());
            Long publishedProducts = productRepository.countPublishedByMerchantId(query.getMerchantId());
            Long unpublishedProducts = totalProducts - publishedProducts;

            result.put("success", true);
            result.put("data", productList);
            result.put("total", productPage.getTotalElements());
            result.put("page", productPage.getNumber() + 1);
            result.put("size", productPage.getSize());
            result.put("totalPages", productPage.getTotalPages());
            result.put("stats", Map.of(
                    "totalProducts", totalProducts,
                    "publishedProducts", publishedProducts,
                    "unpublishedProducts", unpublishedProducts
            ));
        } catch (Exception e) {
            e.printStackTrace();
            result.put("success", false);
            result.put("message", "查询失败：" + e.getMessage());
        }
        return result;
    }

    @Transactional
    public Map<String, Object> createProduct(ProductCreateRequest request) {
        Map<String, Object> result = new HashMap<>();
        try {
            if (!request.isValid()) {
                result.put("success", false);
                result.put("message", "请填写完整的商品信息");
                return result;
            }

            if ("ticket".equals(request.getCategory()) && !isPlatformMerchant(request.getMerchantId())) {
                result.put("success", false);
                result.put("message", "普通商家无权创建票务商品");
                return result;
            }

            Optional<ShopInfo> shopInfoOpt = shopInfoRepository.findByUserId(request.getMerchantId());
            if (!shopInfoOpt.isPresent()) {
                result.put("success", false);
                result.put("message", "请先开通店铺");
                return result;
            }
            ShopInfo shopInfo = shopInfoOpt.get();

            Product product = new Product();
            product.setName(request.getName());
            product.setDescription(request.getDescription());
            product.setPrice(request.getPrice());
            product.setStock(request.getStock());
            product.setCover(request.getCover());

            product.setMerchantId(request.getMerchantId());
            product.setShopId(shopInfo.getId());
            product.setStatus("published");

            setProductCategoryAndType(product, request.getCategory());

            Long categoryId = mapCategoryToId(request.getCategory());
            if (categoryId != null) {
                categoryRepository.findById(categoryId).ifPresent(product::setCategory);
            }

            if (request.getBrandId() != null) {
                Optional<Brand> brandOpt = brandRepository.findById(request.getBrandId());
                brandOpt.ifPresent(product::setBrand);
            }

            if (request.isHasDiscount() && request.getDiscount() != null && request.getDiscount() > 0) {
                product.setDiscount(request.getDiscount());
                product.setOriginalPrice(request.getPrice());
                BigDecimal discountRate = new BigDecimal(request.getDiscount())
                        .divide(new BigDecimal(100), 2, RoundingMode.HALF_UP);
                BigDecimal discountPrice = request.getPrice().multiply(discountRate)
                        .setScale(2, RoundingMode.HALF_UP);
                product.setPrice(discountPrice);
                if (request.getDiscountEndTime() != null) {
                    product.setDiscountEndTime(request.getDiscountEndTime());
                }
            }

            if (request.getArtist() != null) product.setArtist(request.getArtist());
            if (request.getCity() != null) product.setCity(request.getCity());
            if (request.getVenue() != null) product.setVenue(request.getVenue());
            if (request.getEventDate() != null) product.setEventDate(request.getEventDate());
            if (request.getMaxPrice() != null) product.setMaxPrice(request.getMaxPrice());
            if (request.getPresale() != null) product.setPresale(request.getPresale());

            productRepository.save(product);

            shopInfo.setActiveProducts(shopInfo.getActiveProducts() + 1);
            shopInfoRepository.save(shopInfo);

            result.put("success", true);
            result.put("message", "商品创建成功");
            result.put("productId", product.getId());
        } catch (Exception e) {
            e.printStackTrace();
            result.put("success", false);
            result.put("message", "创建失败：" + e.getMessage());
        }
        return result;
    }

    @Transactional
    public Map<String, Object> updateProduct(ProductUpdateRequest request) {
        Map<String, Object> result = new HashMap<>();
        try {
            Optional<Product> productOpt = productRepository.findByIdAndMerchantId(
                    request.getProductId(), request.getMerchantId());
            if (!productOpt.isPresent()) {
                result.put("success", false);
                result.put("message", "商品不存在或无权操作");
                return result;
            }
            Product product = productOpt.get();

            if (product.getType() == ProductType.TICKET && !isPlatformMerchant(request.getMerchantId())) {
                result.put("success", false);
                result.put("message", "普通商家无权修改票务商品");
                return result;
            }

            if (StringUtils.hasText(request.getName())) product.setName(request.getName());
            if (request.getPrice() != null) product.setPrice(request.getPrice());
            if (request.getStock() != null) product.setStock(request.getStock());
            if (StringUtils.hasText(request.getDescription())) product.setDescription(request.getDescription());
            if (StringUtils.hasText(request.getCover())) product.setCover(request.getCover());

            if (StringUtils.hasText(request.getCategory())) {
                setProductCategoryAndType(product, request.getCategory());
                Long categoryId = mapCategoryToId(request.getCategory());
                if (categoryId != null) {
                    categoryRepository.findById(categoryId).ifPresent(product::setCategory);
                }
            }

            if (request.getBrandId() != null) {
                Optional<Brand> brandOpt = brandRepository.findById(request.getBrandId());
                brandOpt.ifPresent(product::setBrand);
            }

            if (request.isHasDiscount() && request.getDiscount() != null && request.getDiscount() > 0) {
                product.setDiscount(request.getDiscount());
                product.setOriginalPrice(product.getPrice());
                BigDecimal discountRate = new BigDecimal(request.getDiscount())
                        .divide(new BigDecimal(100), 2, RoundingMode.HALF_UP);
                BigDecimal discountPrice = product.getOriginalPrice().multiply(discountRate)
                        .setScale(2, RoundingMode.HALF_UP);
                product.setPrice(discountPrice);
                if (request.getDiscountEndTime() != null) {
                    product.setDiscountEndTime(request.getDiscountEndTime());
                }
            } else {
                product.setDiscount(null);
                product.setDiscountEndTime(null);
                if (product.getOriginalPrice() != null) {
                    product.setPrice(product.getOriginalPrice());
                    product.setOriginalPrice(null);
                }
            }

            if (request.getArtist() != null) product.setArtist(request.getArtist());
            if (request.getCity() != null) product.setCity(request.getCity());
            if (request.getVenue() != null) product.setVenue(request.getVenue());
            if (request.getEventDate() != null) product.setEventDate(request.getEventDate());
            if (request.getMaxPrice() != null) product.setMaxPrice(request.getMaxPrice());
            if (request.getPresale() != null) product.setPresale(request.getPresale());

            productRepository.save(product);
            result.put("success", true);
            result.put("message", "商品更新成功");
        } catch (Exception e) {
            e.printStackTrace();
            result.put("success", false);
            result.put("message", "更新失败：" + e.getMessage());
        }
        return result;
    }

    @Transactional
    public Map<String, Object> toggleProductStatus(Long productId, Long merchantId, String status) {
        Map<String, Object> result = new HashMap<>();
        try {
            Optional<Product> productOpt = productRepository.findByIdAndMerchantId(productId, merchantId);
            if (!productOpt.isPresent()) {
                result.put("success", false);
                result.put("message", "商品不存在或无权操作");
                return result;
            }
            Product product = productOpt.get();

            if (!"published".equals(status) && !"unpublished".equals(status)) {
                result.put("success", false);
                result.put("message", "状态参数错误");
                return result;
            }

            Optional<ShopInfo> shopInfoOpt = shopInfoRepository.findById(product.getShopId());
            if (!shopInfoOpt.isPresent()) {
                result.put("success", false);
                result.put("message", "店铺信息不存在");
                return result;
            }

            ShopInfo shopInfo = shopInfoOpt.get();
            String oldStatus = product.getStatus();

            product.setStatus(status);
            productRepository.save(product);

            int activeProducts = shopInfo.getActiveProducts() != null ? shopInfo.getActiveProducts() : 0;
            if ("published".equals(status) && "unpublished".equals(oldStatus)) {
                shopInfo.setActiveProducts(activeProducts + 1);
            } else if ("unpublished".equals(status) && "published".equals(oldStatus)) {
                shopInfo.setActiveProducts(Math.max(0, activeProducts - 1));
            }
            shopInfoRepository.save(shopInfo);

            result.put("success", true);
            result.put("message", "商品已" + ("published".equals(status) ? "上架" : "下架"));
        } catch (Exception e) {
            e.printStackTrace();
            result.put("success", false);
            result.put("message", "操作失败：" + e.getMessage());
        }
        return result;
    }

    @Transactional
    public Map<String, Object> setProductDiscount(ProductDiscountRequest request) {
        Map<String, Object> result = new HashMap<>();
        try {
            Optional<Product> productOpt = productRepository.findByIdAndMerchantId(
                    request.getProductId(), request.getMerchantId());
            if (!productOpt.isPresent()) {
                result.put("success", false);
                result.put("message", "商品不存在或无权操作");
                return result;
            }
            Product product = productOpt.get();

            if (request.getDiscount() != null && request.getDiscount() > 0 && request.getDiscount() <= 100) {
                product.setDiscount(request.getDiscount());
                product.setOriginalPrice(product.getPrice());
                BigDecimal discountRate = new BigDecimal(request.getDiscount())
                        .divide(new BigDecimal(100), 2, RoundingMode.HALF_UP);
                BigDecimal discountPrice = product.getOriginalPrice().multiply(discountRate)
                        .setScale(2, RoundingMode.HALF_UP);
                product.setPrice(discountPrice);
                product.setDiscountEndTime(request.getDiscountEndTime());
            } else {
                product.setDiscount(null);
                product.setDiscountEndTime(null);
                if (product.getOriginalPrice() != null) {
                    product.setPrice(product.getOriginalPrice());
                    product.setOriginalPrice(null);
                }
            }
            productRepository.save(product);
            result.put("success", true);
            result.put("message", "折扣设置成功");
        } catch (Exception e) {
            e.printStackTrace();
            result.put("success", false);
            result.put("message", "设置失败：" + e.getMessage());
        }
        return result;
    }

    @Transactional
    public Map<String, Object> deleteProduct(Long productId, Long merchantId) {
        Map<String, Object> result = new HashMap<>();
        try {
            Optional<Product> productOpt = productRepository.findByIdAndMerchantId(productId, merchantId);
            if (!productOpt.isPresent()) {
                result.put("success", false);
                result.put("message", "商品不存在或无权操作");
                return result;
            }
            Product product = productOpt.get();

            Optional<ShopInfo> shopInfoOpt = shopInfoRepository.findById(product.getShopId());

            productRepository.delete(product);

            if (shopInfoOpt.isPresent() && "published".equals(product.getStatus())) {
                ShopInfo shopInfo = shopInfoOpt.get();
                int activeProducts = shopInfo.getActiveProducts() != null ? shopInfo.getActiveProducts() : 0;
                shopInfo.setActiveProducts(Math.max(0, activeProducts - 1));
                shopInfoRepository.save(shopInfo);
            }

            result.put("success", true);
            result.put("message", "商品删除成功");
        } catch (Exception e) {
            e.printStackTrace();
            result.put("success", false);
            result.put("message", "删除失败：" + e.getMessage());
        }
        return result;
    }

    @Transactional
    public Map<String, Object> batchToggleProductStatus(List<Long> productIds, Long merchantId, String status) {
        Map<String, Object> result = new HashMap<>();
        try {
            if (!"published".equals(status) && !"unpublished".equals(status)) {
                result.put("success", false);
                result.put("message", "状态参数错误");
                return result;
            }

            int updatedCount = productRepository.updateStatusByIdsAndMerchantId(productIds, merchantId, status);

            if (updatedCount > 0) {
                List<Product> products = productRepository.findAllById(productIds);
                Map<Long, Integer> shopProductCount = new HashMap<>();
                for (Product product : products) {
                    Long shopId = product.getShopId();
                    if (shopId != null) {
                        int count = shopProductCount.getOrDefault(shopId, 0);
                        if ("published".equals(status) && "unpublished".equals(product.getStatus())) {
                            shopProductCount.put(shopId, count + 1);
                        } else if ("unpublished".equals(status) && "published".equals(product.getStatus())) {
                            shopProductCount.put(shopId, count - 1);
                        }
                    }
                }
                for (Map.Entry<Long, Integer> entry : shopProductCount.entrySet()) {
                    Optional<ShopInfo> shopInfoOpt = shopInfoRepository.findById(entry.getKey());
                    if (shopInfoOpt.isPresent()) {
                        ShopInfo shopInfo = shopInfoOpt.get();
                        int activeProducts = shopInfo.getActiveProducts() != null ? shopInfo.getActiveProducts() : 0;
                        shopInfo.setActiveProducts(Math.max(0, activeProducts + entry.getValue()));
                        shopInfoRepository.save(shopInfo);
                    }
                }
            }

            result.put("success", true);
            result.put("message", "批量操作成功，更新了" + updatedCount + "个商品");
        } catch (Exception e) {
            e.printStackTrace();
            result.put("success", false);
            result.put("message", "批量操作失败：" + e.getMessage());
        }
        return result;
    }

    @Transactional
    public void clearExpiredDiscounts() {
        try {
            int clearedCount = productRepository.clearExpiredDiscounts(LocalDateTime.now());
            System.out.println("清理了" + clearedCount + "个过期折扣");
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    @Transactional(readOnly = true)
    public Map<String, Object> getMerchantProductStats(Long merchantId) {
        Map<String, Object> result = new HashMap<>();
        try {
            Long totalProducts = productRepository.countByMerchantId(merchantId);
            Long publishedProducts = productRepository.countPublishedByMerchantId(merchantId);
            Long unpublishedProducts = totalProducts - publishedProducts;
            Integer totalStock = productRepository.sumStockByMerchantId(merchantId);
            Integer totalSales = productRepository.sumSalesByMerchantId(merchantId);
            BigDecimal totalRevenue = productRepository.sumRevenueByMerchantId(merchantId);
            List<Product> products = productRepository.findAllByMerchantId(merchantId);
            long hotProducts = products.stream().filter(p -> Boolean.TRUE.equals(p.getIsHot())).count();
            long discountProducts = products.stream().filter(p -> p.getDiscount() != null && p.getDiscount() > 0).count();

            result.put("success", true);
            result.put("totalProducts", totalProducts);
            result.put("publishedProducts", publishedProducts);
            result.put("unpublishedProducts", unpublishedProducts);
            result.put("totalStock", totalStock != null ? totalStock : 0);
            result.put("totalSales", totalSales != null ? totalSales : 0);
            result.put("totalRevenue", totalRevenue != null ? totalRevenue : BigDecimal.ZERO);
            result.put("hotProducts", hotProducts);
            result.put("discountProducts", discountProducts);
        } catch (Exception e) {
            e.printStackTrace();
            result.put("success", false);
            result.put("message", "获取统计失败：" + e.getMessage());
        }
        return result;
    }

    @Transactional(readOnly = true)
    public Map<String, Object> getMerchantProductById(Long productId, Long merchantId) {
        Map<String, Object> result = new HashMap<>();
        try {
            Optional<Product> productOpt = productRepository.findByIdAndMerchantId(productId, merchantId);
            if (!productOpt.isPresent()) {
                result.put("success", false);
                result.put("message", "商品不存在或无权访问");
                return result;
            }
            Product product = productOpt.get();
            Map<String, Object> productDTO = convertToMerchantProductDTO(product);
            result.put("success", true);
            result.put("data", productDTO);
        } catch (Exception e) {
            e.printStackTrace();
            result.put("success", false);
            result.put("message", "获取商品详情失败：" + e.getMessage());
        }
        return result;
    }

    // ============ 私有辅助方法 ============

    private ProductDTO convertToDTO(Product product) {
        System.out.println("转换产品: " + product.getName() + ", ID: " + product.getId());
        System.out.println("价格: " + product.getPrice() + ", 销量: " + product.getSales());
        System.out.println("评分: " + product.getRating() + ", 创建时间: " + product.getCreatedAt());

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
        if (product.getCategory() != null) {
            dto.setCategoryId(product.getCategory().getId());
            dto.setCategoryName(product.getCategory().getName());
        }
        dto.setRating(product.getRating());
        dto.setRatingCount(product.getRatingCount());
        dto.setShopName(getShopNameByShopId(product.getShopId()));

        List<String> deliveryMethodList = new ArrayList<>();
        if (product.getShopId() != null) {
            Optional<ShopInfo> shopInfoOpt = shopInfoRepository.findById(product.getShopId());
            if (shopInfoOpt.isPresent()) {
                ShopInfo shopInfo = shopInfoOpt.get();
                String deliveryMethodsJson = shopInfo.getDeliveryMethods();
                if (deliveryMethodsJson != null && !deliveryMethodsJson.isEmpty()) {
                    try {
                        deliveryMethodList = objectMapper.readValue(
                                deliveryMethodsJson,
                                new TypeReference<List<String>>() {}
                        );
                    } catch (Exception e) {
                        log.error("解析店铺发货方式失败，shopId=" + product.getShopId(), e);
                    }
                }
            }
        }
        dto.setDeliveryMethods(deliveryMethodList);

        if (product.getDetailImages() != null && !product.getDetailImages().isEmpty()) {
            List<String> images = List.of(product.getDetailImages().split(","));
            dto.setDetailImages(images);
        } else {
            dto.setDetailImages(List.of());
        }

        if (product.getVariants() != null) {
            List<ProductVariantDTO> variants = product.getVariants().stream()
                    .map(variant -> {
                        ProductVariantDTO variantDTO = new ProductVariantDTO();
                        variantDTO.setId(variant.getId());
                        variantDTO.setName(variant.getName());
                        variantDTO.setColor(variant.getColor());
                        variantDTO.setSize(variant.getSize());
                        variantDTO.setPrice(variant.getPrice());
                        variantDTO.setStock(variant.getStock());
                        variantDTO.setSku(variant.getSku());
                        return variantDTO;
                    })
                    .collect(Collectors.toList());
            dto.setVariants(variants);
        } else {
            dto.setVariants(List.of());
        }

        dto.setArtist(product.getArtist());
        dto.setCity(product.getCity());
        dto.setVenue(product.getVenue());
        dto.setEventDate(product.getEventDate());
        dto.setMaxPrice(product.getMaxPrice());
        dto.setPresale(product.getPresale() != null ? product.getPresale() : false);

        // 新增：设置状态字段
        dto.setStatus(product.getStatus());

        return dto;
    }

    private Map<String, Object> convertToMerchantProductDTO(Product product) {
        Map<String, Object> dto = new HashMap<>();
        dto.put("id", product.getId());
        dto.put("name", product.getName());
        dto.put("description", product.getDescription());
        dto.put("price", product.getPrice());
        dto.put("originalPrice", product.getOriginalPrice());
        dto.put("cover", product.getCover());
        dto.put("type", product.getType() != null ? product.getType().getDisplayName() : null);
        dto.put("stock", product.getStock());
        dto.put("sales", product.getSales());
        dto.put("discount", product.getDiscount());
        dto.put("hasDiscount", product.getDiscount() != null && product.getDiscount() > 0);
        dto.put("isHot", product.getIsHot());
        dto.put("rating", product.getRating());
        dto.put("ratingCount", product.getRatingCount());
        dto.put("createdAt", product.getCreatedAt());
        dto.put("updatedAt", product.getUpdatedAt());
        dto.put("status", product.getStatus());
        dto.put("discountEndTime", product.getDiscountEndTime());

        dto.put("shopName", getShopNameByShopId(product.getShopId()));

        String categoryDisplayName = "未分类";
        if (product.getCategory() != null) {
            categoryDisplayName = product.getCategory().getName();
        } else if (product.getType() != null) {
            switch (product.getType()) {
                case TICKET:
                    categoryDisplayName = "演出票务";
                    break;
                case INSTRUMENT:
                    categoryDisplayName = "乐器";
                    break;
                case AUDIO:
                    categoryDisplayName = "音频设备";
                    break;
                case ACCESSORY:
                    categoryDisplayName = "配件";
                    break;
                case DIGITAL:
                    categoryDisplayName = "数字音乐";
                    break;
                default:
                    categoryDisplayName = "其他";
            }
        }
        dto.put("categoryDisplayName", categoryDisplayName);
        if (product.getCategory() != null) {
            dto.put("categoryId", product.getCategory().getId());
            dto.put("categoryName", product.getCategory().getName());
        }

        if (product.getBrand() != null) {
            dto.put("brandId", product.getBrand().getId());
            dto.put("brandName", product.getBrand().getName());
        }

        if (product.getDiscount() != null && product.getDiscount() > 0) {
            dto.put("discountPrice", product.getDiscountPrice());
        }

        dto.put("frontCategory", getFrontCategory(product.getType()));

        if (product.getDetailImages() != null && !product.getDetailImages().isEmpty()) {
            List<String> images = List.of(product.getDetailImages().split(","));
            dto.put("detailImages", images);
        } else {
            dto.put("detailImages", List.of());
        }

        dto.put("artist", product.getArtist());
        dto.put("city", product.getCity());
        dto.put("venue", product.getVenue());
        dto.put("eventDate", product.getEventDate());
        dto.put("maxPrice", product.getMaxPrice());
        dto.put("presale", product.getPresale());

        return dto;
    }

    private String getShopNameByShopId(Long shopId) {
        if (shopId == null) return "未知店铺";
        try {
            Optional<ShopInfo> shopInfoOpt = shopInfoRepository.findById(shopId);
            if (shopInfoOpt.isPresent()) return shopInfoOpt.get().getShopName();
        } catch (Exception e) {
            System.err.println("获取店铺名字失败，shopId=" + shopId + ": " + e.getMessage());
        }
        return "未知店铺";
    }

    private Pageable createPageable(int page, int size, String sort) {
        if (page < 0) page = 0;
        if (size <= 0) size = 10;
        else if (size > 100) size = 100;

        Sort sorting;
        if (sort.contains(",")) {
            String[] sortParams = sort.split(",");
            String field = sortParams[0];
            String direction = sortParams.length > 1 ? sortParams[1] : "desc";
            String mappedField = mapFieldName(field);
            sorting = direction.equalsIgnoreCase("asc")
                    ? Sort.by(Sort.Direction.ASC, mappedField)
                    : Sort.by(Sort.Direction.DESC, mappedField);
        } else {
            String mappedField = mapFieldName(sort);
            sorting = Sort.by(Sort.Direction.DESC, mappedField);
        }
        System.out.println("创建分页对象: page=" + page + ", size=" + size + ", sort=" + sorting);
        return PageRequest.of(page, size, sorting);
    }

    private String mapFieldName(String field) {
        switch (field) {
            case "sales": return "sales";
            case "price": return "price";
            case "rating": return "rating";
            case "createdAt": return "createdAt";
            case "updatedAt": return "updatedAt";
            case "stock": return "stock";
            case "eventDate": return "eventDate";
            default: return "createdAt";
        }
    }

    private void setProductCategoryAndType(Product product, String frontCategory) {
        switch (frontCategory) {
            case "merchandise":
                product.setType(ProductType.ACCESSORY);
                break;
            case "album":
            case "gift":
            case "vip":
                product.setType(ProductType.DIGITAL);
                break;
            case "ticket":
                product.setType(ProductType.TICKET);
                break;
            default:
                product.setType(ProductType.ACCESSORY);
        }
    }

    private Long mapCategoryToId(String frontCategory) {
        switch (frontCategory) {
            case "merchandise": return 5L;
            case "album":
            case "gift":
            case "vip": return 6L;
            case "ticket": return 7L;
            default: return null;
        }
    }

    private String getFrontCategory(ProductType productType) {
        if (productType == null) return "merchandise";
        switch (productType) {
            case ACCESSORY: return "merchandise";
            case DIGITAL: return "album";
            case TICKET: return "ticket";
            default: return "merchandise";
        }
    }

    public Long countByMerchantId(Long merchantId) {
        return productRepository.countByMerchantId(merchantId);
    }

    public Long countPublishedByMerchantId(Long merchantId) {
        return productRepository.countPublishedByMerchantId(merchantId);
    }
}