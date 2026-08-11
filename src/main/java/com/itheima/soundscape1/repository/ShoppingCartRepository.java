package com.itheima.soundscape1.repository;

import com.itheima.soundscape1.entry.ShoppingCartItem;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.List;

public interface ShoppingCartRepository extends JpaRepository<ShoppingCartItem, Long> {
    List<ShoppingCartItem> findByUserId(Long userId);

    ShoppingCartItem findByUserIdAndProductId(Long userId, Long productId);

    @Query("SELECT c FROM ShoppingCartItem c WHERE c.userId = :userId AND c.product.id = :productId " +
            "AND (:variantId IS NULL OR c.variant.id = :variantId)")
    ShoppingCartItem findByUserAndProductAndVariant(@Param("userId") Long userId,
                                                    @Param("productId") Long productId,
                                                    @Param("variantId") Long variantId);

    @Modifying
    @Query("DELETE FROM ShoppingCartItem c WHERE c.userId = :userId AND c.id IN :ids")
    void deleteByUserIdAndIds(@Param("userId") Long userId, @Param("ids") List<Long> ids);

    @Modifying
    @Query("DELETE FROM ShoppingCartItem c WHERE c.userId = :userId")
    void clearCart(@Param("userId") Long userId);
}