package com.itheima.soundscape1.controller;

import com.itheima.soundscape1.dto.*;
import com.itheima.soundscape1.entry.ProductType;
import com.itheima.soundscape1.service.ProductService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PagedModel;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/products")
@CrossOrigin
public class ProductController {

    @Autowired
    private ProductService productService;

    /**
     * 获取全部商品（支持排序）
     */
    @GetMapping
    public PagedModel<ProductDTO> getProducts(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "12") int size,
            @RequestParam(defaultValue = "sales") String sort) {

        Pageable pageable = createPageable(page, size, sort);
        Page<ProductDTO> productPage = productService.getProducts(pageable);
        return new PagedModel<>(productPage);
    }

    /**
     * 根据ID获取商品详情
     */
    @GetMapping("/{id}")
    public ProductDTO getProductById(@PathVariable Long id) {
        return productService.getProductById(id);
    }

    /**
     * 搜索商品（支持关键词、类型、价格范围、城市、艺人和排序）
     */
    @GetMapping("/search")
    public PagedModel<ProductDTO> searchProducts(
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) ProductType type,
            @RequestParam(required = false) Double minPrice,
            @RequestParam(required = false) Double maxPrice,
            @RequestParam(required = false) String city,
            @RequestParam(required = false) String artist,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "12") int size,
            @RequestParam(defaultValue = "sales") String sort) {

        Pageable pageable = createPageable(page, size, sort);
        Page<ProductDTO> productPage = productService.searchProducts(
                keyword, type, minPrice, maxPrice, city, artist, pageable);
        return new PagedModel<>(productPage);
    }

    /**
     * 获取热销商品
     */
    @GetMapping("/hot")
    public List<ProductDTO> getHotProducts() {
        return productService.getHotProducts();
    }

    /**
     * 根据分类ID获取商品
     */
    @GetMapping("/category/{categoryId}")
    public PagedModel<ProductDTO> getProductsByCategory(
            @PathVariable Long categoryId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "12") int size,
            @RequestParam(defaultValue = "sales") String sort) {

        Pageable pageable = createPageable(page, size, sort);
        Page<ProductDTO> productPage = productService.getProductsByCategory(categoryId, pageable);
        return new PagedModel<>(productPage);
    }

    /**
     * 根据商品类型获取商品
     */
    @GetMapping("/type/{type}")
    public PagedModel<ProductDTO> getProductsByType(
            @PathVariable ProductType type,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "12") int size,
            @RequestParam(defaultValue = "sales") String sort) {

        Pageable pageable = createPageable(page, size, sort);
        Page<ProductDTO> productPage = productService.getProductsByType(type, pageable);
        return new PagedModel<>(productPage);
    }

    // ============ 商家商品管理接口 ============

    /**
     * 商家：获取我的商品列表
     */
    @GetMapping("/merchant/list")
    public ResponseEntity<Map<String, Object>> getMerchantProducts(
            @RequestParam Long merchantId,
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) String category,
            @RequestParam(required = false) String status,
            @RequestParam(defaultValue = "1") Integer page,
            @RequestParam(defaultValue = "10") Integer size,
            @RequestParam(defaultValue = "createdAt,desc") String sort) {

        // 参数验证
        if (page == null || page < 1) {
            page = 1;
            System.out.println("页码参数无效，使用默认值1");
        }

        if (size == null || size <= 0) {
            size = 10;
            System.out.println("每页大小参数无效，使用默认值10");
        } else if (size > 100) {
            size = 100;
            System.out.println("每页大小超过限制，自动调整为100");
        }

        MerchantProductQueryDTO query = new MerchantProductQueryDTO();
        query.setMerchantId(merchantId);
        query.setKeyword(keyword);
        query.setCategory(category);
        query.setStatus(status);
        query.setPage(page - 1); // 前端从1开始，后端从0开始
        query.setSize(size);
        query.setSort(sort);

        Map<String, Object> result = productService.getMerchantProducts(query);
        return ResponseEntity.ok(result);
    }

    /**
     * 商家：获取商品详情
     */
    @GetMapping("/merchant/detail/{id}")
    public ResponseEntity<Map<String, Object>> getMerchantProductById(
            @PathVariable Long id,
            @RequestParam Long merchantId) {

        Map<String, Object> result = productService.getMerchantProductById(id, merchantId);
        return ResponseEntity.ok(result);
    }

    /**
     * 商家：创建商品
     */
    @PostMapping("/merchant/create")
    public ResponseEntity<Map<String, Object>> createProduct(
            @RequestBody ProductCreateRequest request) {

        Map<String, Object> result = productService.createProduct(request);
        return ResponseEntity.ok(result);
    }

    /**
     * 商家：更新商品
     */
    @PutMapping("/merchant/update")
    public ResponseEntity<Map<String, Object>> updateProduct(
            @RequestBody ProductUpdateRequest request) {

        Map<String, Object> result = productService.updateProduct(request);
        return ResponseEntity.ok(result);
    }

    /**
     * 商家：上下架商品
     */
    @PostMapping("/merchant/toggle-status")
    public ResponseEntity<Map<String, Object>> toggleProductStatus(
            @RequestBody ProductStatusRequest request) {

        Map<String, Object> result = productService.toggleProductStatus(
                request.getProductId(), request.getMerchantId(), request.getStatus());
        return ResponseEntity.ok(result);
    }

    /**
     * 商家：设置商品折扣
     */
    @PostMapping("/merchant/discount")
    public ResponseEntity<Map<String, Object>> setProductDiscount(
            @RequestBody ProductDiscountRequest request) {

        Map<String, Object> result = productService.setProductDiscount(request);
        return ResponseEntity.ok(result);
    }

    /**
     * 商家：删除商品
     */
    @DeleteMapping("/merchant/delete/{id}")
    public ResponseEntity<Map<String, Object>> deleteProduct(
            @PathVariable Long id,
            @RequestParam Long merchantId) {

        Map<String, Object> result = productService.deleteProduct(id, merchantId);
        return ResponseEntity.ok(result);
    }

    /**
     * 商家：批量上下架商品
     */
    @PostMapping("/merchant/batch-toggle")
    public ResponseEntity<Map<String, Object>> batchToggleProductStatus(
            @RequestBody BatchProductStatusRequest request) {

        Map<String, Object> result = productService.batchToggleProductStatus(
                request.getProductIds(), request.getMerchantId(), request.getStatus());
        return ResponseEntity.ok(result);
    }

    /**
     * 获取商家商品统计
     */
    @GetMapping("/merchant/stats")
    public ResponseEntity<Map<String, Object>> getMerchantProductStats(@RequestParam Long merchantId) {
        Map<String, Object> result = productService.getMerchantProductStats(merchantId);
        return ResponseEntity.ok(result);
    }

    /**
     * 创建分页和排序对象
     */
    private Pageable createPageable(int page, int size, String sort) {
        // 解析排序参数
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

        return PageRequest.of(page, size, sorting);
    }

    /**
     * 映射前端字段名到实体字段名
     */
    private String mapFieldName(String field) {
        switch (field) {
            case "sales":
                return "sales";
            case "price":
                return "price";
            case "rating":
                return "rating";
            case "createdAt":
                return "createdAt";
            case "updatedAt":
                return "updatedAt";
            case "eventDate":   // 新增
                return "eventDate";
            default:
                return "sales";
        }
    }
}