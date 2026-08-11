package com.itheima.soundscape1.entry;

import lombok.Data;
import jakarta.persistence.*;
import java.util.List;

@Data
@Entity
@Table(name = "category")
public class Category {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String name;
    private String icon;

    @Column(name = "sort_order")
    private Integer sortOrder;

    @OneToMany(mappedBy = "category")
    private List<Product> products;
}