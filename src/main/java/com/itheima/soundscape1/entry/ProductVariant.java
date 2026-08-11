package com.itheima.soundscape1.entry;

import lombok.Data;
import jakarta.persistence.*;
import java.math.BigDecimal;

@Data
@Entity
@Table(name = "product_variant")
public class ProductVariant {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne
    @JoinColumn(name = "product_id")
    private Product product;

    private String name;
    private String color;
    private String size;

    @Column(precision = 10, scale = 2)
    private BigDecimal price;

    private Integer stock;

    private String sku;
}