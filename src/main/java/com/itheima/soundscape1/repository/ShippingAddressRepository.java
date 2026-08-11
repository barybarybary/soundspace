package com.itheima.soundscape1.repository;

import com.itheima.soundscape1.entry.ShippingAddress;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.List;

public interface ShippingAddressRepository extends JpaRepository<ShippingAddress, Long> {
    List<ShippingAddress> findByUserId(Long userId);

    ShippingAddress findByUserIdAndIsDefaultTrue(Long userId);

    @Modifying
    @Query("UPDATE ShippingAddress sa SET sa.isDefault = false WHERE sa.userId = :userId")
    void clearDefaultAddress(@Param("userId") Long userId);
}