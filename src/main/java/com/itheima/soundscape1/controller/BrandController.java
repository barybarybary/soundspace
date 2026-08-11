package com.itheima.soundscape1.controller;

import com.itheima.soundscape1.dto.*;
import com.itheima.soundscape1.entry.ProductType;
import com.itheima.soundscape1.service.BrandService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/brands")
@CrossOrigin
public class BrandController {

    @Autowired
    private BrandService brandService;

    // 前台：获取推荐品牌（已上架）
    @GetMapping("/recommended")
    public ResponseEntity<List<BrandDTO>> getRecommendedBrands() {
        return ResponseEntity.ok(brandService.getRecommendedBrands());
    }

    // 前台：获取所有已上架品牌
    @GetMapping
    public ResponseEntity<List<BrandDTO>> getAllBrands() {
        return ResponseEntity.ok(brandService.getAllBrands());
    }

    // 前台：获取官方授权品牌（已上架）
    @GetMapping("/official")
    public ResponseEntity<List<BrandDTO>> getOfficialBrands() {
        return ResponseEntity.ok(brandService.getOfficialBrands());
    }

    // 搜索品牌（支持 includeDisabled 参数，后台管理可传 true 包含已下架）
    @GetMapping("/search")
    public ResponseEntity<Page<BrandDTO>> searchBrands(
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) Boolean isOfficial,
            @RequestParam(required = false) Boolean isRecommended,
            @RequestParam(defaultValue = "false") boolean includeDisabled,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {

        Pageable pageable = PageRequest.of(page, size);
        return ResponseEntity.ok(brandService.searchBrands(keyword, isOfficial, isRecommended, includeDisabled, pageable));
    }

    // 获取品牌详情（默认不过滤enabled，前台调用时需自行处理）
    @GetMapping("/{id}")
    public ResponseEntity<BrandDTO> getBrandById(@PathVariable Long id) {
        return ResponseEntity.ok(brandService.getBrandById(id));
    }

    // 获取品牌产品
    @GetMapping("/{id}/products")
    public ResponseEntity<Page<ProductDTO>> getBrandProducts(
            @PathVariable Long id,
            @RequestParam(required = false, defaultValue = "createdAt") String sort,
            @RequestParam(required = false) String filter,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {

        Pageable pageable;
        switch (sort) {
            case "sales":
                pageable = PageRequest.of(page, size, Sort.by("sales").descending());
                break;
            case "price_asc":
                pageable = PageRequest.of(page, size, Sort.by("price").ascending());
                break;
            case "price_desc":
                pageable = PageRequest.of(page, size, Sort.by("price").descending());
                break;
            case "rating":
                pageable = PageRequest.of(page, size, Sort.by("rating").descending());
                break;
            default:
                pageable = PageRequest.of(page, size, Sort.by("createdAt").descending());
                break;
        }

        String processedFilter = null;
        if (filter != null) {
            switch (filter.toLowerCase()) {
                case "instrument":
                case "audio":
                case "accessory":
                case "ticket":
                case "digital":
                    processedFilter = filter.toUpperCase();
                    break;
                case "hot":
                case "in_stock":
                case "on_sale":
                    processedFilter = filter;
                    break;
                default:
                    processedFilter = filter;
            }
        }

        return ResponseEntity.ok(brandService.getBrandProducts(id, sort, processedFilter, pageable));
    }

    // 搜索品牌产品
    @GetMapping("/{id}/products/search")
    public ResponseEntity<Page<ProductDTO>> searchBrandProducts(
            @PathVariable Long id,
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) String type,
            @RequestParam(required = false) Double minPrice,
            @RequestParam(required = false) Double maxPrice,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {

        Pageable pageable = PageRequest.of(page, size);
        ProductType productType = null;
        if (type != null) {
            try {
                productType = ProductType.valueOf(type.toUpperCase());
            } catch (IllegalArgumentException e) {
                // 类型无效，保持为null
            }
        }
        return ResponseEntity.ok(brandService.searchBrandProducts(
                id, keyword, productType, minPrice, maxPrice, pageable));
    }

    // 获取品牌评价
    @GetMapping("/{id}/reviews")
    public ResponseEntity<Page<ReviewDTO>> getBrandReviews(
            @PathVariable Long id,
            @RequestParam(defaultValue = "latest") String sort,
            @RequestParam(required = false) Boolean verified,
            @RequestParam(required = false) Integer minRating,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size) {

        Pageable pageable;
        if ("helpful".equals(sort)) {
            pageable = PageRequest.of(page, size, Sort.by("likes").descending());
        } else {
            pageable = PageRequest.of(page, size, Sort.by("createdAt").descending());
        }

        return ResponseEntity.ok(brandService.getBrandReviews(id, sort, verified, minRating, pageable));
    }

    // 获取品牌统计数据
    @GetMapping("/{id}/stats")
    public ResponseEntity<BrandStatsDTO> getBrandStats(@PathVariable Long id) {
        return ResponseEntity.ok(brandService.getBrandStats(id));
    }

    // 获取品牌评分分布
    @GetMapping("/{id}/rating-distribution")
    public ResponseEntity<Map<Integer, Integer>> getBrandRatingDistribution(@PathVariable Long id) {
        return ResponseEntity.ok(brandService.getBrandRatingDistribution(id));
    }

    // 创建品牌
    @PostMapping
    public ResponseEntity<BrandDTO> createBrand(@RequestBody BrandDTO brandDTO) {
        return ResponseEntity.ok(brandService.createBrand(brandDTO));
    }

    // 更新品牌
    @PutMapping("/{id}")
    public ResponseEntity<BrandDTO> updateBrand(@PathVariable Long id,
                                                @RequestBody BrandDTO brandDTO) {
        return ResponseEntity.ok(brandService.updateBrand(id, brandDTO));
    }

    // 更新品牌状态（官方/推荐）
    @PatchMapping("/{id}/status")
    public ResponseEntity<Void> updateBrandStatus(@PathVariable Long id,
                                                  @RequestParam(required = false) Boolean isOfficial,
                                                  @RequestParam(required = false) Boolean isRecommended) {
        brandService.updateBrandStatus(id, isOfficial, isRecommended);
        return ResponseEntity.ok().build();
    }

    // 切换品牌上架状态
    @PatchMapping("/{id}/toggle-enabled")
    public ResponseEntity<Void> toggleBrandEnabled(@PathVariable Long id) {
        brandService.toggleBrandEnabled(id);
        return ResponseEntity.ok().build();
    }

    // 删除品牌
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteBrand(@PathVariable Long id) {
        brandService.deleteBrand(id);
        return ResponseEntity.ok().build();
    }
}