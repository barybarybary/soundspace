package com.itheima.soundscape1.repository;

import com.itheima.soundscape1.entry.Brand;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.List;
import java.util.Optional;

public interface BrandRepository extends JpaRepository<Brand, Long> {

    // ========== 前台：只返回已上架品牌 ==========
    List<Brand> findAllByEnabledTrueOrderBySortOrderAsc();

    List<Brand> findByIsRecommendedTrueAndEnabledTrueOrderBySortOrderAsc();

    List<Brand> findByIsOfficialAndEnabledTrueOrderBySortOrderAsc(Boolean isOfficial);

    // ========== 后台管理：返回所有品牌（包括已下架） ==========
    List<Brand> findAllByOrderBySortOrderAsc();

    List<Brand> findByIsRecommendedTrueOrderBySortOrderAsc();

    List<Brand> findByIsOfficialOrderBySortOrderAsc(Boolean isOfficial);

    // ========== 搜索品牌（支持 includeDisabled 参数） ==========
    @Query("SELECT b FROM Brand b WHERE " +
            "(:keyword IS NULL OR b.name LIKE %:keyword% OR b.description LIKE %:keyword%) " +
            "AND (:isOfficial IS NULL OR b.isOfficial = :isOfficial) " +
            "AND (:isRecommended IS NULL OR b.isRecommended = :isRecommended) " +
            "AND (:includeDisabled = true OR b.enabled = true) " +
            "ORDER BY b.sortOrder ASC")
    Page<Brand> searchBrands(@Param("keyword") String keyword,
                             @Param("isOfficial") Boolean isOfficial,
                             @Param("isRecommended") Boolean isRecommended,
                             @Param("includeDisabled") boolean includeDisabled,
                             Pageable pageable);

    // 检查品牌名是否存在
    boolean existsByName(String name);

    // 检查品牌名是否存在（排除自身）
    @Query("SELECT COUNT(b) > 0 FROM Brand b WHERE b.name = :name AND b.id != :excludeId")
    boolean existsByNameAndIdNot(@Param("name") String name, @Param("excludeId") Long excludeId);

    // 根据名称查找品牌
    Optional<Brand> findByName(String name);
}